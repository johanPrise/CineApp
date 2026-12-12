package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.model.FeedItem

internal object FeedMerger {

    const val MAX_FOLLOWING_FEED_LIMIT = 30
    const val PER_SOURCE_LIMIT = 10

    fun chunkUserIds(userIds: List<String>): List<List<String>> =
        userIds
            .asSequence()
            .filter { it.isNotBlank() }
            .distinct()
            .chunked(MAX_FOLLOWING_FEED_LIMIT)
            .toList()

    fun mergeAndSortFeedItems(lists: List<List<FeedItem>>, limit: Int): List<FeedItem> {
        if (limit <= 0) return emptyList()

        val allItems = lists.flatten()
            .distinctBy { "${it.author.id}_${it.watchedMovie.movieId}" }
            .sortedWith(
                compareByDescending<FeedItem> { it.watchedMovie.watchedAt }
                    .thenBy { it.author.id }
                    .thenBy { it.watchedMovie.movieId }
            )

        // Traitement des sources tronquées : si une liste d'ami a atteint la limite par source (PER_SOURCE_LIMIT)
        val truncatedSources = lists.filter { it.size >= PER_SOURCE_LIMIT }
        val cutoffTimestamp = truncatedSources
            .mapNotNull { it.lastOrNull()?.watchedMovie?.watchedAt }
            .minOrNull()

        val filteredItems = if (cutoffTimestamp != null) {
            allItems.filter { it.watchedMovie.watchedAt >= cutoffTimestamp }
        } else {
            allItems
        }

        return filteredItems.take(limit)
    }
}
