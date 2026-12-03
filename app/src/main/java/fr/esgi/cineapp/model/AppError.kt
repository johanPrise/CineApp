package fr.esgi.cineapp.model

sealed class AppError : Exception() {
    object InvalidEmailFormat : AppError()
    object InvalidCredentials : AppError()
    object UserCollision : AppError()
    object WeakPassword : AppError()
    object UsernameAlreadyTaken : AppError()
    object ProfileMissing : AppError()
    object NetworkError : AppError()
    object TooManyRequests : AppError()
    data class Unknown(override val cause: Throwable? = null) : AppError()
}
