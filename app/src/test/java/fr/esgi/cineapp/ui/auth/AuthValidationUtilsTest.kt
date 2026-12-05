package fr.esgi.cineapp.ui.auth

import fr.esgi.cineapp.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationUtilsTest {

    @Test
    fun testValidateEmail() {
        assertNull(AuthValidationUtils.validateEmail("user@example.com"))
        assertNull(AuthValidationUtils.validateEmail("  a@b.co "))
        assertNull(AuthValidationUtils.validateEmail("  test.user+tag@domain.co.fr  "))
        assertEquals(AuthValidationUtils.validateEmail(""), R.string.error_field_required)
        assertEquals(
            AuthValidationUtils.validateEmail("invalid-email"),
            R.string.error_invalid_email_format
        )
        assertEquals(
            AuthValidationUtils.validateEmail("user@domain"),
            R.string.error_invalid_email_format
        )
    }

    @Test
    fun testValidateUsername() {
        assertNull(AuthValidationUtils.validateUsername("johndoe"))
        assertNull(AuthValidationUtils.validateUsername("  Johan "))
        assertNull(AuthValidationUtils.validateUsername("John_Doe.99"))
        assertNull(AuthValidationUtils.validateUsername("abc"))
        assertNull(AuthValidationUtils.validateUsername("a".repeat(20)))

        assertEquals(AuthValidationUtils.validateUsername("   "), R.string.error_field_required)
        assertEquals(
            AuthValidationUtils.validateUsername("jo"),
            R.string.error_invalid_username_format
        )
        assertEquals(
            AuthValidationUtils.validateUsername("jean dupont"),
            R.string.error_invalid_username_format
        )
        assertEquals(R.string.error_invalid_username_format, AuthValidationUtils.validateUsername("a".repeat(21)))
        assertEquals(
            AuthValidationUtils.validateUsername("john@doe"),
            R.string.error_invalid_username_format
        )
        assertEquals(
            AuthValidationUtils.validateUsername("john/doe"),
            R.string.error_invalid_username_format
        )
    }

    @Test
    fun testValidatePassword() {
        assertNull(AuthValidationUtils.validatePassword("123456"))
        assertNull(AuthValidationUtils.validatePassword("password123"))

        assertEquals(AuthValidationUtils.validatePassword(""), R.string.error_field_required)
        assertEquals(
            AuthValidationUtils.validatePassword("12345"),
            R.string.error_password_too_short
        )
    }

    @Test
    fun testValidateLoginPassword() {
        assertNull(AuthValidationUtils.validateLoginPassword("anyPassword"))
        assertNull(AuthValidationUtils.validateLoginPassword("123"))

        assertEquals(AuthValidationUtils.validateLoginPassword(""), R.string.error_field_required)
    }

    @Test
    fun testValidateConfirmPassword() {
        assertNull(AuthValidationUtils.validateConfirmPassword("secret123", "secret123"))

        assertEquals(
            AuthValidationUtils.validateConfirmPassword("secret123", ""),
            R.string.error_field_required
        )
        assertEquals(
            AuthValidationUtils.validateConfirmPassword("secret123", "secret456"),
            R.string.error_passwords_do_not_match
        )
    }
}
