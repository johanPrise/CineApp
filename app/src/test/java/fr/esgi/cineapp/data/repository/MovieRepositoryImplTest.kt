package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.data.remote.AppException
import fr.esgi.cineapp.data.remote.TmdbApiService
import fr.esgi.cineapp.data.remote.dto.GenreListResponseDto
import fr.esgi.cineapp.data.remote.dto.GenreDto
import fr.esgi.cineapp.data.remote.dto.MovieDto
import fr.esgi.cineapp.data.remote.dto.PagedResponseDto
import fr.esgi.cineapp.model.AppError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class MovieRepositoryImplTest {

    private class FakeTmdbApiService : TmdbApiService {
        var movieDetails = MovieDto(id = 1)
        var movieDetailsFailure: Exception? = null
        var genreResponse = GenreListResponseDto()
        var genreFailure: Exception? = null
        var requestedMovieId: Int? = null

        override suspend fun getTrendingMovies(page: Int) = PagedResponseDto<MovieDto>()
        override suspend fun getPopularMovies(page: Int, region: String) = PagedResponseDto<MovieDto>()
        override suspend fun getNowPlayingMovies(page: Int, region: String) = PagedResponseDto<MovieDto>()
        override suspend fun searchMovies(query: String, page: Int, includeAdult: Boolean) = PagedResponseDto<MovieDto>()
        override suspend fun discoverMovies(genreId: Int, page: Int, region: String) = PagedResponseDto<MovieDto>()
        override suspend fun getMovieGenres(): GenreListResponseDto {
            genreFailure?.let { throw it }
            return genreResponse
        }

        override suspend fun getMovieDetails(
            movieId: Int,
            appendToResponse: String,
            includeVideoLanguage: String
        ): MovieDto {
            requestedMovieId = movieId
            movieDetailsFailure?.let { throw it }
            return movieDetails
        }
    }

    @Test
    fun getMovieDetails_mapsResponseAndPassesMovieId() = runTest {
        val service = FakeTmdbApiService().apply {
            movieDetails = MovieDto(
                id = 42,
                title = "Dune",
                overview = "A desert planet",
                voteAverage = 8.2
            )
        }

        val result = MovieRepositoryImpl(service).getMovieDetails(42).getOrThrow()

        assertEquals(42, service.requestedMovieId)
        assertEquals("Dune", result.title)
        assertEquals("A desert planet", result.overview)
        assertEquals(8.2, result.voteAverage, 0.0)
    }

    @Test
    fun getMovieDetails_mapsNetworkFailureToAppException() = runTest {
        val failure = IOException("offline")
        val service = FakeTmdbApiService().apply {
            movieDetailsFailure = failure
        }

        val error = MovieRepositoryImpl(service).getMovieDetails(42).exceptionOrNull() as AppException

        assertTrue(error.error is AppError.NoConnection)
        assertSame(failure, error.cause)
    }

    @Test
    fun getMovieDetails_rethrowsCancellation() = runTest {
        val cancellation = CancellationException("cancelled")
        val service = FakeTmdbApiService().apply {
            movieDetailsFailure = cancellation
        }

        val thrown = try {
            MovieRepositoryImpl(service).getMovieDetails(42)
            throw AssertionError("Expected cancellation to be rethrown")
        } catch (error: CancellationException) {
            error
        }

        assertSame(cancellation, thrown)
    }

    @Test
    fun getMovieGenres_mapsGenreResponse() = runTest {
        val service = FakeTmdbApiService().apply {
            genreResponse = GenreListResponseDto(
                genres = listOf(GenreDto(id = 28, name = "Action"))
            )
        }

        assertEquals(
            listOf(fr.esgi.cineapp.model.Genre(id = 28, name = "Action")),
            MovieRepositoryImpl(service).getMovieGenres().getOrThrow()
        )
    }

    @Test
    fun getMovieGenres_mapsNetworkFailureToAppException() = runTest {
        val failure = IOException("offline")
        val service = FakeTmdbApiService().apply {
            genreFailure = failure
        }

        val error = MovieRepositoryImpl(service).getMovieGenres().exceptionOrNull() as AppException

        assertTrue(error.error is AppError.NoConnection)
        assertSame(failure, error.cause)
    }

    @Test
    fun getMovieGenres_rethrowsCancellation() = runTest {
        val cancellation = CancellationException("cancelled")
        val service = FakeTmdbApiService().apply {
            genreFailure = cancellation
        }

        val thrown = try {
            MovieRepositoryImpl(service).getMovieGenres()
            throw AssertionError("Expected cancellation to be rethrown")
        } catch (error: CancellationException) {
            error
        }

        assertSame(cancellation, thrown)
    }
}
