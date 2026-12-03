package fr.esgi.cineapp.data.repository

/**
 * Schéma Firestore (noms de collections et de champs), centralisé hors de `model`.
 * `model` reste pur : aucune connaissance de Firestore.
 */
internal object FirestoreSchema {
    const val USERS_COLLECTION = "users"
    const val USERNAMES_COLLECTION = "usernames"

    const val USERNAME_FIELD = "username"
    const val AVATAR_URL_FIELD = "avatarUrl"
    const val UID_FIELD = "uid"
}
