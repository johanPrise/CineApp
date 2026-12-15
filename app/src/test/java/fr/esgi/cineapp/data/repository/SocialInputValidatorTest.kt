package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.model.MovieRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SocialInputValidatorTest {

    private fun validMovie(
        movieId: Int = 550,
        title: String = "Fight Club",
        posterPath: String? = "/poster.jpg"
    ) = MovieRef(movieId = movieId, title = title, posterPath = posterPath)

    @Test
    fun reviewDocumentId_isDeterministicPerUserAndMovie() {
        assertEquals("uid_123_550", SocialInputValidator.reviewDocumentId("uid_123", 550))
    }

    @Test
    fun validateWatchedInput_acceptsNullRatingAndBlankReview() {
        val result = SocialInputValidator.validateWatchedInput(
            movie = validMovie(title = "  Fight Club  ", posterPath = "  /poster.jpg  "),
            rating = null,
            review = "   "
        )

        assertNotNull(result)
        assertEquals("Fight Club", result?.movie?.title)
        assertEquals("/poster.jpg", result?.movie?.posterPath)
        assertNull(result?.rating)
        assertNull(result?.text)
    }

    @Test
    fun validateWatchedInput_blankOrMissingPosterPath_normalizesToNull() {
        val blankPoster = SocialInputValidator.validateWatchedInput(
            validMovie(posterPath = "   "),
            rating = null,
            review = null
        )
        val missingPoster = SocialInputValidator.validateWatchedInput(
            validMovie(posterPath = null),
            rating = null,
            review = null
        )

        assertEquals(null, blankPoster?.movie?.posterPath)
        assertEquals(null, missingPoster?.movie?.posterPath)
    }

    @Test
    fun validateWatchedInput_acceptsBoundaryRatings() {
        val min = SocialInputValidator.validateWatchedInput(validMovie(), SocialInputValidator.MIN_RATING, null)
        val max = SocialInputValidator.validateWatchedInput(validMovie(), SocialInputValidator.MAX_RATING, null)

        assertEquals(SocialInputValidator.MIN_RATING, min?.rating)
        assertEquals(SocialInputValidator.MAX_RATING, max?.rating)
    }

    @Test
    fun validateWatchedInput_rejectsOutOfBoundsRatings() {
        assertNull(SocialInputValidator.validateWatchedInput(validMovie(), 0.49f, null))
        assertNull(SocialInputValidator.validateWatchedInput(validMovie(), 5.01f, null))
        assertNull(SocialInputValidator.validateWatchedInput(validMovie(), Float.NaN, null))
        assertNull(SocialInputValidator.validateWatchedInput(validMovie(), Float.POSITIVE_INFINITY, null))
    }

    @Test
    fun validateReviewInput_acceptsExactTitleAndCommentLengthBounds() {
        val maxTitle = "a".repeat(SocialInputValidator.MAX_MOVIE_TITLE_LENGTH)
        val maxComment = "b".repeat(SocialInputValidator.MAX_COMMENT_LENGTH)

        val result = SocialInputValidator.validateReviewInput(
            movie = validMovie(title = maxTitle),
            rating = SocialInputValidator.MAX_RATING,
            comment = maxComment
        )

        assertNotNull(result)
        assertEquals(SocialInputValidator.MAX_MOVIE_TITLE_LENGTH, result?.movie?.title?.length)
        assertEquals(SocialInputValidator.MAX_COMMENT_LENGTH, result?.text?.length)
    }

    @Test
    fun validateReviewInput_rejectsInvalidMovieId() {
        assertNull(SocialInputValidator.validateReviewInput(validMovie(movieId = 0), 4f, null))
        assertNull(SocialInputValidator.validateReviewInput(validMovie(movieId = -5), 4f, null))
    }

    @Test
    fun validateReviewInput_rejectsEmptyOrTooLongTitle() {
        val tooLongTitle = "a".repeat(SocialInputValidator.MAX_MOVIE_TITLE_LENGTH + 1)

        assertNull(SocialInputValidator.validateReviewInput(validMovie(title = "   "), 4f, null))
        assertNull(SocialInputValidator.validateReviewInput(validMovie(title = tooLongTitle), 4f, null))
    }

    @Test
    fun validateReviewInput_rejectsTooLongComment() {
        val tooLongComment = "b".repeat(SocialInputValidator.MAX_COMMENT_LENGTH + 1)

        assertNull(SocialInputValidator.validateReviewInput(validMovie(), 4f, tooLongComment))
    }

    @Test
    fun validateReviewInput_rejectsOutOfBoundsRatings() {
        assertNull(SocialInputValidator.validateReviewInput(validMovie(), 0f, null))
        assertNull(SocialInputValidator.validateReviewInput(validMovie(), 5.5f, null))
        assertNull(SocialInputValidator.validateReviewInput(validMovie(), Float.NaN, null))
    }
}
