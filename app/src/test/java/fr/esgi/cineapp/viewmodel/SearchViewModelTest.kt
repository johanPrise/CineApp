package fr.esgi.cineapp.viewmodel

import fr.esgi.cineapp.testing.MovieRepositoryFake
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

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
    fun searchResults_debouncesAndTrimsQuery() = runTest {
        val repository = MovieRepositoryFake()
        val viewModel = SearchViewModel(repository)
        backgroundScope.launch { viewModel.searchResults.collect {} }
        runCurrent()

        viewModel.updateQuery("  Dune  ")
        advanceTimeBy(399)
        assertTrue(repository.searchQueries.isEmpty())

        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf("Dune"), repository.searchQueries)

        viewModel.updateQuery("Dune")
        advanceTimeBy(400)
        runCurrent()
        assertEquals(listOf("Dune"), repository.searchQueries)
    }

    @Test
    fun searchResults_blankQueryDoesNotCallRepository() = runTest {
        val repository = MovieRepositoryFake()
        val viewModel = SearchViewModel(repository)
        backgroundScope.launch { viewModel.searchResults.collect {} }

        advanceTimeBy(400)
        runCurrent()

        assertTrue(repository.searchQueries.isEmpty())
    }
}
