package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.model.AppError
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreExceptionMapperTest {

    @Test
    fun appError_isReturnedUnchanged() {
        val cannotFollowSelf = AppError.CannotFollowSelf()
        val invalidReview = AppError.InvalidReview()
        assertSame(cannotFollowSelf, mapFirestoreException(cannotFollowSelf))
        assertSame(invalidReview, mapFirestoreException(invalidReview))
    }

    @Test
    fun firestoreCodeNames_mapToExpectedDomainErrors() {
        val cause = RuntimeException("firestore")

        assertTrue(mapFirestoreCodeName("UNAVAILABLE", cause) is AppError.NetworkError)
        assertTrue(mapFirestoreCodeName("PERMISSION_DENIED", cause) is AppError.Unauthorized)
        assertTrue(mapFirestoreCodeName("UNAUTHENTICATED", cause) is AppError.Unauthorized)
        assertTrue(mapFirestoreCodeName("NOT_FOUND", cause) is AppError.NotFound)
        assertTrue(mapFirestoreCodeName("RESOURCE_EXHAUSTED", cause) is AppError.TooManyRequests)

        val unknown = mapFirestoreCodeName("INTERNAL", cause)
        assertTrue(unknown is AppError.Unknown)
        assertSame(cause, unknown.cause)
    }

    @Test
    fun firestoreRunCatching_returnsBlockValue() {
        assertEquals(Result.success("saved"), firestoreRunCatching { "saved" })
    }

    @Test
    fun firestoreRunCatching_mapsFailureAndPreservesCause() {
        val cause = IllegalStateException("write failed")

        val result = firestoreRunCatching<String> { throw cause }
        assertTrue(result.isFailure)
        val error = result.exceptionOrNull() as AppError.Unknown

        assertSame(cause, error.cause)
    }

    @Test
    fun firestoreRunCatching_rethrowsCancellation() {
        val cancellation = CancellationException("cancelled")

        val thrown = try {
            firestoreRunCatching<String> { throw cancellation }
            throw AssertionError("Expected cancellation to be rethrown")
        } catch (error: CancellationException) {
            error
        }

        assertSame(cancellation, thrown)
    }

    @Test
    fun genericException_mapsToUnknownPreservingCause() {
        val cause = IllegalStateException("boom")
        val mapped = mapFirestoreException(cause)

        assertTrue(mapped is AppError.Unknown)
        assertSame(cause, mapped.cause)
    }
}
