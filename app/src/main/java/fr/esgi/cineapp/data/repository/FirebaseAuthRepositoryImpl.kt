package fr.esgi.cineapp.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "FirebaseAuthRepository"
private const val MAX_USERNAME_ATTEMPTS = 5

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

    private val profileMutex = Mutex()

    private suspend fun tryReserveUsernameAndCreateProfile(uid: String, username: String): Boolean =
        firestore.runTransaction { tx ->
            val usernameRef = firestore.collection(FirestoreSchema.USERNAMES_COLLECTION).document(username)
            if (tx.get(usernameRef).exists()) return@runTransaction false
            tx.set(usernameRef, mapOf(FirestoreSchema.UID_FIELD to uid))
            tx.set(
                users.document(uid),
                mapOf(
                    FirestoreSchema.USERNAME_FIELD to username,
                    FirestoreSchema.USERNAME_LOWER_FIELD to username,
                    FirestoreSchema.AVATAR_URL_FIELD to null
                )
            )
            true
        }.await()


    private suspend fun rollback(user: FirebaseUser) {
        withContext(NonCancellable) {
            runCatching { user.delete().await() }
                .onFailure { e ->
                    Log.e(TAG, "Échec de la suppression du compte Auth orphelin", e)
                    auth.signOut()
                }
        }
    }


    override suspend fun login(email: String, password: String): Result<User> = profileMutex.withLock {
        suspendRunCatching {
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
            if (doc.exists()) {
                doc.toUser()
            } else {
                try {
                    autoCreateMissingProfile(fbUser)
                } catch (e: Exception) {
                    auth.signOut()
                    throw e
                }
            }
        }
    }

    private suspend fun autoCreateMissingProfile(fbUser: FirebaseUser): User {
        val rawName = fbUser.email
            ?.substringBefore("@")
            ?.lowercase()
            ?.replace("[^a-z0-9_.]".toRegex(), "")
            ?.trim('.')
            ?: ""
        val baseUsername = if (rawName.length >= 3) rawName.take(20) else "user_${fbUser.uid.take(6)}"

        for (attempt in 0 until MAX_USERNAME_ATTEMPTS) {
            val candidate = if (attempt == 0) baseUsername else "${baseUsername.take(14)}_${(100..999).random()}"
            val created = try {
                tryReserveUsernameAndCreateProfile(fbUser.uid, candidate)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Création auto du profil échouée (tentative ${attempt + 1})", e)
                throw mapCommonException(e)
            }
            if (created) return User(id = fbUser.uid, username = candidate, avatarUrl = null)
        }
        throw AppError.UsernameAlreadyTaken()
    }


    override suspend fun register(username: String, email: String, password: String): Result<User> = profileMutex.withLock {
        suspendRunCatching {
            val cleanUsername = username.normalizeUsername()
            val cleanEmail = email.normalizeEmail()

            val fbUser = try {
                createAuthUser(cleanEmail, password)
            } catch (e: AppError.UserCollision) {
                resumeOrphanAccount(cleanEmail, password) ?: throw e
            }
            try {
                fbUser.getIdToken(true).await()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Impossible de rafraîchir le jeton Auth avant la transaction Firestore", e)
            }
            reserveUsernameAndCreateProfile(fbUser, cleanUsername)

            User(id = fbUser.uid, username = cleanUsername)
        }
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

    private suspend fun resumeOrphanAccount(email: String, password: String): FirebaseUser? {
        val existing = try {
            auth.signInWithEmailAndPassword(email, password).await().user
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            null
        }
        if (existing == null) return null

        val hasProfile = try {
            users.document(existing.uid).get().await().exists()
        } catch (e: Exception) {
            auth.signOut()
            if (e is CancellationException) throw e
            throw mapCommonException(e)
        }
        if (hasProfile) {
            auth.signOut()
            return null
        }
        return existing
    }

    private suspend fun reserveUsernameAndCreateProfile(fbUser: FirebaseUser, cleanUsername: String) {
        val created = try {
            tryReserveUsernameAndCreateProfile(fbUser.uid, cleanUsername)
        } catch (e: Exception) {
            Log.e(TAG, "Transaction profil/pseudo échouée à l'inscription", e)
            rollback(fbUser)
            if (e is CancellationException) throw e
            throw mapCommonException(e)
        }

        if (!created) {
            rollback(fbUser)
            throw AppError.UsernameAlreadyTaken()
        }
    }


    override suspend fun profileExists(): Result<Boolean> = profileMutex.withLock {
        suspendRunCatching {
            val uid = auth.currentUser?.uid ?: return@suspendRunCatching false
            val doc = try { users.document(uid).get().await() }
            catch (e: Exception) {
                if (e is CancellationException) throw e
                throw mapCommonException(e)
            }
            doc.exists()
        }
    }

    override suspend fun loadCurrentProfile(): Result<User?> = profileMutex.withLock {
        suspendRunCatching {
            val uid = auth.currentUser?.uid ?: return@suspendRunCatching null
            val doc = try { users.document(uid).get().await() }
            catch (e: Exception) {
                if (e is CancellationException) throw e
                throw mapCommonException(e)
            }
            if (doc.exists()) doc.toUser() else null
        }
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