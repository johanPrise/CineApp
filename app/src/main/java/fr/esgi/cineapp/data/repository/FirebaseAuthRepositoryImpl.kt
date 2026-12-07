package fr.esgi.cineapp.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.User
import fr.esgi.cineapp.model.normalizeEmail
import fr.esgi.cineapp.model.normalizeUsername
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "FirebaseAuthRepository"

class FirebaseAuthRepositoryImpl(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : AuthRepository {

    override val hasSession: Boolean
        get() = auth.currentUser != null

    override val currentEmail: String?
        get() = auth.currentUser?.email

    override val currentUserId: String?
        get() = auth.currentUser?.uid

    override val isSignedIn: Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser != null) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    private val users get() = firestore.collection(FirestoreSchema.USERS_COLLECTION)

    /**
     * Rollback : Compte Auth créé mais écriture du profil Firestore échouée ou annulée.
     * Supprime le compte Auth orphelin pour éviter qu'un utilisateur ne se retrouve connecté sans profil.
     */
    private suspend fun rollback(user: FirebaseUser) {
        withContext(NonCancellable) {
            runCatching { user.delete().await() }
                .onFailure { e -> Log.e(TAG, "Échec de la suppression du compte Auth orphelin", e) }
        }
    }

    override suspend fun login(email: String, password: String): Result<User> = suspendRunCatching {
        val cleanEmail = email.normalizeEmail()
        val fbUser = try {
            auth.signInWithEmailAndPassword(cleanEmail, password).await().user
                ?: throw AppError.InvalidCredentials()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            throw mapLoginException(e)
        }
        val doc = try { users.document(fbUser.uid).get().await() }
        catch (e: Exception) {
            auth.signOut()
            if (e is CancellationException) throw e
            throw mapCommonException(e)
        }
        if (!doc.exists()) {
            autoCreateMissingProfile(fbUser)
        } else {
            doc.toUser()
        }
    }

    private suspend fun autoCreateMissingProfile(fbUser: FirebaseUser): User {
        val rawName = fbUser.email?.substringBefore("@")?.lowercase()?.replace("[^a-z0-9_.]".toRegex(), "")?.trim('.') ?: ""
        val baseUsername = if (rawName.length >= 3) rawName.take(20) else "user_${fbUser.uid.take(6)}"

        var chosenUsername = baseUsername
        var attempts = 0
        var created = false

        while (!created && attempts < 5) {
            val candidate = if (attempts == 0) chosenUsername else "${chosenUsername.take(14)}_${(100..999).random()}"
            created = try {
                firestore.runTransaction { tx ->
                    val usernameRef = firestore.collection(FirestoreSchema.USERNAMES_COLLECTION).document(candidate)
                    if (tx.get(usernameRef).exists()) return@runTransaction false
                    tx.set(usernameRef, mapOf(FirestoreSchema.UID_FIELD to fbUser.uid))
                    tx.set(
                        users.document(fbUser.uid),
                        mapOf(
                            FirestoreSchema.USERNAME_FIELD to candidate,
                            FirestoreSchema.USERNAME_LOWER_FIELD to candidate,
                            FirestoreSchema.AVATAR_URL_FIELD to null
                        )
                    )
                    true
                }.await()
            } catch (_: Exception) {
                false
            }
            if (created) chosenUsername = candidate
            attempts++
        }

        return User(id = fbUser.uid, username = chosenUsername, avatarUrl = null)
    }

    override suspend fun register(username: String, email: String, password: String): Result<User> = suspendRunCatching {
        val cleanUsername = username.normalizeUsername()
        val cleanEmail = email.normalizeEmail()

        val fbUser = createAuthUser(cleanEmail, password)
        reserveUsernameAndCreateProfile(fbUser, cleanUsername)

        User(id = fbUser.uid, username = cleanUsername)
    }

    private suspend fun createAuthUser(email: String, password: String): FirebaseUser {
        return try {
            auth.createUserWithEmailAndPassword(email, password).await().user
                ?: throw AppError.Unknown()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            throw mapRegisterException(e)
        }
    }

    private suspend fun reserveUsernameAndCreateProfile(fbUser: FirebaseUser, cleanUsername: String) {
        val created = try {
            firestore.runTransaction { tx ->
                val usernameRef = firestore.collection(FirestoreSchema.USERNAMES_COLLECTION).document(cleanUsername)
                if (tx.get(usernameRef).exists()) return@runTransaction false
                tx.set(usernameRef, mapOf(FirestoreSchema.UID_FIELD to fbUser.uid))
                tx.set(
                    users.document(fbUser.uid),
                    mapOf(
                        FirestoreSchema.USERNAME_FIELD to cleanUsername,
                        FirestoreSchema.USERNAME_LOWER_FIELD to cleanUsername,
                        FirestoreSchema.AVATAR_URL_FIELD to null
                    )
                )
                true
            }.await()
        } catch (e: Exception) {
            rollback(fbUser)
            if (e is CancellationException) throw e
            throw mapCommonException(e)
        }

        if (!created) {
            rollback(fbUser)
            throw AppError.UsernameAlreadyTaken()
        }
    }

    override suspend fun profileExists(): Result<Boolean> = suspendRunCatching {
        val uid = auth.currentUser?.uid ?: return@suspendRunCatching false
        val doc = try { users.document(uid).get().await() }
        catch (e: Exception) {
            if (e is CancellationException) throw e
            throw mapCommonException(e)
        }
        doc.exists()
    }

    override suspend fun loadCurrentProfile(): Result<User?> = suspendRunCatching {
        val uid = auth.currentUser?.uid ?: return@suspendRunCatching null
        val doc = try { users.document(uid).get().await() }
        catch (e: Exception) {
            if (e is CancellationException) throw e
            throw mapCommonException(e)
        }
        if (doc.exists()) doc.toUser() else null
    }

    override suspend fun updateAvatarUrl(avatarUrl: String?): Result<Unit> = suspendRunCatching {
        val uid = auth.currentUser?.uid ?: throw AppError.ProfileMissing()
        val cleanUrl = avatarUrl?.trim()?.ifBlank { null }
        if (cleanUrl != null) {
            if (cleanUrl.length > 500 || (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://"))) {
                throw AppError.InvalidCredentials()
            }
        }
        users.document(uid).update(FirestoreSchema.AVATAR_URL_FIELD, cleanUrl).await()
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = suspendRunCatching {
        val cleanEmail = email.normalizeEmail()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            throw AppError.InvalidCredentials()
        }
        auth.sendPasswordResetEmail(cleanEmail).await()
    }

    override fun logout() {
        auth.signOut()
    }

    private fun mapCommonException(e: Exception): AppError = mapFirestoreException(e)

    private fun mapLoginException(e: Exception): AppError = when (e) {
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> AppError.InvalidCredentials()
        else -> mapCommonException(e)
    }

    private fun mapRegisterException(e: Exception): AppError = when (e) {
        is FirebaseAuthUserCollisionException -> AppError.UserCollision()
        is FirebaseAuthWeakPasswordException -> AppError.WeakPassword()
        is FirebaseAuthInvalidCredentialsException -> AppError.InvalidEmailFormat()
        else -> mapCommonException(e)
    }
}

private inline fun <T> suspendRunCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
