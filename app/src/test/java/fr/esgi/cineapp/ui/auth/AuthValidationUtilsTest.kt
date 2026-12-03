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
        assertEquals(R.string.error_field_required, AuthValidationUtils.validateEmail(""))
        assertEquals(R.string.error_invalid_email_format, AuthValidationUtils.validateEmail("invalid-email"))
        assertEquals(R.string.error_invalid_email_format, AuthValidationUtils.validateEmail("user@domain"))
    }

    @Test
    fun testValidateUsername() {
        assertNull(AuthValidationUtils.validateUsername("johndoe"))
        assertNull(AuthValidationUtils.validateUsername("  Johan "))
        assertNull(AuthValidationUtils.validateUsername("John_Doe.99"))
        assertNull(AuthValidationUtils.validateUsername("abc"))
        assertNull(AuthValidationUtils.validateUsername("a".repeat(20)))

        assertEquals(R.string.error_field_required, AuthValidationUtils.validateUsername("   "))
        assertEquals(R.string.error_invalid_username_format, AuthValidationUtils.validateUsername("jo"))
        assertEquals(R.string.error_invalid_username_format, AuthValidationUtils.validateUsername("jean dupont"))
        assertEquals(R.string.error_invalid_username_format, AuthValidationUtils.validateUsername("a".repeat(21)))
        assertEquals(R.string.error_invalid_username_format, AuthValidationUtils.validateUsername("john@doe"))
        assertEquals(R.string.error_invalid_username_format, AuthValidationUtils.validateUsername("john/doe"))
    }

    @Test
    fun testValidatePassword() {
        assertNull(AuthValidationUtils.validatePassword("123456"))
        assertNull(AuthValidationUtils.validatePassword("password123"))

        assertEquals(R.string.error_field_required, AuthValidationUtils.validatePassword(""))
        assertEquals(R.string.error_password_too_short, AuthValidationUtils.validatePassword("12345"))
    }

    @Test
    fun testValidateLoginPassword() {
        assertNull(AuthValidationUtils.validateLoginPassword("anyPassword"))
        assertNull(AuthValidationUtils.validateLoginPassword("123"))

        assertEquals(R.string.error_field_required, AuthValidationUtils.validateLoginPassword(""))
    }

    @Test
    fun testValidateConfirmPassword() {
        assertNull(AuthValidationUtils.validateConfirmPassword("secret123", "secret123"))

        assertEquals(R.string.error_field_required, AuthValidationUtils.validateConfirmPassword("secret123", ""))
        assertEquals(R.string.error_passwords_do_not_match, AuthValidationUtils.validateConfirmPassword("secret123", "secret456"))
    }
}
