package fr.esgi.cineapp.ui.friends

import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FollowRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.User
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
class FriendsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeAuthRepository : AuthRepository {
        override val hasSession: Boolean = true
        override val currentEmail: String = "test@example.com"
        override val currentUserId: String = "my_uid"
        override val isSignedIn: Flow<Boolean> = MutableStateFlow(true)
        override suspend fun login(email: String, password: String): Result<User> = Result.success(User("my_uid", "myuser"))
        override suspend fun register(username: String, email: String, password: String): Result<User> = Result.success(User("my_uid", username))
        override suspend fun profileExists(): Result<Boolean> = Result.success(true)
        override suspend fun loadCurrentProfile(): Result<User?> = Result.success(User("my_uid", "myuser"))
        override suspend fun updateAvatarUrl(avatarUrl: String?): Result<Unit> = Result.success(Unit)
        override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = Result.success(Unit)
        override fun logout() {}
    }

    private class FakeFollowRepository : FollowRepository {
        var shouldFailSearch = false
        var shouldFailFollow = false
        val unfollowGates = mutableMapOf<String, CompletableDeferred<Result<Unit>>>()
        val followingIdsFlow = MutableStateFlow<List<String>>(emptyList())
        val followerIdsFlow = MutableStateFlow<List<String>>(emptyList())

        override suspend fun searchUsers(query: String, limit: Int): Result<List<User>> {
            if (shouldFailSearch) return Result.failure(AppError.NetworkError())
            val users = listOf(
                User("uid_alice", "alice"),
                User("uid_bob", "bob")
            )
            return Result.success(users.filter { it.username.contains(query, ignoreCase = true) })
        }

        override suspend fun getUserProfile(userId: String): Result<User?> = Result.success(User(userId, "user_$userId"))
        override suspend fun followUser(targetUserId: String): Result<Unit> {
            if (shouldFailFollow) return Result.failure(AppError.NetworkError())
            followingIdsFlow.value += targetUserId
            return Result.success(Unit)
        }

        override suspend fun unfollowUser(targetUserId: String): Result<Unit> {
            unfollowGates[targetUserId]?.let { gate ->
                val result = gate.await()
                if (result.isSuccess) {
                    followingIdsFlow.value -= targetUserId
                }
                return result
            }
            if (shouldFailFollow) return Result.failure(AppError.NetworkError())
            followingIdsFlow.value -= targetUserId
            return Result.success(Unit)
        }

        override suspend fun isFollowing(targetUserId: String): Result<Boolean> = Result.success(followingIdsFlow.value.contains(targetUserId))
        override fun observeIsFollowing(targetUserId: String): Flow<Boolean> = MutableStateFlow(followingIdsFlow.value.contains(targetUserId))
        override suspend fun getFollowing(userId: String): Result<List<User>> = Result.success(followingIdsFlow.value.map { User(it, "user_$it") })
        override suspend fun getFollowers(userId: String): Result<List<User>> = Result.success(followerIdsFlow.value.map { User(it, "user_$it") })
        override suspend fun getFollowingIds(userId: String): Result<List<String>> = Result.success(followingIdsFlow.value)
        override fun observeFollowingIds(userId: String): Flow<List<String>> = followingIdsFlow
        override fun observeFollowerIds(userId: String): Flow<List<String>> = followerIdsFlow
        override suspend fun getFollowingCount(userId: String): Result<Int> = Result.success(followingIdsFlow.value.size)
        override suspend fun getFollowersCount(userId: String): Result<Int> = Result.success(followerIdsFlow.value.size)
    }

    private lateinit var fakeAuth: FakeAuthRepository
    private lateinit var fakeFollow: FakeFollowRepository
    private lateinit var viewModel: FriendsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeAuth = FakeAuthRepository()
        fakeFollow = FakeFollowRepository()
        viewModel = FriendsViewModel(fakeFollow, fakeAuth)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun searchState_initialStateIsIdle() = runTest {
        backgroundScope.launch { viewModel.searchState.collect {} }
        assertEquals(SearchUiState.Idle, viewModel.searchState.value)
    }

    @Test
    fun searchState_shortQueryReturnsIdle() = runTest {
        backgroundScope.launch { viewModel.searchState.collect {} }
        viewModel.onSearchQueryChanged("a")
        advanceUntilIdle()
        assertEquals(SearchUiState.Idle, viewModel.searchState.value)
    }

    @Test
    fun searchState_validQueryReturnsMatchingResults() = runTest {
        backgroundScope.launch { viewModel.searchState.collect {} }
        viewModel.onSearchQueryChanged("ali")
        advanceUntilIdle()
        val state = viewModel.searchState.value
        assertTrue(state is SearchUiState.Success)
        val success = state as SearchUiState.Success
        assertEquals(1, success.users.size)
        assertEquals("alice", success.users[0].username)
    }

    @Test
    fun searchState_emptyResultsReturnsEmptyState() = runTest {
        backgroundScope.launch { viewModel.searchState.collect {} }
        viewModel.onSearchQueryChanged("nonexistent")
        advanceUntilIdle()
        assertEquals(SearchUiState.Empty, viewModel.searchState.value)
    }

    @Test
    fun searchState_networkFailureReturnsErrorState() = runTest {
        backgroundScope.launch { viewModel.searchState.collect {} }
        fakeFollow.shouldFailSearch = true
        viewModel.onSearchQueryChanged("ali")
        advanceUntilIdle()
        assertTrue(viewModel.searchState.value is SearchUiState.Error)
    }

    @Test
    fun toggleFollow_optimisticUpdateAndRollbackOnError() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        fakeFollow.shouldFailFollow = true
        val targetId = "uid_alice"

        viewModel.toggleFollow(targetId)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.followingIds.isEmpty())
        assertEquals(R.string.error_network, viewModel.uiState.value.actionErrorRes)
    }

    @Test
    fun toggleFollow_successAddsThenRemovesFollowingUser() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        val targetId = "uid_alice"

        viewModel.toggleFollow(targetId)
        advanceUntilIdle()

        assertTrue(targetId in viewModel.uiState.value.followingIds)
        assertEquals(listOf(targetId), viewModel.uiState.value.followingUsers.map { it.id })
        assertEquals(null, viewModel.uiState.value.actionErrorRes)

        viewModel.toggleFollow(targetId)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.followingIds.isEmpty())
        assertTrue(viewModel.uiState.value.followingUsers.isEmpty())
    }

    @Test
    fun toggleUnfollow_failureRestoresUserAndCanDismissError() = runTest {
        val targetId = "uid_alice"
        fakeFollow.followingIdsFlow.value = listOf(targetId)
        fakeFollow.shouldFailFollow = true
        val viewModel = FriendsViewModel(fakeFollow, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.toggleFollow(targetId)
        advanceUntilIdle()

        assertTrue(targetId in viewModel.uiState.value.followingIds)
        assertEquals(listOf(targetId), viewModel.uiState.value.followingUsers.map { it.id })
        assertEquals(R.string.error_network, viewModel.uiState.value.actionErrorRes)

        viewModel.dismissActionError()
        advanceUntilIdle()
        assertEquals(null, viewModel.uiState.value.actionErrorRes)
    }

    @Test
    fun emptySocialLists_completesLoadingInsteadOfSpinningForever() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(false, state.isLoadingLists)
        assertTrue(state.followingUsers.isEmpty())
        assertTrue(state.followerUsers.isEmpty())
    }

    @Test
    fun concurrentUnfollow_failureRestoresOnlyFailedUser() = runTest {
        fakeFollow.followingIdsFlow.value = listOf("uid_alice", "uid_bob")
        val viewModel = FriendsViewModel(fakeFollow, fakeAuth)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val unfollowAliceGate = CompletableDeferred<Result<Unit>>()
        fakeFollow.unfollowGates["uid_alice"] = unfollowAliceGate

        viewModel.toggleFollow("uid_alice")
        runCurrent()

        viewModel.toggleFollow("uid_bob")
        advanceUntilIdle()

        unfollowAliceGate.complete(Result.failure(AppError.NetworkError()))
        advanceUntilIdle()

        assertEquals(setOf("uid_alice"), viewModel.uiState.value.followingIds)
        assertEquals(listOf("uid_alice"), viewModel.uiState.value.followingUsers.map { it.id })
        assertEquals(R.string.error_network, viewModel.uiState.value.actionErrorRes)
    }
}
