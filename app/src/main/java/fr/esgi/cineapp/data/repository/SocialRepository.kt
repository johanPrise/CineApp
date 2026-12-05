package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.model.FeedItem
import fr.esgi.cineapp.model.MovieRef
import fr.esgi.cineapp.model.Review
import fr.esgi.cineapp.model.User
import fr.esgi.cineapp.model.WatchedMovie
import kotlinx.coroutines.flow.Flow

/** Gestion des profils publics et des relations d'amitié (abonnements / abonnés). */
interface FollowRepository {
    suspend fun searchUsers(query: String, limit: Int = 20): Result<List<User>>
    suspend fun getUserProfile(userId: String): Result<User?>

    suspend fun followUser(targetUserId: String): Result<Unit>
    suspend fun unfollowUser(targetUserId: String): Result<Unit>
    suspend fun isFollowing(targetUserId: String): Result<Boolean>
    fun observeIsFollowing(targetUserId: String): Flow<Boolean>

    suspend fun getFollowing(userId: String): Result<List<User>>
    suspend fun getFollowers(userId: String): Result<List<User>>
    suspend fun getFollowingIds(userId: String): Result<List<String>>
    fun observeFollowingIds(userId: String): Flow<List<String>>
    fun observeFollowerIds(userId: String): Flow<List<String>>
    suspend fun getFollowingCount(userId: String): Result<Int>
    suspend fun getFollowersCount(userId: String): Result<Int>
}

/** Lecture paginée du fil d'activité des amis suivis. */
interface FeedRepository {
    suspend fun getFeed(
        limit: Int = 20,
        beforeWatchedAt: Long? = null,
        beforeUserId: String? = null,
        beforeDocId: String? = null
    ): Result<List<FeedItem>>
}

/** Gestion du mur de films vus d'un utilisateur. */
interface WatchedMovieRepository {
    suspend fun getWatchedMovies(userId: String, limit: Int = 50, beforeWatchedAt: Long? = null): Result<List<WatchedMovie>>
    fun observeWatchedMovies(userId: String): Flow<List<WatchedMovie>>
    suspend fun getWatchedMoviesCount(userId: String): Result<Int>
    suspend fun markMovieAsWatched(
        movie: MovieRef,
        rating: Float? = null,
        review: String? = null
    ): Result<WatchedMovie>
    suspend fun unmarkMovieAsWatched(movieId: Int): Result<Unit>
}

/** Gestion des notes et avis publics sur les films (un avis modifiable par utilisateur et par film). */
interface ReviewRepository {
    suspend fun getUserReviews(userId: String, limit: Int = 20, beforeCreatedAt: Long? = null): Result<List<Review>>
    suspend fun getMovieReviews(movieId: Int, limit: Int = 20, beforeCreatedAt: Long? = null): Result<List<Review>>
    suspend fun publishOrUpdateReview(
        movie: MovieRef,
        rating: Float,
        comment: String? = null
    ): Result<Review>
    suspend fun deleteReview(movieId: Int): Result<Unit>
}

/**
 * Contrat social unifié regroupant relations d'amitié, feed, mur de films vus et avis.
 * Les consommateurs peuvent dépendre directement d'une sous-interface ([FollowRepository],
 * [FeedRepository], [WatchedMovieRepository], [ReviewRepository]) selon ISP.
 */
interface SocialRepository :
    FollowRepository,
    FeedRepository,
    WatchedMovieRepository,
    ReviewRepository
