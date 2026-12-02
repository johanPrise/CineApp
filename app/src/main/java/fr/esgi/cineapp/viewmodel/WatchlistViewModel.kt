package fr.esgi.cineapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.data.database.MovieEntity
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WatchlistViewModel(
    private val repository: LocalMovieRepository
) : ViewModel() {

    val watchlist = repository.getWatchlist()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addToWatchlist(movie: MovieEntity) {
        viewModelScope.launch {
            repository.addMovie(movie.copy(isInWatchlist = true))
        }
    }

    fun removeFromWatchlist(movieId: Int) {
        viewModelScope.launch {
            repository.toggleWatchlist(movieId, false)
        }
    }
}
