package fr.esgi.cineapp.ui.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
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
fun LoginScreen(
    onNavigateToRegister: () -> Unit,
    onLoginSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthEvent.NavigateToHome -> onLoginSuccess()
            }
        }
    }

    AuthFormLayout(modifier = modifier) {
        AuthHeader(
            title = stringResource(R.string.login_title),
            subtitle = stringResource(R.string.login_subtitle)
        )

        Spacer(modifier = Modifier.height(32.dp))

        CineTextField(
            value = state.email,
            onValueChange = { viewModel.onEmailChanged(it) },
            placeholder = stringResource(R.string.login_email_label),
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
            placeholder = stringResource(R.string.login_password_label),
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            errorRes = state.passwordError,
            imeAction = ImeAction.Done,
            onDone = { viewModel.submitLogin() },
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
            text = stringResource(R.string.login_submit_button),
            onClick = { viewModel.submitLogin() },
            isLoading = state.isLoading
        )

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(
            onClick = onNavigateToRegister,
            enabled = !state.isLoading
        ) {
            Text(
                text = stringResource(R.string.login_to_register_link),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
