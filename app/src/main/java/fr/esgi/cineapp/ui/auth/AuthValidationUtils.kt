package fr.esgi.cineapp.ui.auth

import androidx.annotation.StringRes
import fr.esgi.cineapp.R
import fr.esgi.cineapp.model.normalizeEmail
import fr.esgi.cineapp.model.normalizeUsername

object AuthValidationUtils {
    private val USERNAME_REGEX = Regex("^[a-z0-9_.]{3,20}$")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    const val MIN_PASSWORD_LENGTH = 6

    @StringRes
    fun validateUsername(raw: String): Int? {
        val v = raw.normalizeUsername()
        return when {
            v.isBlank() -> R.string.error_field_required
            !v.matches(USERNAME_REGEX) -> R.string.error_invalid_username_format
            else -> null
        }
    }

    @StringRes
    fun validateEmail(raw: String): Int? {
        val v = raw.normalizeEmail()
        return when {
            v.isBlank() -> R.string.error_field_required
            !v.matches(EMAIL_REGEX) -> R.string.error_invalid_email_format
            else -> null
        }
    }

    @StringRes
    fun validatePassword(p: String): Int? =
        when {
            p.isBlank() -> R.string.error_field_required
            p.length < MIN_PASSWORD_LENGTH -> R.string.error_password_too_short
            else -> null
        }

    @StringRes
    fun validateLoginPassword(p: String): Int? =
        if (p.isBlank()) R.string.error_field_required else null

    @StringRes
    fun validateConfirmPassword(p: String, confirm: String): Int? =
        when {
            confirm.isBlank() -> R.string.error_field_required
            p != confirm -> R.string.error_passwords_do_not_match
            else -> null
        }
}
