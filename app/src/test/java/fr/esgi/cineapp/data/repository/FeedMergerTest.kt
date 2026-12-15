package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.model.FeedItem
import fr.esgi.cineapp.model.User
import fr.esgi.cineapp.model.WatchedMovie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedMergerTest {

    @Test
    fun chunkUserIds_filtersBlankAndDuplicatesAndRespectsWhereInLimit() {
        val totalUniqueIds = FeedMerger.MAX_FOLLOWING_FEED_LIMIT * 2 + 5
        val ids = (1..totalUniqueIds).map { "uid_$it" } + listOf("", "   ", "uid_1", "uid_2")

        val chunks = FeedMerger.chunkUserIds(ids)

        assertEquals(3, chunks.size)
        assertEquals(FeedMerger.MAX_FOLLOWING_FEED_LIMIT, chunks[0].size)
        assertEquals(FeedMerger.MAX_FOLLOWING_FEED_LIMIT, chunks[1].size)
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
    fun mergeAndSortFeedItems_sameWatchedAtAndSameMovieId_bothFriendsPreserved() {
        val alice = User(id = "alice", username = "alice")
        val bob = User(id = "bob", username = "bob")

        val aliceItem = FeedItem(WatchedMovie(id = "100", userId = "alice", movieId = 100, watchedAt = 500L), alice)
        val bobItem = FeedItem(WatchedMovie(id = "100", userId = "bob", movieId = 100, watchedAt = 500L), bob)

        val merged = FeedMerger.mergeAndSortFeedItems(listOf(listOf(aliceItem), listOf(bobItem)), limit = 10)

        assertEquals(2, merged.size)
        assertEquals(listOf("alice", "bob"), merged.map { it.author.id })
    }

    @Test
    fun mergeAndSortFeedItems_equalWatchedAt_sortedByUserIdAsc() {
        val alice = User(id = "alice", username = "alice")
        val bob = User(id = "bob", username = "bob")

        val aliceItems = listOf(
            FeedItem(WatchedMovie(id = "1", userId = "alice", movieId = 1, watchedAt = 100L), alice)
        )
        val bobItems = listOf(
            FeedItem(WatchedMovie(id = "2", userId = "bob", movieId = 2, watchedAt = 100L), bob)
        )

        val merged = FeedMerger.mergeAndSortFeedItems(listOf(bobItems, aliceItems), limit = 2)

        assertEquals(listOf("alice", "bob"), merged.map { it.author.id })
    }

    @Test
    fun mergeAndSortFeedItems_truncatedSourceCutoff_preventsSkippingMovies() {
        val alice = User(id = "alice", username = "alice")
        val bob = User(id = "bob", username = "bob")

        // Alice a une source tronquée (10 items), avec le plus ancien à watchedAt = 100L
        val aliceItems = (1..10).map { i ->
            FeedItem(WatchedMovie(id = "$i", userId = "alice", movieId = i, watchedAt = 200L - i * 10L), alice)
        }
        // Bob a 1 film ancien à watchedAt = 50L (en dessous du cutoff à 100L)
        val bobItems = listOf(
            FeedItem(WatchedMovie(id = "99", userId = "bob", movieId = 99, watchedAt = 50L), bob)
        )

        val merged = FeedMerger.mergeAndSortFeedItems(listOf(aliceItems, bobItems), limit = 20)

        // L'item de Bob à 50L est coupé car il est plus ancien que le cutoff de la source tronquée d'Alice (100L)
        assertTrue(merged.none { it.author.id == "bob" })
    }

    @Test
    fun mergeAndSortFeedItems_multipleTruncatedSources_usesOldestCutoff() {
        val alice = User(id = "alice", username = "alice")
        val bob = User(id = "bob", username = "bob")
        val carol = User(id = "carol", username = "carol")
        val dave = User(id = "dave", username = "dave")
        val aliceItems = (1..10).map { i ->
            FeedItem(
                WatchedMovie(id = "$i", userId = "alice", movieId = i, watchedAt = 210L - i * 10L),
                alice
            )
        }
        val bobItems = (11..20).map { i ->
            FeedItem(
                WatchedMovie(id = "$i", userId = "bob", movieId = i, watchedAt = 360L - i * 10L),
                bob
            )
        }
        val carolItem = FeedItem(
            WatchedMovie(id = "21", userId = "carol", movieId = 21, watchedAt = 120L),
            carol
        )
        val daveItem = FeedItem(
            WatchedMovie(id = "22", userId = "dave", movieId = 22, watchedAt = 100L),
            dave
        )

        val merged = FeedMerger.mergeAndSortFeedItems(
            listOf(aliceItems, bobItems, listOf(carolItem), listOf(daveItem)),
            limit = 30
        )

        assertTrue(merged.contains(carolItem))
        assertFalse(merged.contains(daveItem))
    }

    @Test
    fun mergeAndSortFeedItems_nonPositiveLimit_returnsEmpty() {
        val alice = User(id = "alice", username = "alice")
        val items = listOf(FeedItem(WatchedMovie(id = "1", userId = "alice", movieId = 1, watchedAt = 100L), alice))

        assertTrue(FeedMerger.mergeAndSortFeedItems(listOf(items), limit = 0).isEmpty())
        assertTrue(FeedMerger.mergeAndSortFeedItems(listOf(items), limit = -1).isEmpty())
    }
}
