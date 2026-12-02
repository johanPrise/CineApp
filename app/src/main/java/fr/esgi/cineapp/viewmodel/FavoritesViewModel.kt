package fr.esgi.cineapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.database.MovieEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoritesViewModel(
    private val repository: LocalMovieRepository
) : ViewModel() {

    val favorites = repository.getFavorites()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addFavorite(movie: MovieEntity) {
        viewModelScope.launch {
            repository.addMovie(movie.copy(isFavorite = true))
        }
    }

    fun removeFavorite(movieId: Int) {
        viewModelScope.launch {
            repository.toggleFavorite(movieId, false)
        }
    }
}
