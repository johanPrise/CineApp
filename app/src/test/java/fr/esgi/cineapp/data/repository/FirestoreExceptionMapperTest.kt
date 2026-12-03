package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.model.AppError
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
    fun genericException_mapsToUnknownPreservingCause() {
        val cause = IllegalStateException("boom")
        val mapped = mapFirestoreException(cause)

        assertTrue(mapped is AppError.Unknown)
        assertSame(cause, mapped.cause)
    }
}
