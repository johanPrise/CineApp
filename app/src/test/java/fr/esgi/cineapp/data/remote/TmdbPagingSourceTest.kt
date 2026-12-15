package fr.esgi.cineapp.data.remote

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import fr.esgi.cineapp.data.remote.dto.PagedResponseDto
import fr.esgi.cineapp.model.AppError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class TmdbPagingSourceTest {

    @Test
    fun load_firstPageUsesPageOneAndHasNoPreviousKey() = runTest {
        var requestedPage: Int? = null
        val source = TmdbPagingSource { page ->
            requestedPage = page
            PagedResponseDto(results = listOf("movie-1"), totalPages = 2)
        }

        val result = source.load(params(key = null)) as PagingSource.LoadResult.Page

        assertEquals(1, requestedPage)
        assertEquals(listOf("movie-1"), result.data)
        assertEquals(null, result.prevKey)
        assertEquals(2, result.nextKey)
    }

    @Test
    fun load_lastPageHasNoNextKey() = runTest {
        val source = TmdbPagingSource {
            PagedResponseDto(results = listOf("movie-2"), totalPages = 2)
        }

        val result = source.load(params(key = 2)) as PagingSource.LoadResult.Page

        assertEquals(1, result.prevKey)
        assertEquals(null, result.nextKey)
    }

    @Test
    fun load_doesNotRequestPagesAboveTmdbLimit() = runTest {
        val source = TmdbPagingSource<String> {
            PagedResponseDto(results = emptyList(), totalPages = 800)
        }

        val result = source.load(params(key = 500)) as PagingSource.LoadResult.Page

        assertEquals(499, result.prevKey)
        assertEquals(null, result.nextKey)
    }

    @Test
    fun load_failureReturnsMappedPagingError() = runTest {
        val failure = IOException("offline")
        val source = TmdbPagingSource<String> { throw failure }

        val result = source.load(params(key = 1)) as PagingSource.LoadResult.Error
        val appException = result.throwable as AppException

        assertTrue(appException.error is AppError.NoConnection)
        assertSame(failure, appException.cause)
    }

    @Test
    fun load_cancellationIsRethrown() = runTest {
        val cancellation = CancellationException("cancelled")
        val source = TmdbPagingSource<String> { throw cancellation }

        val thrown = try {
            source.load(params(key = 1))
            throw AssertionError("Expected cancellation to be rethrown")
        } catch (error: CancellationException) {
            error
        }

        assertSame(cancellation, thrown)
    }

    @Test
    fun getRefreshKey_usesKeysAroundAnchorPage() {
        val source = TmdbPagingSource<String> { PagedResponseDto() }
        val page = PagingSource.LoadResult.Page(
            data = listOf("movie"),
            prevKey = 1,
            nextKey = 3
        )
        val state = PagingState(
            pages = listOf(page),
            anchorPosition = 0,
            config = PagingConfig(pageSize = 10),
            leadingPlaceholderCount = 0
        )

        assertEquals(2, source.getRefreshKey(state))
    }

    @Test
    fun getRefreshKey_usesNextKeyWhenPreviousKeyIsMissing() {
        val source = TmdbPagingSource<String> { PagedResponseDto() }
        val page = PagingSource.LoadResult.Page(
            data = listOf("movie"),
            prevKey = null,
            nextKey = 3
        )
        val state = PagingState(
            pages = listOf(page),
            anchorPosition = 0,
            config = PagingConfig(pageSize = 10),
            leadingPlaceholderCount = 0
        )

        assertEquals(2, source.getRefreshKey(state))
    }

    @Test
    fun getRefreshKey_returnsNullWhenThereIsNoAnchor() {
        val source = TmdbPagingSource<String> { PagedResponseDto() }
        val state = PagingState<Int, String>(
            pages = emptyList(),
            anchorPosition = null,
            config = PagingConfig(pageSize = 10),
            leadingPlaceholderCount = 0
        )

        assertEquals(null, source.getRefreshKey(state))
    }

    @Test
    fun getRefreshKey_returnsNullWhenAnchorHasNoPage() {
        val source = TmdbPagingSource<String> { PagedResponseDto() }
        val state = PagingState<Int, String>(
            pages = emptyList(),
            anchorPosition = 0,
            config = PagingConfig(pageSize = 10),
            leadingPlaceholderCount = 0
        )

        assertEquals(null, source.getRefreshKey(state))
    }

    @Test
    fun getRefreshKey_returnsNullWhenAnchorPageHasNoAdjacentKeys() {
        val source = TmdbPagingSource<String> { PagedResponseDto() }
        val page = PagingSource.LoadResult.Page<Int, String>(
            data = listOf("movie"),
            prevKey = null,
            nextKey = null
        )
        val state = PagingState(
            pages = listOf(page),
            anchorPosition = 0,
            config = PagingConfig(pageSize = 10),
            leadingPlaceholderCount = 0
        )

        assertEquals(null, source.getRefreshKey(state))
    }

    private fun params(key: Int?) =
        PagingSource.LoadParams.Refresh(key, loadSize = 10, placeholdersEnabled = false)
}
