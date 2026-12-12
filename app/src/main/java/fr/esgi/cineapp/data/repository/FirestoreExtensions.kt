package fr.esgi.cineapp.data.repository

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import fr.esgi.cineapp.model.AppError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.Date

internal inline fun <T> firestoreRunCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(mapFirestoreException(e))
    }

internal fun mapFirestoreException(e: Throwable): AppError = when (e) {
    is AppError -> e
    is FirebaseNetworkException -> AppError.NetworkError()
    is FirebaseTooManyRequestsException -> AppError.TooManyRequests()
    is FirebaseFirestoreException -> mapFirestoreCodeName(e.code.name, e)
    else -> AppError.Unknown(e)
}

internal fun mapFirestoreCodeName(codeName: String, cause: Throwable): AppError = when (codeName) {
    "UNAVAILABLE" -> AppError.NetworkError()
    "PERMISSION_DENIED", "UNAUTHENTICATED" -> AppError.Unauthorized()
    "NOT_FOUND" -> AppError.NotFound()
    "RESOURCE_EXHAUSTED" -> AppError.TooManyRequests()
    else -> AppError.Unknown(cause)
}

internal fun FirebaseAuth.requireUid(): String =
    currentUser?.uid ?: throw AppError.Unauthorized()

internal fun requireNonBlankId(id: String): String {
    if (id.isBlank()) throw AppError.NotFound()
    return id
}

internal fun requirePositiveMovieId(movieId: Int): Int {
    if (movieId <= 0) throw AppError.NotFound()
    return movieId
}

internal fun Query.pageBefore(
    timestampField: String,
    beforeMillis: Long?,
    limit: Int
): Query {
    var paged = orderBy(timestampField, Query.Direction.DESCENDING)
    if (beforeMillis != null) {
        paged = paged.whereLessThan(timestampField, Timestamp(Date(beforeMillis)))
    }
    return paged.limit(limit.toLong())
}

internal suspend fun CollectionReference.serverCount(): Int =
    count().get(AggregateSource.SERVER).await().count.toInt()

internal fun Any?.toTimestampMillisOrZero(): Long = when (this) {
    is Timestamp -> toDate().time
    is Number -> toLong()
    is Date -> time
    else -> 0L
}

internal fun DocumentSnapshot.toTimestampMillis(field: String): Long =
    try {
        get(field).toTimestampMillisOrZero()
    } catch (_: Exception) {
        0L
    }
