package fr.esgi.cineapp.data.remote.interceptor

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class TmdbInterceptorsTest {

    private lateinit var server: MockWebServer

    @Before
    fun startServer() {
        server = MockWebServer()
        server.start()
        server.enqueue(MockResponse())
    }

    @After
    fun stopServer() {
        server.close()
    }

    @Test
    fun languageInterceptorAddsDefaultLanguageWhenAbsent() {
        val client = OkHttpClient.Builder()
            .addInterceptor(LanguageInterceptor("fr-FR"))
            .build()

        client.newCall(Request.Builder().url(server.url("/movies")).build()).execute().use {}

        assertEquals("fr-FR", server.takeRequest().url.queryParameter("language"))
    }

    @Test
    fun languageInterceptorPreservesExplicitLanguage() {
        val client = OkHttpClient.Builder()
            .addInterceptor(LanguageInterceptor("fr-FR"))
            .build()

        client.newCall(Request.Builder().url(server.url("/movies?language=en-US")).build()).execute().use {}

        assertEquals("en-US", server.takeRequest().url.queryParameter("language"))
    }

    @Test
    fun authInterceptorReplacesAuthorizationAndAcceptHeaders() {
        val client = OkHttpClient.Builder()
            .addInterceptor(TmdbAuthInterceptor("test-token"))
            .build()
        val request = Request.Builder()
            .url(server.url("/movies"))
            .header("Authorization", "Basic old-token")
            .header("Accept", "text/plain")
            .build()

        client.newCall(request).execute().use {}

        val recordedRequest = server.takeRequest()
        assertEquals("Bearer test-token", recordedRequest.headers["Authorization"])
        assertEquals("application/json", recordedRequest.headers["Accept"])
    }
}
