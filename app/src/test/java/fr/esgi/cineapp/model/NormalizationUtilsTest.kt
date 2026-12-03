package fr.esgi.cineapp.model

import org.junit.Assert.assertEquals
import org.junit.Test

class NormalizationUtilsTest {

    @Test
    fun testNormalizeUsername() {
        assertEquals("johan", "  Johan ".normalizeUsername())
        assertEquals("", "".normalizeUsername())
        assertEquals("alex_cinema.99", "  Alex_Cinema.99  ".normalizeUsername())
    }

    @Test
    fun testNormalizeEmail() {
        assertEquals("USER@Domain.COM", "  USER@Domain.COM  ".normalizeEmail())
        assertEquals("alex@email.com", " alex@email.com ".normalizeEmail())
        assertEquals("", "".normalizeEmail())
    }
}
