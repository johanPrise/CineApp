package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.model.FeedItem
import fr.esgi.cineapp.model.User
import fr.esgi.cineapp.model.WatchedMovie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedMergerTest {

    @Test
    fun chunkUserIds_filtersBlankAndDuplicatesAndRespectsWhereInLimit() {
        val totalUniqueIds = FeedMerger.FIRESTORE_WHERE_IN_LIMIT * 2 + 5
        val ids = (1..totalUniqueIds).map { "uid_$it" } + listOf("", "   ", "uid_1", "uid_2")

        val chunks = FeedMerger.chunkUserIds(ids)

        assertEquals(3, chunks.size)
        assertEquals(FeedMerger.FIRESTORE_WHERE_IN_LIMIT, chunks[0].size)
        assertEquals(FeedMerger.FIRESTORE_WHERE_IN_LIMIT, chunks[1].size)
        assertEquals(5, chunks[2].size)
        assertTrue(chunks.asSequence().flatten().none { it.isBlank() })
        assertEquals(totalUniqueIds, chunks.asSequence().flatten().distinct().count())
    }

    @Test
    fun chunkUserIds_emptyOrBlankInput_returnsEmptyList() {
        assertTrue(FeedMerger.chunkUserIds(emptyList()).isEmpty())
        assertTrue(FeedMerger.chunkUserIds(listOf("", "   ")).isEmpty())
    }

    @Test
    fun mergeAndSortFeedItems_mergesFriendsDeduplicatesSortsDescendingAndLimits() {
        val alice = User(id = "alice", username = "alice")
        val bob = User(id = "bob", username = "bob")

        val aliceItems = listOf(
            FeedItem(WatchedMovie(id = "1", userId = "alice", movieId = 1, watchedAt = 100L), alice),
            FeedItem(WatchedMovie(id = "3", userId = "alice", movieId = 3, watchedAt = 300L), alice)
        )
        val bobItems = listOf(
            FeedItem(WatchedMovie(id = "4", userId = "bob", movieId = 4, watchedAt = 400L), bob),
            FeedItem(WatchedMovie(id = "3", userId = "alice", movieId = 3, watchedAt = 300L), alice),
            FeedItem(WatchedMovie(id = "5", userId = "bob", movieId = 5, watchedAt = 250L), bob)
        )

        val merged = FeedMerger.mergeAndSortFeedItems(listOf(aliceItems, bobItems), limit = 3)

        assertEquals(listOf(4, 3, 5), merged.map { it.watchedMovie.movieId })
    }

    @Test
    fun mergeAndSortFeedItems_nonPositiveLimit_returnsEmpty() {
        val alice = User(id = "alice", username = "alice")
        val items = listOf(FeedItem(WatchedMovie(id = "1", userId = "alice", movieId = 1, watchedAt = 100L), alice))

        assertTrue(FeedMerger.mergeAndSortFeedItems(listOf(items), limit = 0).isEmpty())
        assertTrue(FeedMerger.mergeAndSortFeedItems(listOf(items), limit = -1).isEmpty())
    }
}
