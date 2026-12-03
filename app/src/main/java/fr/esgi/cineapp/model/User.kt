package fr.esgi.cineapp.model

/**
 * Modèle représentant le profil public d'un utilisateur de CinéApp dans Firestore (users/{uid})
 */
data class User(
    val id: String = "",
    val username: String = "",
    val avatarUrl: String? = null
)
