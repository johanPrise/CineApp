package fr.esgi.cineapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TmdbImageTest {

    @Test
    fun posterUrlUsesDefaultSizeAndNormalizesLeadingSlash() {
        assertEquals(
            "https://image.tmdb.org/t/p/w342/poster.jpg",
            TmdbImage.posterUrl("poster.jpg")
        )
        assertEquals(
            "https://image.tmdb.org/t/p/w500/poster.jpg",
            TmdbImage.posterUrl("/poster.jpg", size = "w500")
        )
    }

    @Test
    fun backdropUrlUsesDefaultSizeAndNormalizesLeadingSlash() {
        assertEquals(
            "https://image.tmdb.org/t/p/w780/backdrop.jpg",
            TmdbImage.backdropUrl("/backdrop.jpg")
        )
        assertEquals(
            "https://image.tmdb.org/t/p/original/backdrop.jpg",
            TmdbImage.backdropUrl("backdrop.jpg", size = "original")
        )
    }

    @Test
    fun imageUrlReturnsNullForMissingOrBlankPath() {
        assertNull(TmdbImage.posterUrl(null))
        assertNull(TmdbImage.posterUrl("   "))
        assertNull(TmdbImage.backdropUrl(null))
        assertNull(TmdbImage.backdropUrl(""))
    }
}
