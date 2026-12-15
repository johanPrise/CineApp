package fr.esgi.cineapp.data.repository

import com.google.firebase.Timestamp
import fr.esgi.cineapp.model.AppError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.Date

class FirestoreExtensionsTest {

    @Test
    fun requireNonBlankId_returnsOriginalValueAndRejectsBlank() {
        assertEquals(" uid ", requireNonBlankId(" uid "))
        assertThrows(AppError.NotFound::class.java) {
            requireNonBlankId("   ")
        }
    }

    @Test
    fun requirePositiveMovieId_returnsPositiveValueAndRejectsNonPositive() {
        assertEquals(42, requirePositiveMovieId(42))
        assertThrows(AppError.NotFound::class.java) {
            requirePositiveMovieId(0)
        }
        assertThrows(AppError.NotFound::class.java) {
            requirePositiveMovieId(-1)
        }
    }

    @Test
    fun toTimestampMillisOrZero_convertsTimestamp() {
        val millis = 1_700_000_000_000L
        val timestamp = Timestamp(Date(millis))

        assertEquals(millis, timestamp.toTimestampMillisOrZero())
    }

    @Test
    fun toTimestampMillisOrZero_convertsLongAndOtherNumbers() {
        val millis = 1_700_000_123_000L

        assertEquals(millis, millis.toTimestampMillisOrZero())
        assertEquals(1234L, 1234.5.toTimestampMillisOrZero())
        assertEquals(42L, 42.toTimestampMillisOrZero())
    }

    @Test
    fun toTimestampMillisOrZero_convertsDate() {
        val millis = 1_650_000_000_000L
        val date = Date(millis)

        assertEquals(millis, date.toTimestampMillisOrZero())
    }

    @Test
    fun toTimestampMillisOrZero_nullOrUnsupportedType_returnsZero() {
        assertEquals(0L, null.toTimestampMillisOrZero())
        assertEquals(0L, "not-a-timestamp".toTimestampMillisOrZero())
        assertEquals(0L, Any().toTimestampMillisOrZero())
    }
}
