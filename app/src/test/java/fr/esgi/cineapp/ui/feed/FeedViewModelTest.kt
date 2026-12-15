package fr.esgi.cineapp.ui.feed

import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.repository.FeedRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.FeedItem
import fr.esgi.cineapp.model.User
import fr.esgi.cineapp.model.WatchedMovie
import kotlinx.coroutines.CompletableDeferred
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
class FeedViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeFeedRepository : FeedRepository {
        var callCount = 0
        var handler: suspend () -> Result<List<FeedItem>> = { Result.success(emptyList()) }

        override suspend fun getFeed(
            limit: Int,
            beforeWatchedAt: Long?,
            beforeUserId: String?,
            beforeDocId: String?
        ): Result<List<FeedItem>> {
            callCount++
            return handler()
        }
    }

    private lateinit var fakeRepository: FakeFeedRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeFeedRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun sampleItem(movieId: Int = 42, title: String = "Inception"): FeedItem =
        FeedItem(
            watchedMovie = WatchedMovie(
                id = movieId.toString(),
                userId = "friend_1",
                movieId = movieId,
                movieTitle = title,
                watchedAt = 1_700_000_000_000L
            ),
            author = User(id = "friend_1", username = "alice")
        )

    @Test
    fun init_withEmptyFeed_setsEmptyState() = runTest {
        fakeRepository.handler = { Result.success(emptyList()) }
        val viewModel = FeedViewModel(fakeRepository)
        advanceUntilIdle()

        assertEquals(FeedUiState.Empty, viewModel.uiState.value)
        assertEquals(1, fakeRepository.callCount)
    }

    @Test
    fun init_withItems_setsSuccessState() = runTest {
        val items = listOf(sampleItem())
        fakeRepository.handler = { Result.success(items) }
        val viewModel = FeedViewModel(fakeRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is FeedUiState.Success)
        val success = state as FeedUiState.Success
        assertEquals(items, success.items)
        assertFalse(success.isRefreshing)
        assertNull(success.refreshErrorRes)
    }

    @Test
    fun init_mapsErrorsToExpectedStringResources() = runTest {
        val cases = listOf(
            AppError.NetworkError() to R.string.error_network,
            AppError.NoConnection() to R.string.error_network,
            AppError.Unauthorized() to R.string.error_session_verification,
            AppError.TooManyRequests() to R.string.error_too_many_requests,
            AppError.Unknown() to R.string.error_unknown
        )

        for ([error, expectedRes] in cases) {
            fakeRepository.handler = { Result.failure(error) }
            val viewModel = FeedViewModel(fakeRepository)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state is FeedUiState.Error)
            assertEquals(expectedRes, (state as FeedUiState.Error).messageRes)
        }
    }

    @Test
    fun onResumed_skipsFirstCallAndRefreshesOnSubsequentResume() = runTest {
        fakeRepository.handler = { Result.success(listOf(sampleItem())) }
        val viewModel = FeedViewModel(fakeRepository)
        advanceUntilIdle()
        assertEquals(1, fakeRepository.callCount)

        viewModel.onResumed()
        advanceUntilIdle()
        assertEquals(1, fakeRepository.callCount)

        viewModel.onResumed()
        advanceUntilIdle()
        assertEquals(2, fakeRepository.callCount)
    }

    @Test
    fun onResumed_doesNotRefreshWhileRefreshIsInFlight() = runTest {
        val refreshGate = CompletableDeferred<Result<List<FeedItem>>>()
        fakeRepository.handler = {
            if (fakeRepository.callCount == 2) {
                refreshGate.await()
            } else {
                Result.success(listOf(sampleItem()))
            }
        }
        val viewModel = FeedViewModel(fakeRepository)
        advanceUntilIdle()

        viewModel.onResumed()
        viewModel.onResumed()
        testDispatcher.scheduler.runCurrent()
        assertEquals(2, fakeRepository.callCount)

        viewModel.onResumed()
        testDispatcher.scheduler.runCurrent()
        assertEquals(2, fakeRepository.callCount)

        refreshGate.complete(Result.success(listOf(sampleItem(movieId = 99))))
        advanceUntilIdle()
        assertEquals(listOf(99), (viewModel.uiState.value as FeedUiState.Success).items.map {
            it.watchedMovie.movieId
        })
    }

    @Test
    fun refresh_cancelsPreviousInFlightLoadAndPreventsStaleOverwrite() = runTest {
        val firstCallGate = CompletableDeferred<Result<List<FeedItem>>>()
        val secondItem = sampleItem(movieId = 99, title = "Interstellar")
        var invocation = 0
        fakeRepository.handler = {
            invocation++
            if (invocation == 1) {
                firstCallGate.await()
            } else {
                Result.success(listOf(secondItem))
            }
        }

        val viewModel = FeedViewModel(fakeRepository)
        testDispatcher.scheduler.runCurrent()

        viewModel.refresh()
        advanceUntilIdle()

        firstCallGate.complete(Result.success(listOf(sampleItem(movieId = 1, title = "Stale"))))
        advanceUntilIdle()

        val state = viewModel.uiState.value as FeedUiState.Success
        assertEquals(listOf(secondItem), state.items)
    }

    @Test
    fun refresh_onFailureFromSuccess_preservesItemsAndSetsRefreshError() = runTest {
        val items = listOf(sampleItem())
        fakeRepository.handler = { Result.success(items) }
        val viewModel = FeedViewModel(fakeRepository)
        advanceUntilIdle()

        fakeRepository.handler = { Result.failure(AppError.NetworkError()) }
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is FeedUiState.Success)
        val success = state as FeedUiState.Success
        assertEquals(items, success.items)
        assertFalse(success.isRefreshing)
        assertEquals(R.string.error_network, success.refreshErrorRes)

        viewModel.dismissRefreshError()
        assertNull((viewModel.uiState.value as FeedUiState.Success).refreshErrorRes)
    }

    @Test
    fun dismissRefreshError_withoutRefreshErrorOrSuccessState_keepsCurrentState() = runTest {
        fakeRepository.handler = { Result.failure(AppError.NetworkError()) }
        val viewModel = FeedViewModel(fakeRepository)
        advanceUntilIdle()

        val errorState = viewModel.uiState.value
        viewModel.dismissRefreshError()
        assertEquals(errorState, viewModel.uiState.value)

        val items = listOf(sampleItem())
        fakeRepository.handler = { Result.success(items) }
        viewModel.loadFeed()
        advanceUntilIdle()
        val successState = viewModel.uiState.value

        viewModel.dismissRefreshError()
        assertEquals(successState, viewModel.uiState.value)
    }
}
