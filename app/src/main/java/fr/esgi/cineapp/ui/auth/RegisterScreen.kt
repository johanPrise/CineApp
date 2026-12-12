package fr.esgi.cineapp.ui.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.esgi.cineapp.R
import fr.esgi.cineapp.ui.components.CinePrimaryButton
import fr.esgi.cineapp.ui.components.CineTextField

@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit,
    onRegisterSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthEvent.NavigateToHome -> onRegisterSuccess()
            }
        }
    }

    AuthFormLayout(modifier = modifier) {
        AuthHeader(
            title = stringResource(R.string.register_title)
        )

        Spacer(modifier = Modifier.height(32.dp))

        CineTextField(
            value = state.username,
            onValueChange = { viewModel.onUsernameChanged(it) },
            placeholder = stringResource(R.string.register_username_label),
            leadingIcon = Icons.Outlined.Person,
            errorRes = state.usernameError,
            hint = stringResource(R.string.register_username_hint),
            imeAction = ImeAction.Next,
            enabled = !state.isLoading
        )

        Spacer(modifier = Modifier.height(16.dp))

        CineTextField(
            value = state.email,
            onValueChange = { viewModel.onEmailChanged(it) },
            placeholder = stringResource(R.string.register_email_label),
            leadingIcon = Icons.Outlined.Email,
            errorRes = state.emailError,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            enabled = !state.isLoading
        )

        Spacer(modifier = Modifier.height(16.dp))

        CineTextField(
            value = state.password,
            onValueChange = { viewModel.onPasswordChanged(it) },
            placeholder = stringResource(R.string.register_password_label),
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            errorRes = state.passwordError,
            imeAction = ImeAction.Next,
            enabled = !state.isLoading
        )

        Spacer(modifier = Modifier.height(16.dp))

        CineTextField(
            value = state.confirmPassword,
            onValueChange = { viewModel.onConfirmPasswordChanged(it) },
            placeholder = stringResource(R.string.register_confirm_password_label),
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            errorRes = state.confirmPasswordError,
            imeAction = ImeAction.Done,
            onDone = { viewModel.submitRegister() },
            enabled = !state.isLoading
        )

        state.generalError?.let { errorRes ->
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(errorRes),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        CinePrimaryButton(
            text = stringResource(R.string.register_submit_button),
            onClick = { viewModel.submitRegister() },
            isLoading = state.isLoading
        )

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(
            onClick = onNavigateToLogin,
            enabled = !state.isLoading
        ) {
            Text(
                text = stringResource(R.string.register_to_login_link),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
