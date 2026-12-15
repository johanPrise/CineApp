package fr.esgi.cineapp.ui.auth

import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.User
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeAuthRepository : AuthRepository {
        override val hasSession = false
        override val currentEmail: String? = null
        override val currentUserId: String? = null
        override val isSignedIn: Flow<Boolean> = MutableStateFlow(false)

        var loginResult: Result<User> = Result.success(User("user-1", "cinefan"))
        var registerResult: Result<User> = Result.success(User("user-1", "cinefan"))
        var resetEmailResult: Result<Unit> = Result.success(Unit)
        var loginCalls = 0
        var registerCalls = 0
        var resetEmailCalls = 0
        var loginCredentials: Pair<String, String>? = null
        var registration: Triple<String, String, String>? = null
        var resetEmail: String? = null

        override suspend fun login(email: String, password: String): Result<User> {
            loginCalls++
            loginCredentials = email to password
            return loginResult
        }

        override suspend fun register(
            username: String,
            email: String,
            password: String
        ): Result<User> {
            registerCalls++
            registration = Triple(username, email, password)
            return registerResult
        }

        override suspend fun profileExists(): Result<Boolean> = Result.success(false)
        override suspend fun loadCurrentProfile(): Result<User?> = Result.success(null)
        override suspend fun updateAvatarUrl(avatarUrl: String?): Result<Unit> = Result.success(Unit)

        override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
            resetEmailCalls++
            resetEmail = email
            return resetEmailResult
        }

        override fun logout() = Unit
    }

    private lateinit var repository: FakeAuthRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeAuthRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun submitLogin_invalidFieldsDoNotCallRepository() = runTest {
        val viewModel = AuthViewModel(repository)
        viewModel.onEmailChanged("invalid")
        viewModel.onPasswordChanged("")

        viewModel.submitLogin()

        assertEquals(R.string.error_invalid_email_format, viewModel.state.value.emailError)
        assertEquals(R.string.error_field_required, viewModel.state.value.passwordError)
        assertEquals(0, repository.loginCalls)

        val invalidEmailOnly = AuthViewModel(repository)
        invalidEmailOnly.onEmailChanged("invalid")
        invalidEmailOnly.onPasswordChanged("secret")
        invalidEmailOnly.submitLogin()
        assertEquals(R.string.error_invalid_email_format, invalidEmailOnly.state.value.emailError)
        assertEquals(null, invalidEmailOnly.state.value.passwordError)

        val missingPasswordOnly = AuthViewModel(repository)
        missingPasswordOnly.onEmailChanged("cinefan@example.com")
        missingPasswordOnly.onPasswordChanged("")
        missingPasswordOnly.submitLogin()
        assertEquals(null, missingPasswordOnly.state.value.emailError)
        assertEquals(R.string.error_field_required, missingPasswordOnly.state.value.passwordError)
        assertEquals(0, repository.loginCalls)
    }

    @Test
    fun submitLogin_successEmitsNavigationEvent() = runTest {
        val viewModel = AuthViewModel(repository)
        val event = async(start = CoroutineStart.UNDISPATCHED) { viewModel.events.first() }
        viewModel.onEmailChanged("cinefan@example.com")
        viewModel.onPasswordChanged("secret")

        viewModel.submitLogin()
        advanceUntilIdle()

        assertEquals(1, repository.loginCalls)
        assertEquals("cinefan@example.com" to "secret", repository.loginCredentials)
        assertEquals(AuthEvent.NavigateToHome, event.await())
        assertTrue(viewModel.state.value.isLoading)

        viewModel.submitLogin()
        advanceUntilIdle()
        assertEquals(1, repository.loginCalls)
    }

    @Test
    fun submitLogin_invalidCredentialsSetsErrorAndStopsLoading() = runTest {
        repository.loginResult = Result.failure(AppError.InvalidCredentials())
        val viewModel = AuthViewModel(repository)
        viewModel.onEmailChanged("cinefan@example.com")
        viewModel.onPasswordChanged("secret")

        viewModel.submitLogin()
        advanceUntilIdle()

        assertEquals(R.string.error_invalid_credentials, viewModel.state.value.generalError)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun submitRegister_passwordMismatchPreventsRepositoryCall() = runTest {
        val viewModel = AuthViewModel(repository)
        viewModel.onUsernameChanged("cinefan")
        viewModel.onEmailChanged("cinefan@example.com")
        viewModel.onPasswordChanged("secret1")
        viewModel.onConfirmPasswordChanged("secret2")

        viewModel.submitRegister()

        assertEquals(R.string.error_passwords_do_not_match, viewModel.state.value.confirmPasswordError)
        assertEquals(0, repository.registerCalls)
    }

    @Test
    fun submitRegister_invalidFieldsShowsEachFieldErrorWithoutCallingRepository() = runTest {
        val viewModel = AuthViewModel(repository)
        viewModel.onUsernameChanged("")
        viewModel.onEmailChanged("invalid")
        viewModel.onPasswordChanged("12345")
        viewModel.onConfirmPasswordChanged("different")

        viewModel.submitRegister()

        assertEquals(R.string.error_field_required, viewModel.state.value.usernameError)
        assertEquals(R.string.error_invalid_email_format, viewModel.state.value.emailError)
        assertEquals(R.string.error_password_too_short, viewModel.state.value.passwordError)
        assertEquals(R.string.error_passwords_do_not_match, viewModel.state.value.confirmPasswordError)
        assertEquals(0, repository.registerCalls)

        val invalidEmailOnly = AuthViewModel(repository)
        setValidRegistration(invalidEmailOnly)
        invalidEmailOnly.onEmailChanged("invalid")
        invalidEmailOnly.submitRegister()
        assertEquals(null, invalidEmailOnly.state.value.usernameError)
        assertEquals(R.string.error_invalid_email_format, invalidEmailOnly.state.value.emailError)
        assertEquals(null, invalidEmailOnly.state.value.passwordError)
        assertEquals(null, invalidEmailOnly.state.value.confirmPasswordError)

        val invalidPasswordOnly = AuthViewModel(repository)
        setValidRegistration(invalidPasswordOnly)
        invalidPasswordOnly.onPasswordChanged("12345")
        invalidPasswordOnly.onConfirmPasswordChanged("12345")
        invalidPasswordOnly.submitRegister()
        assertEquals(null, invalidPasswordOnly.state.value.usernameError)
        assertEquals(null, invalidPasswordOnly.state.value.emailError)
        assertEquals(R.string.error_password_too_short, invalidPasswordOnly.state.value.passwordError)
        assertEquals(null, invalidPasswordOnly.state.value.confirmPasswordError)
        assertEquals(0, repository.registerCalls)
    }

    @Test
    fun submitRegister_repositoryErrorsMapToTheirFields() = runTest {
        data class Expected(
            val error: AppError,
            val usernameError: Int? = null,
            val emailError: Int? = null,
            val passwordError: Int? = null
        )

        val cases = listOf(
            Expected(AppError.UsernameAlreadyTaken(), usernameError = R.string.error_username_taken),
            Expected(AppError.UserCollision(), emailError = R.string.error_email_already_used),
            Expected(AppError.InvalidEmailFormat(), emailError = R.string.error_invalid_email_format),
            Expected(AppError.WeakPassword(), passwordError = R.string.error_password_too_short)
        )

        cases.forEach { expected ->
            repository.registerResult = Result.failure(expected.error)
            val viewModel = AuthViewModel(repository)
            setValidRegistration(viewModel)

            viewModel.submitRegister()
            advanceUntilIdle()

            assertEquals(expected.usernameError, viewModel.state.value.usernameError)
            assertEquals(expected.emailError, viewModel.state.value.emailError)
            assertEquals(expected.passwordError, viewModel.state.value.passwordError)
            assertFalse(viewModel.state.value.isLoading)
        }

        assertEquals(cases.size, repository.registerCalls)
    }

    @Test
    fun submitRegister_successEmitsNavigationEvent() = runTest {
        val viewModel = AuthViewModel(repository)
        val event = async(start = CoroutineStart.UNDISPATCHED) { viewModel.events.first() }
        viewModel.onUsernameChanged("cinefan")
        viewModel.onEmailChanged("cinefan@example.com")
        viewModel.onPasswordChanged("secret1")
        viewModel.onConfirmPasswordChanged("secret1")

        viewModel.submitRegister()
        advanceUntilIdle()

        assertEquals(1, repository.registerCalls)
        assertEquals(Triple("cinefan", "cinefan@example.com", "secret1"), repository.registration)
        assertEquals(AuthEvent.NavigateToHome, event.await())

        viewModel.submitRegister()
        advanceUntilIdle()
        assertEquals(1, repository.registerCalls)
    }

    @Test
    fun submitLogin_repositoryErrorsMapToGeneralErrors() = runTest {
        val cases = listOf(
            AppError.ProfileMissing() to R.string.error_profile_missing,
            AppError.NetworkError() to R.string.error_network,
            AppError.TooManyRequests() to R.string.error_too_many_requests,
            AppError.Unknown() to R.string.error_unknown
        )

        cases.forEach { (error, expectedMessage) ->
            repository.loginResult = Result.failure(error)
            val viewModel = AuthViewModel(repository)
            viewModel.onEmailChanged("cinefan@example.com")
            viewModel.onPasswordChanged("secret")

            viewModel.submitLogin()
            advanceUntilIdle()

            assertEquals(expectedMessage, viewModel.state.value.generalError)
            assertFalse(viewModel.state.value.isLoading)
        }

        assertEquals(cases.size, repository.loginCalls)
    }

    @Test
    fun sendPasswordResetEmail_invalidEmailDoesNotCallRepository() = runTest {
        val viewModel = AuthViewModel(repository)

        viewModel.sendPasswordResetEmail("invalid")

        assertEquals(R.string.error_invalid_email_format, viewModel.state.value.resetEmailErrorRes)
        assertEquals(0, repository.resetEmailCalls)
    }

    @Test
    fun sendPasswordResetEmail_successUpdatesState() = runTest {
        val viewModel = AuthViewModel(repository)

        viewModel.sendPasswordResetEmail("cinefan@example.com")
        advanceUntilIdle()

        assertEquals(1, repository.resetEmailCalls)
        assertEquals("cinefan@example.com", repository.resetEmail)
        assertFalse(viewModel.state.value.isSendingResetEmail)
        assertEquals(R.string.forgot_password_success_message, viewModel.state.value.resetEmailSuccessMessage)
    }

    @Test
    fun forgotPasswordDialog_openAndDismissClearsResetFeedback() = runTest {
        val viewModel = AuthViewModel(repository)
        viewModel.sendPasswordResetEmail("invalid")
        assertEquals(R.string.error_invalid_email_format, viewModel.state.value.resetEmailErrorRes)

        viewModel.openForgotPasswordDialog()

        assertTrue(viewModel.state.value.showForgotPasswordDialog)
        assertEquals(null, viewModel.state.value.resetEmailErrorRes)
        assertEquals(null, viewModel.state.value.resetEmailSuccessMessage)

        viewModel.sendPasswordResetEmail("cinefan@example.com")
        advanceUntilIdle()
        assertEquals(
            R.string.forgot_password_success_message,
            viewModel.state.value.resetEmailSuccessMessage
        )

        viewModel.dismissForgotPasswordDialog()

        assertFalse(viewModel.state.value.showForgotPasswordDialog)
        assertEquals(null, viewModel.state.value.resetEmailErrorRes)
        assertEquals(null, viewModel.state.value.resetEmailSuccessMessage)
    }

    @Test
    fun sendPasswordResetEmail_networkFailureShowsNetworkError() = runTest {
        repository.resetEmailResult = Result.failure(AppError.NetworkError())
        val viewModel = AuthViewModel(repository)

        viewModel.sendPasswordResetEmail("cinefan@example.com")
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isSendingResetEmail)
        assertEquals(R.string.error_network, viewModel.state.value.resetEmailErrorRes)

        repository.resetEmailResult = Result.failure(IllegalStateException("unexpected"))
        viewModel.sendPasswordResetEmail("cinefan@example.com")
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isSendingResetEmail)
        assertEquals(R.string.error_invalid_email_format, viewModel.state.value.resetEmailErrorRes)
    }

    private fun setValidRegistration(viewModel: AuthViewModel) {
        viewModel.onUsernameChanged("cinefan")
        viewModel.onEmailChanged("cinefan@example.com")
        viewModel.onPasswordChanged("secret123")
        viewModel.onConfirmPasswordChanged("secret123")
    }
}
