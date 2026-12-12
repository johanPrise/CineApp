package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.model.MovieRef

internal data class ValidatedMovieFeedback(
    val movie: MovieRef,
    val rating: Float?,
    val text: String?
)

internal object SocialInputValidator {

    const val MIN_RATING = 0.5f
    const val MAX_RATING = 5.0f
    const val MAX_MOVIE_TITLE_LENGTH = 200
    const val MAX_COMMENT_LENGTH = 1000

    fun reviewDocumentId(userId: String, movieId: Int): String = "${userId}_$movieId"

    fun validateReviewInput(
        movie: MovieRef,
        rating: Float,
        comment: String?
    ): ValidatedMovieFeedback? {
        if (!isValidRating(rating)) return null
        return validateMovieFeedback(movie = movie, rating = rating, text = comment)
    }

    fun validateWatchedInput(
        movie: MovieRef,
        rating: Float?,
        review: String?
    ): ValidatedMovieFeedback? {
        if (rating != null && !isValidRating(rating)) return null
        return validateMovieFeedback(movie = movie, rating = rating, text = review)
    }

    private fun validateMovieFeedback(
        movie: MovieRef,
        rating: Float?,
        text: String?
    ): ValidatedMovieFeedback? {
        if (movie.movieId <= 0) return null

        val cleanTitle = movie.title.trim()
        if (cleanTitle.isEmpty() || cleanTitle.length > MAX_MOVIE_TITLE_LENGTH) return null

        val cleanText = text?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanText != null && cleanText.length > MAX_COMMENT_LENGTH) return null

        val cleanPoster = movie.posterPath?.trim()?.takeIf { it.isNotEmpty() }

        return ValidatedMovieFeedback(
            movie = MovieRef(
                movieId = movie.movieId,
                title = cleanTitle,
                posterPath = cleanPoster
            ),
            rating = rating,
            text = cleanText
        )
    }

    private fun isValidRating(rating: Float): Boolean =
        rating.isFinite() && rating in MIN_RATING..MAX_RATING
}
