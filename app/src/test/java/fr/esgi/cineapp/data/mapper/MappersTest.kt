package fr.esgi.cineapp.data.mapper

import fr.esgi.cineapp.data.remote.dto.GenreDto
import fr.esgi.cineapp.data.remote.dto.MovieDto
import fr.esgi.cineapp.data.remote.dto.VideoDto
import fr.esgi.cineapp.data.remote.dto.VideoResponseDto
import fr.esgi.cineapp.model.Genre
import fr.esgi.cineapp.model.Movie
import fr.esgi.cineapp.model.Video
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MappersTest {

    @Test
    fun movieDtoToDomain_mapsMovieAndNestedValues() {
        val dto = MovieDto(
            id = 42,
            title = "Inception",
            overview = "A dream within a dream",
            posterPath = "/poster.jpg",
            backdropPath = "/backdrop.jpg",
            releaseDate = "2010-07-16",
            voteAverage = 8.4,
            voteCount = 100,
            runtime = 148,
            originalLanguage = "en",
            genres = listOf(GenreDto(id = 878, name = "Science Fiction")),
            genreIds = listOf(878),
            videos = VideoResponseDto(
                results = listOf(
                    VideoDto(
                        id = "trailer-1",
                        key = "youtube-key",
                        name = "Official Trailer",
                        site = "YouTube",
                        type = "Trailer",
                        official = true,
                        language = "en"
                    )
                )
            )
        )

        assertEquals(
            Movie(
                id = 42,
                title = "Inception",
                overview = "A dream within a dream",
                posterPath = "/poster.jpg",
                backdropPath = "/backdrop.jpg",
                releaseDate = "2010-07-16",
                voteAverage = 8.4,
                voteCount = 100,
                runtime = 148,
                originalLanguage = "en",
                genres = listOf(Genre(id = 878, name = "Science Fiction")),
                genreIds = listOf(878),
                videos = listOf(
                    Video(
                        id = "trailer-1",
                        key = "youtube-key",
                        name = "Official Trailer",
                        site = "YouTube",
                        type = "Trailer",
                        official = true,
                        language = "en"
                    )
                )
            ),
            dto.toDomain()
        )
    }

    @Test
    fun movieDtoToDomain_appliesDefaultsAndDropsVideosWithoutKeys() {
        val dto = MovieDto(
            id = 7,
            releaseDate = " ",
            videos = VideoResponseDto(
                results = listOf(
                    VideoDto(id = "empty-key"),
                    VideoDto(id = "valid", key = "video-key")
                )
            )
        )

        val movie = dto.toDomain()

        assertEquals("", movie.title)
        assertEquals("", movie.overview)
        assertNull(movie.releaseDate)
        assertEquals(0.0, movie.voteAverage, 0.0)
        assertEquals(0, movie.voteCount)
        assertEquals(listOf("valid"), movie.videos.map { it.id })
    }

    @Test
    fun bestTrailer_prefersOfficialYoutubeTrailerIgnoringCase() {
        val unofficial = video(id = "unofficial", official = false)
        val official = video(id = "official", site = "youtube", type = "trailer", official = true)
        val videos = listOf(
            video(id = "teaser", type = "Teaser", official = true),
            unofficial,
            video(id = "other-site", site = "Vimeo", official = true),
            official
        )

        assertEquals(official, videos.bestTrailer())
    }

    @Test
    fun bestTrailer_fallsBackToFirstYoutubeTrailerOrNull() {
        val firstTrailer = video(id = "first", official = false)
        val videos = listOf(
            firstTrailer,
            video(id = "second", official = false)
        )

        assertEquals(firstTrailer, videos.bestTrailer())
        assertNull(listOf(video(id = "teaser", type = "Teaser", official = false)).bestTrailer())
        assertNull(emptyList<Video>().bestTrailer())
    }

    private fun video(
        id: String,
        site: String = "YouTube",
        type: String = "Trailer",
        official: Boolean
    ) = Video(
        id = id,
        key = "$id-key",
        name = id,
        site = site,
        type = type,
        official = official
    )
}
