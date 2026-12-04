package fr.esgi.cineapp.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.repository.MovieRepository
import fr.esgi.cineapp.ui.auth.AuthViewModel
import fr.esgi.cineapp.ui.navigation.SessionViewModel
import fr.esgi.cineapp.ui.profile.ProfileViewModel
import fr.esgi.cineapp.viewmodel.CategoriesViewModel
import fr.esgi.cineapp.viewmodel.DetailsViewModel
import fr.esgi.cineapp.viewmodel.FavoritesViewModel
import fr.esgi.cineapp.viewmodel.HomeViewModel
import fr.esgi.cineapp.viewmodel.SearchViewModel
import fr.esgi.cineapp.viewmodel.WatchedViewModel
import fr.esgi.cineapp.viewmodel.WatchlistViewModel

/** Fournit les ViewModels en injectant [AuthRepository], [MovieRepository] et [LocalMovieRepository] (Dependency Inversion). */
class AppViewModelFactory(
    private val authRepository: AuthRepository,
    private val movieRepository: MovieRepository,
    private val localMovieRepository: LocalMovieRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(AuthViewModel::class.java) -> AuthViewModel(authRepository)
        modelClass.isAssignableFrom(SessionViewModel::class.java) -> SessionViewModel(authRepository)
        modelClass.isAssignableFrom(ProfileViewModel::class.java) -> ProfileViewModel(authRepository)
        modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(movieRepository)
        modelClass.isAssignableFrom(SearchViewModel::class.java) -> SearchViewModel(movieRepository)
        modelClass.isAssignableFrom(CategoriesViewModel::class.java) -> CategoriesViewModel(movieRepository)
        modelClass.isAssignableFrom(DetailsViewModel::class.java) -> DetailsViewModel(movieRepository, localMovieRepository)
        modelClass.isAssignableFrom(FavoritesViewModel::class.java) -> FavoritesViewModel(localMovieRepository)
        modelClass.isAssignableFrom(WatchlistViewModel::class.java) -> WatchlistViewModel(localMovieRepository)
        modelClass.isAssignableFrom(WatchedViewModel::class.java) -> WatchedViewModel(localMovieRepository)
        else -> throw IllegalArgumentException("ViewModel inconnu : ${modelClass.name}")
    } as T
}
