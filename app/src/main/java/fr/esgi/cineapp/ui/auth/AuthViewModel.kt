package fr.esgi.cineapp.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.model.AppError
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class AuthFormState(
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val showForgotPasswordDialog: Boolean = false,
    val isSendingResetEmail: Boolean = false,
    @StringRes val resetEmailSuccessMessage: Int? = null,
    @StringRes val resetEmailErrorRes: Int? = null,
    @StringRes val usernameError: Int? = null,
    @StringRes val emailError: Int? = null,
    @StringRes val passwordError: Int? = null,
    @StringRes val confirmPasswordError: Int? = null,
    @StringRes val generalError: Int? = null
)

sealed interface AuthEvent {
    object NavigateToHome : AuthEvent
}

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AuthFormState())
    val state: StateFlow<AuthFormState> = _state.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events: Flow<AuthEvent> = _events.receiveAsFlow()

    fun onUsernameChanged(value: String) {
        _state.value = _state.value.copy(
            username = value,
            usernameError = null,
            generalError = null
        )
    }

    fun onEmailChanged(value: String) {
        _state.value = _state.value.copy(
            email = value,
            emailError = null,
            generalError = null
        )
    }

    fun onPasswordChanged(value: String) {
        _state.value = _state.value.copy(
            password = value,
            passwordError = null,
            generalError = null
        )
    }

    fun onConfirmPasswordChanged(value: String) {
        _state.value = _state.value.copy(
            confirmPassword = value,
            confirmPasswordError = null,
            generalError = null
        )
    }

    fun submitLogin() {
        if (_state.value.isLoading) return

        val current = _state.value
        val emailErr = AuthValidationUtils.validateEmail(current.email)
        val passErr = AuthValidationUtils.validateLoginPassword(current.password)

        if (emailErr != null || passErr != null) {
            _state.value = current.copy(
                emailError = emailErr,
                passwordError = passErr
            )
            return
        }

        _state.value = current.copy(isLoading = true, generalError = null)

        viewModelScope.launch {
            authRepository.login(current.email, current.password).fold(
                onSuccess = {
                    // isLoading reste à true : l'écran navigue, inutile de réarmer le bouton.
                    _events.send(AuthEvent.NavigateToHome)
                },
                onFailure = { e ->
                    _state.value = _state.value.withError(e)
                }
            )
        }
    }

    fun submitRegister() {
        if (_state.value.isLoading) return

        val current = _state.value
        val usernameErr = AuthValidationUtils.validateUsername(current.username)
        val emailErr = AuthValidationUtils.validateEmail(current.email)
        val passErr = AuthValidationUtils.validatePassword(current.password)
        val confirmErr = AuthValidationUtils.validateConfirmPassword(current.password, current.confirmPassword)

        if (usernameErr != null || emailErr != null || passErr != null || confirmErr != null) {
            _state.value = current.copy(
                usernameError = usernameErr,
                emailError = emailErr,
                passwordError = passErr,
                confirmPasswordError = confirmErr
            )
            return
        }

        _state.value = current.copy(isLoading = true, generalError = null)

        viewModelScope.launch {
            // Normalisation (trim / lowercase) gérée côté repository, une seule fois.
            authRepository.register(current.username, current.email, current.password).fold(
                onSuccess = {
                    // isLoading reste à true : l'écran navigue, inutile de réarmer le bouton.
                    _events.send(AuthEvent.NavigateToHome)
                },
                onFailure = { e ->
                    _state.value = _state.value.withError(e)
                }
            )
        }
    }

    fun openForgotPasswordDialog() {
        _state.value = _state.value.copy(
            showForgotPasswordDialog = true,
            resetEmailErrorRes = null,
            resetEmailSuccessMessage = null
        )
    }

    fun dismissForgotPasswordDialog() {
        _state.value = _state.value.copy(
            showForgotPasswordDialog = false,
            resetEmailErrorRes = null,
            resetEmailSuccessMessage = null
        )
    }

    fun sendPasswordResetEmail(resetEmail: String) {
        val emailErr = AuthValidationUtils.validateEmail(resetEmail)
        if (emailErr != null) {
            _state.value = _state.value.copy(resetEmailErrorRes = emailErr)
            return
        }

        _state.value = _state.value.copy(isSendingResetEmail = true, resetEmailErrorRes = null)

        viewModelScope.launch {
            authRepository.sendPasswordResetEmail(resetEmail).fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        isSendingResetEmail = false,
                        resetEmailSuccessMessage = R.string.forgot_password_success_message,
                        resetEmailErrorRes = null
                    )
                },
                onFailure = { e ->
                    val errRes = when (e) {
                        is AppError.NetworkError -> R.string.error_network
                        else -> R.string.error_invalid_email_format
                    }
                    _state.value = _state.value.copy(
                        isSendingResetEmail = false,
                        resetEmailErrorRes = errRes
                    )
                }
            )
        }
    }

    private fun AuthFormState.withError(e: Throwable): AuthFormState = when (e) {
        is AppError.UsernameAlreadyTaken ->
            copy(isLoading = false, usernameError = R.string.error_username_taken)
        is AppError.UserCollision ->
            copy(isLoading = false, emailError = R.string.error_email_already_used)
        is AppError.InvalidEmailFormat ->
            copy(isLoading = false, emailError = R.string.error_invalid_email_format)
        is AppError.WeakPassword ->
            copy(isLoading = false, passwordError = R.string.error_password_too_short)
        is AppError.InvalidCredentials ->
            copy(isLoading = false, generalError = R.string.error_invalid_credentials)
        is AppError.ProfileMissing ->
            copy(isLoading = false, generalError = R.string.error_profile_missing)
        is AppError.NetworkError ->
            copy(isLoading = false, generalError = R.string.error_network)
        is AppError.TooManyRequests ->
            copy(isLoading = false, generalError = R.string.error_too_many_requests)
        else ->
            copy(isLoading = false, generalError = R.string.error_unknown)
    }
}
