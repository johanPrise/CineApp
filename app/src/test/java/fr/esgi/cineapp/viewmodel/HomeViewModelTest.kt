package fr.esgi.cineapp.viewmodel

import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.model.Movie
import fr.esgi.cineapp.testing.MovieRepositoryFake
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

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
    fun exposesTrendingPopularAndNowPlayingMoviesFromRepository() = runTest {
        val trending = listOf(Movie(id = 1, title = "Trending"))
        val popular = listOf(Movie(id = 2, title = "Popular"))
        val nowPlaying = listOf(Movie(id = 3, title = "Now playing"))
        val repository = MovieRepositoryFake().apply {
            trendingMoviesResult = PagingData.from(trending)
            popularMoviesResult = PagingData.from(popular)
            nowPlayingMoviesResult = PagingData.from(nowPlaying)
        }
        val viewModel = HomeViewModel(repository)

        try {
            assertEquals(trending, flowOf(viewModel.trendingMovies.first()).asSnapshot())
            assertEquals(popular, flowOf(viewModel.popularMovies.first()).asSnapshot())
            assertEquals(nowPlaying, flowOf(viewModel.nowPlayingMovies.first()).asSnapshot())
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }
}
