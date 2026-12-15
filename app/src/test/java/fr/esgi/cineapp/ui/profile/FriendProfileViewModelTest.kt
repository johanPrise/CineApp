package fr.esgi.cineapp.ui.profile

import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FollowRepository
import fr.esgi.cineapp.data.repository.WatchedMovieRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.MovieRef
import fr.esgi.cineapp.model.User
import fr.esgi.cineapp.model.WatchedMovie
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
class FriendProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeAuthRepository(private val uid: String = "my_uid") : AuthRepository {
        override val hasSession: Boolean = true
        override val currentEmail: String = "test@example.com"
        override val currentUserId: String = uid
        override val isSignedIn: Flow<Boolean> = MutableStateFlow(true)
        override suspend fun login(email: String, password: String): Result<User> = Result.success(User(uid, "myuser"))
        override suspend fun register(username: String, email: String, password: String): Result<User> = Result.success(User(uid, username))
        override suspend fun profileExists(): Result<Boolean> = Result.success(true)
        override suspend fun loadCurrentProfile(): Result<User?> = Result.success(User(uid, "myuser"))
        override suspend fun updateAvatarUrl(avatarUrl: String?): Result<Unit> = Result.success(Unit)
        override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = Result.success(Unit)
        override fun logout() {}
    }

    private class FakeFollowRepository : FollowRepository {
        var shouldFailFollow = false
        var profileFailure: Throwable? = null
        var profileGate: CompletableDeferred<Result<User?>>? = null
        var profileCalls = 0
        var followCalls = 0
        var unfollowCalls = 0
        val followingIdsFlow = MutableStateFlow<List<String>>(emptyList())
        val followerIdsFlow = MutableStateFlow<List<String>>(emptyList())

        override suspend fun searchUsers(query: String, limit: Int): Result<List<User>> = Result.success(emptyList())
        override suspend fun getUserProfile(userId: String): Result<User?> {
            profileCalls++
            profileGate?.let { return it.await() }
            profileFailure?.let { return Result.failure(it) }
            return Result.success(User(userId, "user_$userId"))
        }
        override suspend fun followUser(targetUserId: String): Result<Unit> {
            followCalls++
            if (shouldFailFollow) return Result.failure(AppError.NetworkError())
            followingIdsFlow.value += targetUserId
            return Result.success(Unit)
        }
        override suspend fun unfollowUser(targetUserId: String): Result<Unit> {
            unfollowCalls++
            if (shouldFailFollow) return Result.failure(AppError.NetworkError())
            followingIdsFlow.value -= targetUserId
            return Result.success(Unit)
        }
        override suspend fun isFollowing(targetUserId: String): Result<Boolean> = Result.success(followingIdsFlow.value.contains(targetUserId))
        override fun observeIsFollowing(targetUserId: String): Flow<Boolean> =
            followingIdsFlow.map { targetUserId in it }
        override suspend fun getFollowing(userId: String): Result<List<User>> = Result.success(emptyList())
        override suspend fun getFollowers(userId: String): Result<List<User>> = Result.success(emptyList())
        override suspend fun getFollowingIds(userId: String): Result<List<String>> = Result.success(followingIdsFlow.value)
        override fun observeFollowingIds(userId: String): Flow<List<String>> = followingIdsFlow
        override fun observeFollowerIds(userId: String): Flow<List<String>> = followerIdsFlow
        override suspend fun getFollowingCount(userId: String): Result<Int> = Result.success(followingIdsFlow.value.size)
        override suspend fun getFollowersCount(userId: String): Result<Int> = Result.success(followerIdsFlow.value.size)
    }

    private class FakeWatchedMovieRepository : WatchedMovieRepository {
        var shouldFailObservation = false
        val moviesFlow = MutableStateFlow<List<WatchedMovie>>(
            listOf(WatchedMovie(id = "1", userId = "friend_id", movieId = 1, watchedAt = 100L))
        )
        override suspend fun getWatchedMovies(userId: String, limit: Int, beforeWatchedAt: Long?): Result<List<WatchedMovie>> = Result.success(moviesFlow.value)
        override fun observeWatchedMovies(userId: String): Flow<List<WatchedMovie>> =
            if (shouldFailObservation) {
                flow { throw AppError.NetworkError() }
            } else {
                moviesFlow
            }
        override suspend fun getWatchedMoviesCount(userId: String): Result<Int> = Result.success(moviesFlow.value.size)
        override suspend fun markMovieAsWatched(movie: MovieRef, rating: Float?, review: String?): Result<WatchedMovie> = Result.failure(AppError.Unknown())
        override suspend fun unmarkMovieAsWatched(movieId: Int): Result<Unit> = Result.success(Unit)
    }

    private lateinit var fakeAuth: FakeAuthRepository
    private lateinit var fakeFollow: FakeFollowRepository
    private lateinit var fakeWatchedMovie: FakeWatchedMovieRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeAuth = FakeAuthRepository("my_uid")
        fakeFollow = FakeFollowRepository()
        fakeWatchedMovie = FakeWatchedMovieRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun wallState_whenNotFollowing_isLocked() = runTest {
        val viewModel = FriendProfileViewModel("friend_id", fakeFollow, fakeWatchedMovie, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(WatchedMoviesUiState.Locked, viewModel.uiState.value.watchedMoviesState)
        assertFalse(viewModel.uiState.value.header.isFollowing)
    }

    @Test
    fun wallState_whenFollowing_isUnlocked() = runTest {
        fakeFollow.followingIdsFlow.value = listOf("friend_id")
        val viewModel = FriendProfileViewModel("friend_id", fakeFollow, fakeWatchedMovie, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.watchedMoviesState is WatchedMoviesUiState.Unlocked)
        val unlocked = viewModel.uiState.value.watchedMoviesState as WatchedMoviesUiState.Unlocked
        assertEquals(1, unlocked.movies.size)
        assertTrue(viewModel.uiState.value.header.isFollowing)
    }

    @Test
    fun wallState_whenOwnProfile_isUnlockedAndFollowButtonHidden() = runTest {
        val viewModel = FriendProfileViewModel("my_uid", fakeFollow, fakeWatchedMovie, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.header.isOwnProfile)
        assertTrue(viewModel.uiState.value.watchedMoviesState is WatchedMoviesUiState.Unlocked)
    }

    @Test
    fun profileLoading_finishesWhenProfileRequestCompletes() = runTest {
        val profileGate = CompletableDeferred<Result<User?>>()
        fakeFollow.profileGate = profileGate
        val viewModel = FriendProfileViewModel("friend_id", fakeFollow, fakeWatchedMovie, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        assertNull(viewModel.uiState.value.header.userProfile)
        assertEquals(WatchedMoviesUiState.Loading, viewModel.uiState.value.watchedMoviesState)

        profileGate.complete(Result.success(User("friend_id", "friend")))
        advanceUntilIdle()

        assertEquals("friend", viewModel.uiState.value.header.userProfile?.username)
        assertEquals(WatchedMoviesUiState.Locked, viewModel.uiState.value.watchedMoviesState)
    }

    @Test
    fun profileLoadFailureIsShownAndRetryLoadsProfileAgain() = runTest {
        fakeFollow.profileFailure = AppError.NetworkError()
        val viewModel = FriendProfileViewModel("friend_id", fakeFollow, fakeWatchedMovie, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.header.userProfile)
        assertEquals(R.string.error_network, viewModel.uiState.value.header.errorRes)
        assertEquals(1, fakeFollow.profileCalls)

        fakeFollow.profileFailure = null
        viewModel.retry()
        advanceUntilIdle()

        assertEquals("user_friend_id", viewModel.uiState.value.header.userProfile?.username)
        assertNull(viewModel.uiState.value.header.errorRes)
        assertEquals(2, fakeFollow.profileCalls)
    }

    @Test
    fun wallObservationFailureShowsErrorAndRetryRestoresMovies() = runTest {
        fakeFollow.followingIdsFlow.value = listOf("friend_id")
        fakeWatchedMovie.shouldFailObservation = true
        val viewModel = FriendProfileViewModel("friend_id", fakeFollow, fakeWatchedMovie, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(
            WatchedMoviesUiState.Error(R.string.error_network),
            viewModel.uiState.value.watchedMoviesState
        )

        fakeWatchedMovie.shouldFailObservation = false
        viewModel.retry()
        advanceUntilIdle()

        val unlocked = viewModel.uiState.value.watchedMoviesState as WatchedMoviesUiState.Unlocked
        assertEquals(1, unlocked.movies.size)
    }

    @Test
    fun toggleFollow_successFollowsAndUnfollowsUser() = runTest {
        val viewModel = FriendProfileViewModel("friend_id", fakeFollow, fakeWatchedMovie, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.toggleFollow()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.header.isFollowing)
        assertTrue(viewModel.uiState.value.watchedMoviesState is WatchedMoviesUiState.Unlocked)
        assertFalse(viewModel.uiState.value.isActionLoading)
        assertNull(viewModel.uiState.value.actionErrorRes)

        viewModel.toggleFollow()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.header.isFollowing)
        assertEquals(WatchedMoviesUiState.Locked, viewModel.uiState.value.watchedMoviesState)
    }

    @Test
    fun toggleFollow_failureSetsActionErrorRes() = runTest {
        fakeFollow.shouldFailFollow = true
        val viewModel = FriendProfileViewModel("friend_id", fakeFollow, fakeWatchedMovie, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.toggleFollow()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isActionLoading)
        assertEquals(R.string.error_network, viewModel.uiState.value.actionErrorRes)
    }

    @Test
    fun toggleUnfollow_failureKeepsFollowingAndDismissesError() = runTest {
        fakeFollow.followingIdsFlow.value = listOf("friend_id")
        fakeFollow.shouldFailFollow = true
        val viewModel = FriendProfileViewModel("friend_id", fakeFollow, fakeWatchedMovie, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.toggleFollow()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.header.isFollowing)
        assertFalse(viewModel.uiState.value.isActionLoading)
        assertEquals(R.string.error_network, viewModel.uiState.value.actionErrorRes)

        viewModel.dismissActionError()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.actionErrorRes)
    }

    @Test
    fun profileLoadFailure_preservesRelationshipStateAndAllowsUnfollow() = runTest {
        fakeFollow.followingIdsFlow.value = listOf("friend_id")
        fakeFollow.followerIdsFlow.value = listOf("my_uid", "other_uid")
        fakeFollow.profileFailure = AppError.NetworkError()

        val viewModel = FriendProfileViewModel("friend_id", fakeFollow, fakeWatchedMovie, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val header = viewModel.uiState.value.header
        assertNull(header.userProfile)
        assertEquals(R.string.error_network, header.errorRes)
        assertTrue(header.isFollowing)
        assertEquals(2, header.followersCount)
        assertEquals(1, header.followingCount)
        assertTrue(viewModel.uiState.value.watchedMoviesState is WatchedMoviesUiState.Unlocked)

        viewModel.toggleFollow()
        advanceUntilIdle()

        assertEquals(0, fakeFollow.followCalls)
        assertEquals(1, fakeFollow.unfollowCalls)
        assertFalse(viewModel.uiState.value.header.isFollowing)
        assertEquals(WatchedMoviesUiState.Locked, viewModel.uiState.value.watchedMoviesState)
        assertEquals(R.string.error_network, viewModel.uiState.value.header.errorRes)
    }
}
