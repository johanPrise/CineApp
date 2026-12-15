package fr.esgi.cineapp.ui.navigation

import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.User
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeAuthRepository : AuthRepository {
        override var hasSession: Boolean = true
        override val currentEmail: String = "test@example.com"
        override val currentUserId: String = "uid_1"
        val signedInFlow = MutableStateFlow(true)
        override val isSignedIn: Flow<Boolean> = signedInFlow

        var profileExistsResult: Result<Boolean> = Result.success(true)
        var pendingProfileExists: CompletableDeferred<Result<Boolean>>? = null
        var profileExistsCancelled = false
        var logoutCalled = false

        override suspend fun login(email: String, password: String): Result<User> =
            Result.success(User("uid_1", "user"))

        override suspend fun register(username: String, email: String, password: String): Result<User> =
            Result.success(User("uid_1", username))

        override suspend fun profileExists(): Result<Boolean> {
            val pending = pendingProfileExists ?: return profileExistsResult
            return try {
                pending.await()
            } catch (error: CancellationException) {
                profileExistsCancelled = true
                throw error
            }
        }

        override suspend fun loadCurrentProfile(): Result<User?> =
            Result.success(User("uid_1", "user"))

        override suspend fun updateAvatarUrl(avatarUrl: String?): Result<Unit> = Result.success(Unit)

        override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = Result.success(Unit)

        override fun logout() {
            logoutCalled = true
            hasSession = false
            signedInFlow.value = false
        }
    }

    private lateinit var fakeAuth: FakeAuthRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeAuth = FakeAuthRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun noSession_setsLoggedOut() = runTest {
        fakeAuth.hasSession = false
        fakeAuth.signedInFlow.value = false
        val viewModel = SessionViewModel(fakeAuth)
        advanceUntilIdle()

        assertEquals(SessionState.LoggedOut, viewModel.state.value)
    }

    @Test
    fun profileExistsTrue_setsLoggedIn() = runTest {
        fakeAuth.profileExistsResult = Result.success(true)
        val viewModel = SessionViewModel(fakeAuth)
        advanceUntilIdle()

        assertEquals(SessionState.LoggedIn, viewModel.state.value)
    }

    @Test
    fun profileExistsFalse_logsOutAndSetsLoggedOut() = runTest {
        fakeAuth.profileExistsResult = Result.success(false)
        val viewModel = SessionViewModel(fakeAuth)
        advanceUntilIdle()

        assertTrue(fakeAuth.logoutCalled)
        assertEquals(SessionState.LoggedOut, viewModel.state.value)
    }

    @Test
    fun profileExistsNetworkError_setsErrorInsteadOfBypassingVerification() = runTest {
        fakeAuth.profileExistsResult = Result.failure(AppError.NetworkError())
        val viewModel = SessionViewModel(fakeAuth)
        advanceUntilIdle()

        assertEquals(SessionState.Error, viewModel.state.value)
    }

    @Test
    fun profileExistsNoConnectionOrUnknown_setsErrorAndRecoversOnRetry() = runTest {
        fakeAuth.profileExistsResult = Result.failure(AppError.NoConnection())
        val viewModel = SessionViewModel(fakeAuth)
        advanceUntilIdle()
        assertEquals(SessionState.Error, viewModel.state.value)

        fakeAuth.profileExistsResult = Result.failure(AppError.Unknown())
        viewModel.retry()
        advanceUntilIdle()
        assertEquals(SessionState.Error, viewModel.state.value)

        fakeAuth.profileExistsResult = Result.success(true)
        viewModel.retry()
        advanceUntilIdle()
        assertEquals(SessionState.LoggedIn, viewModel.state.value)
    }

    @Test
    fun whenLoggedOut_refreshSessionDoesNotTransitionToLoading() = runTest {
        fakeAuth.hasSession = false
        fakeAuth.signedInFlow.value = false
        val viewModel = SessionViewModel(fakeAuth)
        advanceUntilIdle()
        assertEquals(SessionState.LoggedOut, viewModel.state.value)

        fakeAuth.hasSession = true
        fakeAuth.signedInFlow.value = true
        assertEquals(SessionState.LoggedOut, viewModel.state.value)

        advanceUntilIdle()
        assertEquals(SessionState.LoggedIn, viewModel.state.value)
    }

    @Test
    fun logout_cancelsPendingRefreshJob() = runTest {
        fakeAuth.pendingProfileExists = CompletableDeferred()
        val viewModel = SessionViewModel(fakeAuth)
        advanceUntilIdle()

        assertEquals(SessionState.Loading, viewModel.state.value)
        viewModel.logout()
        advanceUntilIdle()

        assertTrue(fakeAuth.logoutCalled)
        assertTrue(fakeAuth.profileExistsCancelled)
        assertEquals(SessionState.LoggedOut, viewModel.state.value)
    }
}
