package fr.esgi.cineapp.data.remote

import fr.esgi.cineapp.BuildConfig
import fr.esgi.cineapp.data.remote.interceptor.LanguageInterceptor
import fr.esgi.cineapp.data.remote.interceptor.TmdbAuthInterceptor
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TmdbNetworkClientTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun createOkHttpClient_configuresTimeoutsCacheAndInterceptors() {
        val client = TmdbNetworkClient.createOkHttpClient(
            cacheDir = temporaryFolder.newFolder(),
            token = "test-token"
        )

        assertEquals(15_000, client.connectTimeoutMillis)
        assertEquals(20_000, client.readTimeoutMillis)
        assertEquals(20_000, client.writeTimeoutMillis)
        assertEquals(30_000, client.callTimeoutMillis)
        assertNotNull(client.cache)
        assertTrue(client.interceptors.any { it is TmdbAuthInterceptor })
        assertTrue(client.interceptors.any { it is LanguageInterceptor })
        assertEquals(
            BuildConfig.DEBUG,
            client.interceptors.any { it is HttpLoggingInterceptor }
        )

        client.cache?.close()
    }
}
