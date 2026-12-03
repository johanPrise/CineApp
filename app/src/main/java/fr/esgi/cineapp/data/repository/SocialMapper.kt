package fr.esgi.cineapp.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import fr.esgi.cineapp.model.Review
import fr.esgi.cineapp.model.WatchedMovie

/**
 * Mappe un document Firestore `reviews/{reviewId}` vers [Review].
 * Retourne `null` si les champs obligatoires (`userId`, `movieId > 0`) sont absents ou corrompus.
 */
internal fun DocumentSnapshot.toReviewOrNull(): Review? {
    val userId = getString(FirestoreSchema.USER_ID_FIELD)?.takeIf { it.isNotBlank() } ?: return null
    val movieId = getLong(FirestoreSchema.MOVIE_ID_FIELD)?.toInt()?.takeIf { it > 0 } ?: return null

    return Review(
        id = id,
        userId = userId,
        username = getString(FirestoreSchema.USERNAME_FIELD).orEmpty(),
        userAvatarUrl = getString(FirestoreSchema.USER_AVATAR_URL_FIELD),
        movieId = movieId,
        movieTitle = getString(FirestoreSchema.MOVIE_TITLE_FIELD).orEmpty(),
        moviePosterPath = getString(FirestoreSchema.MOVIE_POSTER_PATH_FIELD),
        rating = getDouble(FirestoreSchema.RATING_FIELD)?.toFloat() ?: 0f,
        comment = getString(FirestoreSchema.COMMENT_FIELD),
        createdAt = toTimestampMillis(FirestoreSchema.CREATED_AT_FIELD)
    )
}

/**
 * Mappe un document Firestore `users/{uid}/watched_movies/{movieId}` vers [WatchedMovie].
 * Retourne `null` si les champs obligatoires (`userId`, `movieId > 0`) sont absents ou corrompus.
 */
internal fun DocumentSnapshot.toWatchedMovieOrNull(): WatchedMovie? {
    val userId = getString(FirestoreSchema.USER_ID_FIELD)?.takeIf { it.isNotBlank() } ?: return null
    val movieId = getLong(FirestoreSchema.MOVIE_ID_FIELD)?.toInt()?.takeIf { it > 0 } ?: return null

    return WatchedMovie(
        id = id,
        userId = userId,
        movieId = movieId,
        movieTitle = getString(FirestoreSchema.MOVIE_TITLE_FIELD).orEmpty(),
        moviePosterPath = getString(FirestoreSchema.MOVIE_POSTER_PATH_FIELD),
        userRating = getDouble(FirestoreSchema.USER_RATING_FIELD)?.toFloat(),
        userReview = getString(FirestoreSchema.USER_REVIEW_FIELD),
        watchedAt = toTimestampMillis(FirestoreSchema.WATCHED_AT_FIELD)
    )
}
