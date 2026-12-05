package fr.esgi.cineapp.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import fr.esgi.cineapp.data.database.DatabaseProvider
import fr.esgi.cineapp.data.remote.TmdbNetworkClient
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FeedRepository
import fr.esgi.cineapp.data.repository.FirebaseAuthRepositoryImpl
import fr.esgi.cineapp.data.repository.FirestoreSocialRepositoryImpl
import fr.esgi.cineapp.data.repository.FollowRepository
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.repository.MovieRepository
import fr.esgi.cineapp.data.repository.MovieRepositoryImpl
import fr.esgi.cineapp.data.repository.ReviewRepository
import fr.esgi.cineapp.data.repository.SocialRepository
import fr.esgi.cineapp.data.repository.WatchedMovieRepository
import java.io.File

/**
 * Conteneur d'injection de dépendances applicatif.
 * Fournit les repositories Auth, Social (avec interfaces ISP), TMDB/Films et Local/Room ainsi que la ViewModelFactory.
 */
class AppContainer(context: Context) {

    private val cacheDir: File = File(context.cacheDir, "tmdb_http_cache")

    private val okHttpClient = TmdbNetworkClient.createOkHttpClient(cacheDir)

    private val apiService = TmdbNetworkClient.createApiService(okHttpClient)

    private val authRepository: AuthRepository = FirebaseAuthRepositoryImpl()

    val socialRepository: SocialRepository = FirestoreSocialRepositoryImpl()

    val followRepository: FollowRepository = socialRepository
    val feedRepository: FeedRepository = socialRepository
    val watchedMovieRepository: WatchedMovieRepository = socialRepository
    val reviewRepository: ReviewRepository = socialRepository

    val movieRepository: MovieRepository = MovieRepositoryImpl(apiService)

    val localMovieRepository: LocalMovieRepository = LocalMovieRepository(DatabaseProvider.getDatabase(context).movieDao())

    val viewModelFactory: ViewModelProvider.Factory = AppViewModelFactory(
        authRepository = authRepository,
        followRepository = followRepository,
        feedRepository = feedRepository,
        watchedMovieRepository = watchedMovieRepository,
        reviewRepository = reviewRepository,
        movieRepository = movieRepository,
        localMovieRepository = localMovieRepository
    )
}
