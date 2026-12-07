package fr.esgi.cineapp.ui.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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

        Spacer(modifier = Modifier.height(4.dp))

        TextButton(
            onClick = viewModel::openForgotPasswordDialog,
            modifier = Modifier.align(Alignment.End),
            enabled = !state.isLoading
        ) {
            Text(
                text = stringResource(R.string.login_forgot_password_link),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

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

    if (state.showForgotPasswordDialog) {
        ForgotPasswordDialog(
            initialEmail = state.email,
            isSending = state.isSendingResetEmail,
            errorRes = state.resetEmailErrorRes,
            successRes = state.resetEmailSuccessMessage,
            onDismiss = viewModel::dismissForgotPasswordDialog,
            onSend = viewModel::sendPasswordResetEmail
        )
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    isSending: Boolean,
    @StringRes errorRes: Int?,
    @StringRes successRes: Int?,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var emailInput by remember(initialEmail) { mutableStateOf(initialEmail) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.forgot_password_dialog_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.forgot_password_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                CineTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    placeholder = stringResource(R.string.login_email_label),
                    leadingIcon = Icons.Outlined.Email,
                    keyboardType = KeyboardType.Email,
                    errorRes = errorRes,
                    enabled = !isSending
                )

                successRes?.let { succ ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(succ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSend(emailInput) },
                enabled = !isSending && emailInput.isNotBlank()
            ) {
                if (isSending) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(text = stringResource(R.string.forgot_password_send_button))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}
