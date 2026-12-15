package fr.esgi.cineapp.data.remote

import fr.esgi.cineapp.model.AppError
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException

class AppErrorTest {

    @Test
    fun socketTimeoutMapsToTimeout() {
        assertTrue(SocketTimeoutException().toAppError() is AppError.Timeout)
    }

    @Test
    fun unexpectedFailureMapsToUnknownAndPreservesCause() {
        val failure = IllegalStateException("unexpected")

        val error = failure.toAppError()

        assertTrue(error is AppError.Unknown)
        assertSame(failure, error.cause)
    }
}
