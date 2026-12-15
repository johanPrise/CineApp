package fr.esgi.cineapp.viewmodel

import fr.esgi.cineapp.data.database.MovieEntity
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.repository.WatchedMovieRepository
import fr.esgi.cineapp.R
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.Movie
import fr.esgi.cineapp.model.MovieRef
import fr.esgi.cineapp.model.WatchedMovie
import fr.esgi.cineapp.testing.InMemoryMovieDao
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetailsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeWatchedMovieRepository : WatchedMovieRepository {
        val markedMovies = mutableListOf<MovieRef>()
        val unmarkedMovieIds = mutableListOf<Int>()
        var markFailure: Throwable? = null
        var unmarkFailure: Throwable? = null

        override suspend fun getWatchedMovies(
            userId: String,
            limit: Int,
            beforeWatchedAt: Long?
        ): Result<List<WatchedMovie>> = Result.success(emptyList())

        override fun observeWatchedMovies(userId: String) =
            kotlinx.coroutines.flow.flowOf(emptyList<WatchedMovie>())

        override suspend fun getWatchedMoviesCount(userId: String): Result<Int> = Result.success(0)

        override suspend fun markMovieAsWatched(
            movie: MovieRef,
            rating: Float?,
            review: String?
        ): Result<WatchedMovie> {
            markedMovies += movie
            markFailure?.let { return Result.failure(it) }
            return Result.success(WatchedMovie(id = movie.movieId.toString(), userId = "user", movieId = movie.movieId))
        }

        override suspend fun unmarkMovieAsWatched(movieId: Int): Result<Unit> {
            unmarkedMovieIds += movieId
            unmarkFailure?.let { return Result.failure(it) }
            return Result.success(Unit)
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadMovieDetails_successLoadsSavedListFlags() = runTest {
        val movie = Movie(id = 7, title = "Dune")
        val repository = MovieRepositoryFake().apply {
            movieDetailsResult = Result.success(movie)
        }
        val dao = InMemoryMovieDao()
        dao.insertMovie(
            MovieEntity(
                movieId = 7,
                title = "Dune",
                posterPath = null,
                releaseDate = null,
                voteAverage = 0.0,
                isFavorite = true,
                isInWatchlist = false,
                isWatched = true
            )
        )
        val viewModel = DetailsViewModel(repository, LocalMovieRepository(dao))

        viewModel.loadMovieDetails(7)
        advanceUntilIdle()

        assertEquals(movie, viewModel.movie.value)
        assertTrue(viewModel.isFavorite.value)
        assertFalse(viewModel.isInWatchlist.value)
        assertTrue(viewModel.isWatched.value)
        assertFalse(viewModel.isLoading.value)
        assertNull(viewModel.error.value)
    }

    @Test
    fun loadMovieDetails_failureExposesErrorAndStopsLoading() = runTest {
        val repository = MovieRepositoryFake().apply {
            movieDetailsResult = Result.failure(IllegalStateException("offline"))
        }
        val viewModel = DetailsViewModel(repository, LocalMovieRepository(InMemoryMovieDao()))

        viewModel.loadMovieDetails(7)
        advanceUntilIdle()

        assertEquals("offline", viewModel.error.value)
        assertFalse(viewModel.isLoading.value)
    }

    @Test
    fun togglesUpdateLocalListsAndSyncWatchedStatusRemotely() = runTest {
        val movie = Movie(id = 7, title = "Dune", posterPath = "/dune.jpg")
        val repository = MovieRepositoryFake().apply {
            movieDetailsResult = Result.success(movie)
        }
        val dao = InMemoryMovieDao()
        val watchedRepository = FakeWatchedMovieRepository()
        val viewModel = DetailsViewModel(
            repository,
            LocalMovieRepository(dao),
            watchedRepository
        )
        viewModel.loadMovieDetails(movie.id)
        advanceUntilIdle()

        viewModel.toggleFavorite()
        viewModel.toggleWatchlist()
        viewModel.toggleWatched()
        advanceUntilIdle()

        val savedMovie = dao.getMovieById(movie.id)!!
        assertTrue(savedMovie.isFavorite)
        assertTrue(savedMovie.isInWatchlist)
        assertTrue(savedMovie.isWatched)
        assertEquals(
            listOf(MovieRef(movieId = 7, title = "Dune", posterPath = "/dune.jpg")),
            watchedRepository.markedMovies
        )

        viewModel.toggleFavorite()
        viewModel.toggleWatchlist()
        viewModel.toggleWatched()
        advanceUntilIdle()

        val updatedMovie = dao.getMovieById(movie.id)!!
        assertFalse(updatedMovie.isFavorite)
        assertFalse(updatedMovie.isInWatchlist)
        assertFalse(updatedMovie.isWatched)
        assertEquals(listOf(7), watchedRepository.unmarkedMovieIds)
    }

    @Test
    fun toggleWatched_exposesRemoteFailuresAndKeepsLocalStatus() = runTest {
        val movie = Movie(id = 7, title = "Dune")
        val repository = MovieRepositoryFake().apply {
            movieDetailsResult = Result.success(movie)
        }
        val dao = InMemoryMovieDao()
        val watchedRepository = FakeWatchedMovieRepository().apply {
            markFailure = AppError.NetworkError()
        }
        val viewModel = DetailsViewModel(repository, LocalMovieRepository(dao), watchedRepository)
        viewModel.loadMovieDetails(movie.id)
        advanceUntilIdle()

        viewModel.toggleWatched()
        advanceUntilIdle()

        assertTrue(dao.getMovieById(movie.id)!!.isWatched)
        assertTrue(viewModel.isWatched.value)
        assertEquals(R.string.error_network, viewModel.watchedSyncErrorRes.value)

        watchedRepository.markFailure = null
        watchedRepository.unmarkFailure = AppError.Unknown()
        viewModel.toggleWatched()
        advanceUntilIdle()

        assertFalse(dao.getMovieById(movie.id)!!.isWatched)
        assertFalse(viewModel.isWatched.value)
        assertEquals(R.string.error_unknown, viewModel.watchedSyncErrorRes.value)
        assertEquals(listOf(movie.id), watchedRepository.unmarkedMovieIds)

        viewModel.dismissWatchedSyncError()
        assertNull(viewModel.watchedSyncErrorRes.value)
    }

    @Test
    fun togglesBeforeMovieIsLoaded_doNotChangeLocalOrRemoteState() = runTest {
        val dao = InMemoryMovieDao()
        val watchedRepository = FakeWatchedMovieRepository()
        val viewModel = DetailsViewModel(
            MovieRepositoryFake(),
            LocalMovieRepository(dao),
            watchedRepository
        )

        viewModel.toggleFavorite()
        viewModel.toggleWatchlist()
        viewModel.toggleWatched()
        advanceUntilIdle()

        assertNull(dao.getMovieById(7))
        assertFalse(viewModel.isFavorite.value)
        assertFalse(viewModel.isInWatchlist.value)
        assertFalse(viewModel.isWatched.value)
        assertTrue(watchedRepository.markedMovies.isEmpty())
        assertTrue(watchedRepository.unmarkedMovieIds.isEmpty())
    }

    @Test
    fun toggleWatchedWithoutRemoteRepository_updatesLocalStatus() = runTest {
        val movie = Movie(id = 7, title = "Dune")
        val repository = MovieRepositoryFake().apply {
            movieDetailsResult = Result.success(movie)
        }
        val dao = InMemoryMovieDao()
        val viewModel = DetailsViewModel(repository, LocalMovieRepository(dao))

        viewModel.loadMovieDetails(movie.id)
        advanceUntilIdle()

        viewModel.toggleWatched()
        advanceUntilIdle()

        assertTrue(dao.getMovieById(movie.id)!!.isWatched)
        assertTrue(viewModel.isWatched.value)
        assertNull(viewModel.watchedSyncErrorRes.value)
    }
}
