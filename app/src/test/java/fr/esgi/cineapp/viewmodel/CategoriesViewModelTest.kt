package fr.esgi.cineapp.viewmodel

import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import fr.esgi.cineapp.model.Genre
import fr.esgi.cineapp.model.Movie
import fr.esgi.cineapp.testing.MovieRepositoryFake
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_genresLoadedSuccessfully() = runTest {
        val genres = listOf(Genre(28, "Action"), Genre(35, "Comedy"))
        val repository = MovieRepositoryFake().apply {
            movieGenresResult = Result.success(genres)
        }

        val viewModel = CategoriesViewModel(repository)
        advanceUntilIdle()

        assertEquals(genres, viewModel.genres.value)
        assertFalse(viewModel.isLoading.value)
        assertNull(viewModel.error.value)
    }

    @Test
    fun init_genreLoadFailureExposesErrorAndStopsLoading() = runTest {
        val repository = MovieRepositoryFake().apply {
            movieGenresResult = Result.failure(IllegalStateException("offline"))
        }

        val viewModel = CategoriesViewModel(repository)
        advanceUntilIdle()

        assertEquals("offline", viewModel.error.value)
        assertFalse(viewModel.isLoading.value)
    }

    @Test
    fun getMoviesByGenre_passesGenreIdAndEmitsRepositoryMovies() = runTest {
        val movies = listOf(Movie(id = 28, title = "Action movie"))
        val repository = MovieRepositoryFake().apply {
            genreMoviesResult = PagingData.from(movies)
        }
        val viewModel = CategoriesViewModel(repository)

        val result = viewModel.getMoviesByGenre(28).asSnapshot()

        assertEquals(listOf(28), repository.requestedGenreIds)
        assertEquals(movies, result)
    }
}
