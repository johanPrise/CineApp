
package fr.esgi.cineapp.model

sealed class AppError : Exception() {
    // Erreurs d'Authentification & Firebase
     class InvalidEmailFormat : AppError()
     class InvalidCredentials : AppError()
     class UserCollision : AppError()
     class WeakPassword : AppError()
     class UsernameAlreadyTaken : AppError()
     class ProfileMissing : AppError()
     class NetworkError : AppError()
     class TooManyRequests : AppError()

    // Erreurs Social / Firestore
     class CannotFollowSelf : AppError()
     class InvalidReview : AppError()

    // Erreurs API TMDB Réseau
     class NoConnection : AppError()
     class Timeout : AppError()
     class RateLimited(val retryAfterSec: Long?) : AppError()
     class Unauthorized : AppError()
     class NotFound : AppError()
     class Server(val code: Int) : AppError()

     class Unknown(override val cause: Throwable? = null) : AppError()
}
