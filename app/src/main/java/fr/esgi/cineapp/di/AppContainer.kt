
package fr.esgi.cineapp.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import fr.esgi.cineapp.data.database.DatabaseProvider
import fr.esgi.cineapp.data.remote.TmdbNetworkClient
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FirebaseAuthRepositoryImpl
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.repository.MovieRepository
import fr.esgi.cineapp.data.repository.MovieRepositoryImpl
import java.io.File

/**
 * Conteneur applicatif.
 * Centralise les dépendances Firebase, TMDB et Room.
 */
class AppContainer(context: Context) {

    // Firebase
    private val authRepository: AuthRepository =
        FirebaseAuthRepositoryImpl()

    val viewModelFactory: ViewModelProvider.Factory =
        AppViewModelFactory(authRepository)

    // TMDB
    private val cacheDir: File =
        File(context.cacheDir, "tmdb_http_cache")

    private val okHttpClient =
        TmdbNetworkClient.createOkHttpClient(cacheDir)

    private val apiService =
        TmdbNetworkClient.createApiService(okHttpClient)

    val movieRepository: MovieRepository =
        MovieRepositoryImpl(apiService)

    // Room
    private val database =
        DatabaseProvider.getDatabase(context)

    val localMovieRepository: LocalMovieRepository =
        LocalMovieRepository(database.movieDao())
}
