package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val hasSession: Boolean
    val currentEmail: String?
    val currentUserId: String?
    val isSignedIn: Flow<Boolean>
    suspend fun login(email: String, password: String): Result<User>
    suspend fun register(username: String, email: String, password: String): Result<User>
    suspend fun profileExists(): Result<Boolean>
    suspend fun loadCurrentProfile(): Result<User?>
    suspend fun updateAvatarUrl(avatarUrl: String?): Result<Unit>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    fun logout()
}
