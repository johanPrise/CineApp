package fr.esgi.cineapp.model

/**
 * Référence légère vers un film TMDB utilisée pour les actions sociales (vu, note, avis).
 */
data class MovieRef(
    val movieId: Int,
    val title: String,
    val posterPath: String? = null
)
