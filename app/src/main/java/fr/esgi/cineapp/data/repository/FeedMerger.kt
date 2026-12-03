package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.model.FeedItem

internal object FeedMerger {

    /** Limite maximale imposée par Firestore pour l'opérateur `whereIn`. */
    const val FIRESTORE_WHERE_IN_LIMIT = 30

    fun chunkUserIds(userIds: List<String>): List<List<String>> =
        userIds
            .asSequence()
            .filter { it.isNotBlank() }
            .distinct()
            .chunked(FIRESTORE_WHERE_IN_LIMIT)
            .toList()

    fun mergeAndSortFeedItems(lists: List<List<FeedItem>>, limit: Int): List<FeedItem> {
        if (limit <= 0) return emptyList()
        return lists
            .asSequence()
            .flatten()
            .distinctBy { "${it.author.id}_${it.watchedMovie.movieId}" }
            .sortedByDescending { it.watchedMovie.watchedAt }
            .take(limit)
            .toList()
    }
}
