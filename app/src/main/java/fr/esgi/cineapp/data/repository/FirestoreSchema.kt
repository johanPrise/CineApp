package fr.esgi.cineapp.data.repository

/**
 * Schéma Firestore (noms de collections et de champs), centralisé hors de `model`.
 * `model` reste pur : aucune connaissance de Firestore.
 */
internal object FirestoreSchema {
    const val USERS_COLLECTION = "users"
    const val USERNAMES_COLLECTION = "usernames"
    const val FOLLOWING_SUBCOLLECTION = "following"
    const val FOLLOWERS_SUBCOLLECTION = "followers"
    const val WATCHED_MOVIES_SUBCOLLECTION = "watched_movies"
    const val REVIEWS_COLLECTION = "reviews"

    // Champs User / Follow
    const val USERNAME_FIELD = "username"
    const val USERNAME_LOWER_FIELD = "usernameLower"
    const val AVATAR_URL_FIELD = "avatarUrl"
    const val UID_FIELD = "uid"
    const val CREATED_AT_FIELD = "createdAt"

    // Champs communs Film
    const val USER_ID_FIELD = "userId"
    const val MOVIE_ID_FIELD = "movieId"
    const val MOVIE_TITLE_FIELD = "movieTitle"
    const val MOVIE_POSTER_PATH_FIELD = "moviePosterPath"

    // Champs WatchedMovie
    const val USER_RATING_FIELD = "userRating"
    const val USER_REVIEW_FIELD = "userReview"
    const val WATCHED_AT_FIELD = "watchedAt"

    // Champs Review
    const val USER_AVATAR_URL_FIELD = "userAvatarUrl"
    const val RATING_FIELD = "rating"
    const val COMMENT_FIELD = "comment"
}
