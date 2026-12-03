
package fr.esgi.cineapp.model

sealed class AppError : Exception() {
    // Erreurs d'Authentification & Firebase
    object InvalidEmailFormat : AppError()
    object InvalidCredentials : AppError()
    object UserCollision : AppError()
    object WeakPassword : AppError()
    object UsernameAlreadyTaken : AppError()
    object ProfileMissing : AppError()
    object NetworkError : AppError()
    object TooManyRequests : AppError()

    // Erreurs API TMDB Réseau
    object NoConnection : AppError()
    object Timeout : AppError()
    data class RateLimited(val retryAfterSec: Long?) : AppError()
    object Unauthorized : AppError()
    object NotFound : AppError()
    data class Server(val code: Int) : AppError()

    data class Unknown(override val cause: Throwable? = null) : AppError()
}
