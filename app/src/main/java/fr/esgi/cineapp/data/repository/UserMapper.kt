package fr.esgi.cineapp.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import fr.esgi.cineapp.model.User

/** Mappe un document Firestore `users/{uid}` vers [User]. Hors de `model`. */
internal fun DocumentSnapshot.toUser() = User(
    id = id,
    username = getString(FirestoreSchema.USERNAME_FIELD).orEmpty(),
    avatarUrl = getString(FirestoreSchema.AVATAR_URL_FIELD)
)
