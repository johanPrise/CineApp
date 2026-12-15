package fr.esgi.cineapp.model

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoTest {

    @Test
    fun youtubeUrl_usesVideoKey() {
        val video = Video(
            id = "trailer-1",
            key = "abc123",
            name = "Trailer",
            site = "YouTube",
            type = "Trailer"
        )

        assertEquals("https://www.youtube.com/watch?v=abc123", video.youtubeUrl)
    }
}
