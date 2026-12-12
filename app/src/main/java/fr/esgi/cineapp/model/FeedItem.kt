package fr.esgi.cineapp.model

/**
 * Élément du Feed d'activité social : associe un film vu par un ami suivi à son profil public.
 */
data class FeedItem(
    val watchedMovie: WatchedMovie,
    val author: User
)
