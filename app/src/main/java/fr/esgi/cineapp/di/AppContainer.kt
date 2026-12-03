package fr.esgi.cineapp.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import fr.esgi.cineapp.data.remote.TmdbNetworkClient
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FirebaseAuthRepositoryImpl
import fr.esgi.cineapp.data.repository.MovieRepository
import fr.esgi.cineapp.data.repository.MovieRepositoryImpl
import java.io.File

/**
 * Conteneur d'injection de dépendances applicatif.
 * Fournit les repositories Auth et TMDB/Films ainsi que la ViewModelFactory.
 */
class AppContainer(context: Context) {

    private val cacheDir: File = File(context.cacheDir, "tmdb_http_cache")

    private val okHttpClient = TmdbNetworkClient.createOkHttpClient(cacheDir)

    private val apiService = TmdbNetworkClient.createApiService(okHttpClient)

    val movieRepository: MovieRepository = MovieRepositoryImpl(apiService)

    val authRepository: AuthRepository = FirebaseAuthRepositoryImpl()

    val viewModelFactory: ViewModelProvider.Factory = AppViewModelFactory(authRepository)
}
