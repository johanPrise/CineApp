package fr.esgi.cineapp.viewmodel

import fr.esgi.cineapp.data.database.MovieEntity
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.repository.WatchedMovieRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.MovieRef
import fr.esgi.cineapp.model.WatchedMovie
import fr.esgi.cineapp.R
import fr.esgi.cineapp.testing.InMemoryMovieDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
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
class LocalMovieViewModelsTest {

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
            return Result.success(
                WatchedMovie(
                    id = movie.movieId.toString(),
                    userId = "user",
                    movieId = movie.movieId,
                    watchedAt = 0L
                )
            )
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
    fun favoritesViewModel_addAndRemoveUpdatesFavoriteState() = runTest {
        val dao = InMemoryMovieDao()
        val viewModel = FavoritesViewModel(LocalMovieRepository(dao))
        backgroundScope.launch { viewModel.favorites.collect {} }
        val movie = movie()

        viewModel.addFavorite(movie)
        advanceUntilIdle()

        assertEquals(listOf(movie.copy(isFavorite = true)), viewModel.favorites.value)

        viewModel.removeFavorite(movie.movieId)
        advanceUntilIdle()

        assertTrue(viewModel.favorites.value.isEmpty())
        assertFalse(dao.getMovieById(movie.movieId)!!.isFavorite)
    }

    @Test
    fun watchlistViewModel_addAndRemoveUpdatesWatchlistState() = runTest {
        val dao = InMemoryMovieDao()
        val viewModel = WatchlistViewModel(LocalMovieRepository(dao))
        backgroundScope.launch { viewModel.watchlist.collect {} }
        val movie = movie()

        viewModel.addToWatchlist(movie)
        advanceUntilIdle()

        assertEquals(listOf(movie.copy(isInWatchlist = true)), viewModel.watchlist.value)

        viewModel.removeFromWatchlist(movie.movieId)
        advanceUntilIdle()

        assertTrue(viewModel.watchlist.value.isEmpty())
        assertFalse(dao.getMovieById(movie.movieId)!!.isInWatchlist)
    }

    @Test
    fun watchedViewModel_updatesLocalStateAndSyncsRemoteRepository() = runTest {
        val dao = InMemoryMovieDao()
        val watchedRepository = FakeWatchedMovieRepository()
        val viewModel = WatchedViewModel(LocalMovieRepository(dao), watchedRepository)
        backgroundScope.launch { viewModel.watchedMovies.collect {} }
        val movie = movie()

        viewModel.markAsWatched(movie)
        advanceUntilIdle()

        assertEquals(listOf(movie.copy(isWatched = true)), viewModel.watchedMovies.value)
        assertEquals(
            listOf(MovieRef(movieId = movie.movieId, title = movie.title, posterPath = movie.posterPath)),
            watchedRepository.markedMovies
        )

        viewModel.removeFromWatched(movie.movieId)
        advanceUntilIdle()

        assertTrue(viewModel.watchedMovies.value.isEmpty())
        assertEquals(listOf(movie.movieId), watchedRepository.unmarkedMovieIds)
    }

    @Test
    fun watchedViewModel_exposesRemoteSyncFailuresWithoutRollingBackLocalState() = runTest {
        val dao = InMemoryMovieDao()
        val watchedRepository = FakeWatchedMovieRepository().apply {
            markFailure = AppError.NetworkError()
        }
        val viewModel = WatchedViewModel(LocalMovieRepository(dao), watchedRepository)
        backgroundScope.launch { viewModel.watchedMovies.collect {} }
        val movie = movie()

        viewModel.markAsWatched(movie)
        advanceUntilIdle()

        assertEquals(listOf(movie.copy(isWatched = true)), viewModel.watchedMovies.value)
        assertEquals(R.string.error_network, viewModel.syncErrorRes.value)

        watchedRepository.markFailure = null
        watchedRepository.unmarkFailure = AppError.Unknown()
        viewModel.removeFromWatched(movie.movieId)
        advanceUntilIdle()

        assertTrue(viewModel.watchedMovies.value.isEmpty())
        assertEquals(R.string.error_unknown, viewModel.syncErrorRes.value)
        assertEquals(listOf(movie.movieId), watchedRepository.unmarkedMovieIds)

        viewModel.dismissSyncError()
        assertEquals(null, viewModel.syncErrorRes.value)
    }

    @Test
    fun watchedViewModel_withoutRemoteRepository_updatesLocalState() = runTest {
        val dao = InMemoryMovieDao()
        val viewModel = WatchedViewModel(LocalMovieRepository(dao))
        backgroundScope.launch { viewModel.watchedMovies.collect {} }
        val movie = movie()

        viewModel.markAsWatched(movie)
        advanceUntilIdle()

        assertEquals(listOf(movie.copy(isWatched = true)), viewModel.watchedMovies.value)
        assertNull(viewModel.syncErrorRes.value)

        viewModel.removeFromWatched(movie.movieId)
        advanceUntilIdle()

        assertTrue(viewModel.watchedMovies.value.isEmpty())
        assertFalse(dao.getMovieById(movie.movieId)!!.isWatched)
        assertNull(viewModel.syncErrorRes.value)
    }

    @Test
    fun watchedSyncErrorMapper_mapsSpecificRemoteErrorsToResources() {
        assertEquals(R.string.error_network, AppError.NoConnection().toSyncErrorRes())
        assertEquals(R.string.error_network, AppError.Timeout().toSyncErrorRes())
        assertEquals(
            R.string.error_session_verification,
            AppError.Unauthorized().toSyncErrorRes()
        )
        assertEquals(
            R.string.error_too_many_requests,
            AppError.TooManyRequests().toSyncErrorRes()
        )
    }

    private fun movie() = MovieEntity(
        movieId = 42,
        title = "Movie",
        posterPath = "/poster.jpg",
        releaseDate = "2024-01-01",
        voteAverage = 8.0
    )
}
