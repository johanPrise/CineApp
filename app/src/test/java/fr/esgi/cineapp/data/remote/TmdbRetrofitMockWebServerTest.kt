package fr.esgi.cineapp.data.remote

import androidx.paging.testing.asSnapshot
import fr.esgi.cineapp.data.repository.MovieRepositoryImpl
import fr.esgi.cineapp.model.AppError
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.HttpUrl
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

class TmdbRetrofitMockWebServerTest {

    private lateinit var server: MockWebServer
    private lateinit var api: TmdbApiService

    @Before
    fun startServer() {
        server = MockWebServer()
        server.start()
        api = TmdbNetworkClient.createApiService(
            OkHttpClient.Builder().build(),
            server.url("/3/").toString()
        )
    }

    @After
    fun stopServer() {
        server.close()
    }

    @Test
    fun repositoryPagedFlowsCallExpectedEndpointsAndDecodeJson() = runTest {
        val firstPageMovies = (1..20).joinToString(",") { id ->
            """{"id":$id,"title":"Movie $id","poster_path":"/movie-$id.jpg","vote_average":7.5}"""
        }
        server.enqueue(jsonResponse("""{"page":1,"results":[$firstPageMovies],"total_pages":2,"total_results":21}"""))
        server.enqueue(jsonResponse("""{"page":2,"results":[{"id":21,"title":"Movie 21"}],"total_pages":2,"total_results":21}"""))
        repeat(4) { server.enqueue(jsonResponse("""{"page":1,"results":[],"total_pages":1,"total_results":0}""")) }

        val repository = MovieRepositoryImpl(api)
        val trending = repository.getTrendingMovies().asSnapshot {
            scrollTo(index = 20)
        }
        assertEquals(21, trending.size)
        assertEquals(1, trending.first().id)
        assertEquals("Movie 1", trending.first().title)
        assertEquals("/movie-1.jpg", trending.first().posterPath)
        assertEquals(7.5, trending.first().voteAverage, 0.0)

        val trendingPageOne = server.takeRequest().url
        assertEquals("/3/trending/movie/week", trendingPageOne.encodedPath)
        assertEquals("1", trendingPageOne.queryParameter("page"))
        val trendingPageTwo = server.takeRequest().url
        assertEquals("/3/trending/movie/week", trendingPageTwo.encodedPath)
        assertEquals("2", trendingPageTwo.queryParameter("page"))

        repository.getPopularMovies().asSnapshot()
        assertRequest(server.takeRequest().url, "/3/movie/popular", "page" to "1", "region" to "FR")

        repository.getNowPlayingMovies().asSnapshot()
        assertRequest(server.takeRequest().url, "/3/movie/now_playing", "page" to "1", "region" to "FR")

        repository.searchMovies("Dune Part Two").asSnapshot()
        assertRequest(
            server.takeRequest().url,
            "/3/search/movie",
            "query" to "Dune Part Two",
            "page" to "1",
            "include_adult" to "false"
        )

        repository.getMoviesByGenre(28).asSnapshot()
        assertRequest(
            server.takeRequest().url,
            "/3/discover/movie",
            "with_genres" to "28",
            "page" to "1",
            "region" to "FR"
        )
    }

    @Test
    fun apiMethodsWithoutArgumentsUseDocumentedDefaultsAndDecodeDtoDefaults() = runTest {
        repeat(4) {
            server.enqueue(jsonResponse("""{"results":[],"total_pages":1,"total_results":0}"""))
        }
        server.enqueue(jsonResponse("""{"genres":[{"id":28}]}"""))
        server.enqueue(jsonResponse("""{"id":42,"videos":{}}"""))

        api.getPopularMovies()
        assertRequest(server.takeRequest().url, "/3/movie/popular", "page" to "1", "region" to "FR")

        api.getNowPlayingMovies()
        assertRequest(server.takeRequest().url, "/3/movie/now_playing", "page" to "1", "region" to "FR")

        api.searchMovies("Dune")
        assertRequest(
            server.takeRequest().url,
            "/3/search/movie",
            "query" to "Dune",
            "page" to "1",
            "include_adult" to "false"
        )

        api.discoverMovies(28)
        assertRequest(
            server.takeRequest().url,
            "/3/discover/movie",
            "with_genres" to "28",
            "page" to "1",
            "region" to "FR"
        )

        val genres = api.getMovieGenres()
        assertEquals("", genres.genres.single().name)
        assertRequest(server.takeRequest().url, "/3/genre/movie/list")

        val details = api.getMovieDetails(42)
        assertEquals(emptyList<fr.esgi.cineapp.data.remote.dto.VideoDto>(), details.videos?.results)
        assertRequest(
            server.takeRequest().url,
            "/3/movie/42",
            "append_to_response" to "videos",
            "include_video_language" to "fr,en"
        )
    }

    @Test
    fun retrofitHttpFailuresMapToAppErrors() = runTest {
        val unauthorized = requestError(MockResponse.Builder().code(401).build())
        assertTrue(unauthorized is AppError.Unauthorized)

        val notFound = requestError(MockResponse.Builder().code(404).build())
        assertTrue(notFound is AppError.NotFound)

        val rateLimited = requestError(
            MockResponse.Builder()
                .code(429)
                .addHeader("Retry-After", "37")
                .build()
        )
        assertTrue(rateLimited is AppError.RateLimited)
        assertEquals(37L, (rateLimited as AppError.RateLimited).retryAfterSec)

        val serverError = requestError(MockResponse.Builder().code(503).build())
        assertTrue(serverError is AppError.Server)
        assertEquals(503, (serverError as AppError.Server).code)

        val unexpected = requestError(MockResponse.Builder().code(400).build())
        assertTrue(unexpected is AppError.Unknown)
        assertTrue((unexpected as AppError.Unknown).cause is HttpException)
    }

    @Test
    fun rateLimitWithoutValidRetryAfterMapsToNullRetryTime() = runTest {
        val missingHeader = requestError(MockResponse.Builder().code(429).build())
        val invalidHeader = requestError(
            MockResponse.Builder()
                .code(429)
                .addHeader("Retry-After", "later")
                .build()
        )

        assertEquals(null, (missingHeader as AppError.RateLimited).retryAfterSec)
        assertEquals(null, (invalidHeader as AppError.RateLimited).retryAfterSec)
    }

    @Test
    fun serverStatusAbove5xxRangeMapsToUnknown() = runTest {
        val error = requestError(MockResponse.Builder().code(600).build())

        assertTrue(error is AppError.Unknown)
    }

    private suspend fun requestError(response: MockResponse): AppError {
        server.enqueue(response)
        val failure = runCatching { api.getTrendingMovies() }.exceptionOrNull()
        assertTrue("Expected Retrofit to throw HttpException", failure is HttpException)
        return requireNotNull(failure).toAppError()
    }

    private fun jsonResponse(body: String) =
        MockResponse.Builder()
            .addHeader("Content-Type", "application/json; charset=utf-8")
            .body(body)
            .build()

    private fun assertRequest(
        url: HttpUrl,
        expectedPath: String,
        vararg expectedParameters: Pair<String, String>
    ) {
        assertEquals(expectedPath, url.encodedPath)
        expectedParameters.forEach { (name, value) ->
            assertEquals(value, url.queryParameter(name))
        }
    }
}
