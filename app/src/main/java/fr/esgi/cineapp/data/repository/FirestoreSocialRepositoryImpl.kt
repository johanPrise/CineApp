package fr.esgi.cineapp.data.repository

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.FeedItem
import fr.esgi.cineapp.model.MovieRef
import fr.esgi.cineapp.model.Review
import fr.esgi.cineapp.model.User
import fr.esgi.cineapp.model.WatchedMovie
import fr.esgi.cineapp.model.normalizeUsername
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import java.util.Date

private const val MAX_QUERY_LIMIT = 100

/**
 * Borne supérieure UTF-8 utilisée par Firestore pour simuler une recherche par préfixe
 * (`startAt(prefix)` / `endAt(prefix + "\uF8FF")`).
 */
private const val FIRESTORE_PREFIX_RANGE_END = "\uF8FF"

class FirestoreSocialRepositoryImpl(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : SocialRepository {

    private val users get() = firestore.collection(FirestoreSchema.USERS_COLLECTION)
    private val reviews get() = firestore.collection(FirestoreSchema.REVIEWS_COLLECTION)

    private fun followingCollection(userId: String) =
        users.document(userId).collection(FirestoreSchema.FOLLOWING_SUBCOLLECTION)

    private fun followersCollection(userId: String) =
        users.document(userId).collection(FirestoreSchema.FOLLOWERS_SUBCOLLECTION)

    private fun watchedMoviesCollection(userId: String) =
        users.document(userId).collection(FirestoreSchema.WATCHED_MOVIES_SUBCOLLECTION)

    override suspend fun searchUsers(query: String, limit: Int): Result<List<User>> = firestoreRunCatching {
        val cleanQuery = query.normalizeUsername()
        if (cleanQuery.isBlank()) return@firestoreRunCatching emptyList()

        val safeLimit = limit.coerceIn(1, MAX_QUERY_LIMIT)
        val currentUid = auth.currentUser?.uid
        val queryLimit = (safeLimit + 1).toLong()

        val [byLower, byUsername] = coroutineScope {
            val lowerDeferred = async {
                users
                    .orderBy(FirestoreSchema.USERNAME_LOWER_FIELD)
                    .startAt(cleanQuery)
                    .endAt("$cleanQuery$FIRESTORE_PREFIX_RANGE_END")
                    .limit(queryLimit)
                    .get()
                    .await()
                    .documents
            }
            val usernameDeferred = async {
                users
                    .orderBy(FirestoreSchema.USERNAME_FIELD)
                    .startAt(cleanQuery)
                    .endAt("$cleanQuery$FIRESTORE_PREFIX_RANGE_END")
                    .limit(queryLimit)
                    .get()
                    .await()
                    .documents
            }
            lowerDeferred.await() to usernameDeferred.await()
        }

        (byLower + byUsername)
            .asSequence()
            .filter { it.id != currentUid }
            .distinctBy { it.id }
            .map { it.toUser() }
            .sortedBy { it.username.lowercase() }
            .take(safeLimit)
            .toList()
    }

    override suspend fun getUserProfile(userId: String): Result<User?> = firestoreRunCatching {
        val validUserId = requireNonBlankId(userId)
        val doc = users.document(validUserId).get().await()
        if (doc.exists()) doc.toUser() else null
    }

    override suspend fun followUser(targetUserId: String): Result<Unit> = firestoreRunCatching {
        val currentUid = auth.requireUid()
        val validTargetId = requireNonBlankId(targetUserId)
        if (validTargetId == currentUid) throw AppError.CannotFollowSelf()

        val targetDoc = users.document(validTargetId).get().await()
        if (!targetDoc.exists()) throw AppError.NotFound()

        val batch = firestore.batch()
        batch.set(
            followingCollection(currentUid).document(validTargetId),
            mapOf(
                FirestoreSchema.UID_FIELD to validTargetId,
                FirestoreSchema.CREATED_AT_FIELD to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            followersCollection(validTargetId).document(currentUid),
            mapOf(
                FirestoreSchema.UID_FIELD to currentUid,
                FirestoreSchema.CREATED_AT_FIELD to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    override suspend fun unfollowUser(targetUserId: String): Result<Unit> = firestoreRunCatching {
        val currentUid = auth.requireUid()
        val validTargetId = requireNonBlankId(targetUserId)
        if (validTargetId == currentUid) throw AppError.CannotFollowSelf()

        val batch = firestore.batch()
        batch.delete(followingCollection(currentUid).document(validTargetId))
        batch.delete(followersCollection(validTargetId).document(currentUid))
        batch.commit().await()
    }

    override suspend fun isFollowing(targetUserId: String): Result<Boolean> = firestoreRunCatching {
        val validTargetId = requireNonBlankId(targetUserId)
        val currentUid = auth.currentUser?.uid ?: return@firestoreRunCatching false
        if (validTargetId == currentUid) return@firestoreRunCatching false

        followingCollection(currentUid).document(validTargetId).get().await().exists()
    }

    override fun observeIsFollowing(targetUserId: String): Flow<Boolean> = callbackFlow {
        val validTargetId = requireNonBlankId(targetUserId)
        var snapshotRegistration: ListenerRegistration? = null

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            snapshotRegistration?.remove()
            snapshotRegistration = null

            val currentUid = firebaseAuth.currentUser?.uid
            if (currentUid == null || currentUid == validTargetId) {
                trySend(false)
            } else {
                snapshotRegistration = followingCollection(currentUid)
                    .document(validTargetId)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            close(mapFirestoreException(error))
                            return@addSnapshotListener
                        }
                        if (snapshot?.metadata?.hasPendingWrites() == true) {
                            return@addSnapshotListener
                        }
                        trySend(snapshot?.exists() == true)
                    }
            }
        }

        auth.addAuthStateListener(authListener)
        awaitClose {
            snapshotRegistration?.remove()
            auth.removeAuthStateListener(authListener)
        }
    }.distinctUntilChanged()

    override suspend fun getFollowing(userId: String): Result<List<User>> = firestoreRunCatching {
        val validUserId = requireNonBlankId(userId)
        fetchUsersByIds(getFollowingIdsInternal(validUserId))
    }

    override suspend fun getFollowers(userId: String): Result<List<User>> = firestoreRunCatching {
        val validUserId = requireNonBlankId(userId)
        val ids = followersCollection(validUserId)
            .orderBy(FirestoreSchema.CREATED_AT_FIELD, Query.Direction.DESCENDING)
            .get()
            .await()
            .documents
            .map { it.id }
        fetchUsersByIds(ids)
    }

    override suspend fun getFollowingIds(userId: String): Result<List<String>> = firestoreRunCatching {
        getFollowingIdsInternal(requireNonBlankId(userId))
    }

    override fun observeFollowingIds(userId: String): Flow<List<String>> = callbackFlow {
        val validUserId = requireNonBlankId(userId)

        val registration = followingCollection(validUserId)
            .orderBy(FirestoreSchema.CREATED_AT_FIELD, Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(mapFirestoreException(error))
                    return@addSnapshotListener
                }
                val ids = snapshot?.documents?.map { it.id }.orEmpty()
                trySend(ids)
            }

        awaitClose { registration.remove() }
    }.distinctUntilChanged()

    override fun observeFollowerIds(userId: String): Flow<List<String>> = callbackFlow {
        val validUserId = requireNonBlankId(userId)

        val registration = followersCollection(validUserId)
            .orderBy(FirestoreSchema.CREATED_AT_FIELD, Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(mapFirestoreException(error))
                    return@addSnapshotListener
                }
                val ids = snapshot?.documents?.map { it.id }.orEmpty()
                trySend(ids)
            }

        awaitClose { registration.remove() }
    }.distinctUntilChanged()

    override suspend fun getFollowingCount(userId: String): Result<Int> = firestoreRunCatching {
        followingCollection(requireNonBlankId(userId)).serverCount()
    }

    override suspend fun getFollowersCount(userId: String): Result<Int> = firestoreRunCatching {
        followersCollection(requireNonBlankId(userId)).serverCount()
    }

    override suspend fun getFeed(
        limit: Int,
        beforeWatchedAt: Long?,
        beforeUserId: String?,
        beforeDocId: String?
    ): Result<List<FeedItem>> = firestoreRunCatching {
        val currentUid = auth.requireUid()
        val safeLimit = limit.coerceIn(1, MAX_QUERY_LIMIT)

        val followingIds = followingCollection(currentUid)
            .orderBy(FirestoreSchema.CREATED_AT_FIELD, Query.Direction.DESCENDING)
            .limit(FeedMerger.MAX_FOLLOWING_FEED_LIMIT.toLong())
            .get()
            .await()
            .documents
            .map { it.id }

        if (followingIds.isEmpty()) return@firestoreRunCatching emptyList()

        val [usersById, watchedResults] = coroutineScope {
            val usersDeferred = async { fetchUsersByIds(followingIds).associateBy { it.id } }
            val watchedDeferreds = followingIds.map { friendId ->
                async {
                    try {
                        var query = watchedMoviesCollection(friendId)
                            .orderBy(FirestoreSchema.WATCHED_AT_FIELD, Query.Direction.DESCENDING)
                            .orderBy(FieldPath.documentId(), Query.Direction.DESCENDING)

                        if (beforeWatchedAt != null && beforeDocId != null) {
                            val beforeDate = Date(beforeWatchedAt)
                            val cmp = friendId.compareTo(beforeUserId.orEmpty())
                            query = when {
                                cmp == 0 -> query.startAfter(Timestamp(beforeDate), beforeDocId)
                                cmp > 0 -> query.startAt(Timestamp(beforeDate))
                                else -> query.startAfter(Timestamp(beforeDate))
                            }
                        }

                        val movies = query.limit(FeedMerger.PER_SOURCE_LIMIT.toLong())
                            .get()
                            .await()
                            .documents
                            .mapNotNull { it.toWatchedMovieOrNull() }

                        Triple(friendId, movies, null as AppError?)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        val mapped = mapFirestoreException(e)
                        if (mapped is AppError.NetworkError || mapped is AppError.TooManyRequests) {
                            throw mapped
                        }
                        Log.w("FirestoreSocialRepo", "Failed to fetch watched movies for friend: $friendId", e)
                        Triple(friendId, emptyList(), mapped)
                    }
                }
            }
            usersDeferred.await() to watchedDeferreds.awaitAll()
        }

        val firstError = watchedResults.firstNotNullOfOrNull { it.third }
        if (firstError != null && watchedResults.all { it.third != null }) {
            throw firstError
        }

        val itemLists = watchedResults.map { [friendId, movies, _] ->
            val author = usersById[friendId] ?: User(id = friendId)
            movies.map { movie -> FeedItem(watchedMovie = movie, author = author) }
        }

        FeedMerger.mergeAndSortFeedItems(itemLists, safeLimit)
    }

    override suspend fun getWatchedMovies(
        userId: String,
        limit: Int,
        beforeWatchedAt: Long?
    ): Result<List<WatchedMovie>> = firestoreRunCatching {
        val validUserId = requireNonBlankId(userId)
        val safeLimit = limit.coerceIn(1, MAX_QUERY_LIMIT)

        watchedMoviesCollection(validUserId)
            .pageBefore(FirestoreSchema.WATCHED_AT_FIELD, beforeWatchedAt, safeLimit)
            .get()
            .await()
            .documents
            .mapNotNull { it.toWatchedMovieOrNull() }
    }

    override fun observeWatchedMovies(userId: String): Flow<List<WatchedMovie>> = callbackFlow {
        val validUserId = requireNonBlankId(userId)

        val registration = watchedMoviesCollection(validUserId)
            .orderBy(FirestoreSchema.WATCHED_AT_FIELD, Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(mapFirestoreException(error))
                    return@addSnapshotListener
                }
                val movies = snapshot?.documents?.mapNotNull { it.toWatchedMovieOrNull() }.orEmpty()
                trySend(movies)
            }

        awaitClose { registration.remove() }
    }.distinctUntilChanged()

    override suspend fun getWatchedMoviesCount(userId: String): Result<Int> = firestoreRunCatching {
        watchedMoviesCollection(requireNonBlankId(userId)).serverCount()
    }

    /**
     * Enregistre ou met à jour un film vu dans Firestore avec `serverTimestamp()`.
     * Note : le [WatchedMovie.watchedAt] retourné est un horodatage local approximatif
     * pour éviter une relecture serveur supplémentaire.
     */
    override suspend fun markMovieAsWatched(
        movie: MovieRef,
        rating: Float?,
        review: String?
    ): Result<WatchedMovie> = firestoreRunCatching {
        val currentUid = auth.requireUid()
        val validated = SocialInputValidator.validateWatchedInput(movie, rating, review)
            ?: throw AppError.InvalidReview()

        val docId = validated.movie.movieId.toString()
        val nowMillis = System.currentTimeMillis()
        val payload = hashMapOf(
            FirestoreSchema.USER_ID_FIELD to currentUid,
            FirestoreSchema.MOVIE_ID_FIELD to validated.movie.movieId,
            FirestoreSchema.MOVIE_TITLE_FIELD to validated.movie.title,
            FirestoreSchema.MOVIE_POSTER_PATH_FIELD to validated.movie.posterPath,
            FirestoreSchema.USER_RATING_FIELD to validated.rating?.toDouble(),
            FirestoreSchema.USER_REVIEW_FIELD to validated.text,
            FirestoreSchema.WATCHED_AT_FIELD to FieldValue.serverTimestamp()
        )

        watchedMoviesCollection(currentUid).document(docId).set(payload).await()

        WatchedMovie(
            id = docId,
            userId = currentUid,
            movieId = validated.movie.movieId,
            movieTitle = validated.movie.title,
            moviePosterPath = validated.movie.posterPath,
            userRating = validated.rating,
            userReview = validated.text,
            watchedAt = nowMillis
        )
    }

    override suspend fun unmarkMovieAsWatched(movieId: Int): Result<Unit> = firestoreRunCatching {
        val currentUid = auth.requireUid()
        val validMovieId = requirePositiveMovieId(movieId)
        watchedMoviesCollection(currentUid).document(validMovieId.toString()).delete().await()
    }

    override suspend fun getUserReviews(
        userId: String,
        limit: Int,
        beforeCreatedAt: Long?
    ): Result<List<Review>> = firestoreRunCatching {
        val validUserId = requireNonBlankId(userId)
        val safeLimit = limit.coerceIn(1, MAX_QUERY_LIMIT)

        reviews
            .whereEqualTo(FirestoreSchema.USER_ID_FIELD, validUserId)
            .pageBefore(FirestoreSchema.CREATED_AT_FIELD, beforeCreatedAt, safeLimit)
            .get()
            .await()
            .documents
            .mapNotNull { it.toReviewOrNull() }
    }

    override suspend fun getMovieReviews(
        movieId: Int,
        limit: Int,
        beforeCreatedAt: Long?
    ): Result<List<Review>> = firestoreRunCatching {
        val validMovieId = requirePositiveMovieId(movieId)
        val safeLimit = limit.coerceIn(1, MAX_QUERY_LIMIT)

        reviews
            .whereEqualTo(FirestoreSchema.MOVIE_ID_FIELD, validMovieId)
            .pageBefore(FirestoreSchema.CREATED_AT_FIELD, beforeCreatedAt, safeLimit)
            .get()
            .await()
            .documents
            .mapNotNull { it.toReviewOrNull() }
    }

    override suspend fun publishOrUpdateReview(
        movie: MovieRef,
        rating: Float,
        comment: String?
    ): Result<Review> = firestoreRunCatching {
        val currentUid = auth.requireUid()
        val validated = SocialInputValidator.validateReviewInput(movie, rating, comment)
            ?: throw AppError.InvalidReview()

        val reviewId = SocialInputValidator.reviewDocumentId(currentUid, validated.movie.movieId)
        val docRef = reviews.document(reviewId)
        val nowMillis = System.currentTimeMillis()

        val [currentUser, createdAtMillis] = firestore.runTransaction { tx ->
            val userDoc = tx.get(users.document(currentUid))
            if (!userDoc.exists()) throw AppError.ProfileMissing()
            val user = userDoc.toUser()

            val existingReview = tx.get(docRef)
            val existingCreatedAt = existingReview.getTimestamp(FirestoreSchema.CREATED_AT_FIELD)

            val payload = hashMapOf(
                FirestoreSchema.USER_ID_FIELD to currentUid,
                FirestoreSchema.USERNAME_FIELD to user.username,
                FirestoreSchema.USER_AVATAR_URL_FIELD to user.avatarUrl,
                FirestoreSchema.MOVIE_ID_FIELD to validated.movie.movieId,
                FirestoreSchema.MOVIE_TITLE_FIELD to validated.movie.title,
                FirestoreSchema.MOVIE_POSTER_PATH_FIELD to validated.movie.posterPath,
                FirestoreSchema.RATING_FIELD to validated.rating?.toDouble(),
                FirestoreSchema.COMMENT_FIELD to validated.text,
                FirestoreSchema.CREATED_AT_FIELD to (existingCreatedAt ?: FieldValue.serverTimestamp())
            )
            tx.set(docRef, payload)
            user to (existingCreatedAt?.toDate()?.time ?: nowMillis)
        }.await()

        Review(
            id = reviewId,
            userId = currentUid,
            username = currentUser.username,
            userAvatarUrl = currentUser.avatarUrl,
            movieId = validated.movie.movieId,
            movieTitle = validated.movie.title,
            moviePosterPath = validated.movie.posterPath,
            rating = validated.rating ?: rating,
            comment = validated.text,
            createdAt = createdAtMillis
        )
    }

    override suspend fun deleteReview(movieId: Int): Result<Unit> = firestoreRunCatching {
        val currentUid = auth.requireUid()
        val validMovieId = requirePositiveMovieId(movieId)
        val reviewId = SocialInputValidator.reviewDocumentId(currentUid, validMovieId)
        reviews.document(reviewId).delete().await()
    }

    private suspend fun getFollowingIdsInternal(userId: String): List<String> =
        followingCollection(userId)
            .orderBy(FirestoreSchema.CREATED_AT_FIELD, Query.Direction.DESCENDING)
            .get()
            .await()
            .documents
            .map { it.id }

    private suspend fun fetchUsersByIds(orderedIds: List<String>): List<User> {
        if (orderedIds.isEmpty()) return emptyList()

        val usersById = coroutineScope {
            FeedMerger.chunkUserIds(orderedIds)
                .map { chunk ->
                    async {
                        users.whereIn(FieldPath.documentId(), chunk)
                            .get()
                            .await()
                            .documents
                            .map { it.toUser() }
                    }
                }
                .awaitAll()
                .asSequence()
                .flatten()
                .associateBy { it.id }
        }

        return orderedIds.mapNotNull { usersById[it] }
    }
}
