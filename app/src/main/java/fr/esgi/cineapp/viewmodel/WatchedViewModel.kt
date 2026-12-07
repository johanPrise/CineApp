package fr.esgi.cineapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.data.database.MovieEntity
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.repository.WatchedMovieRepository
import fr.esgi.cineapp.model.MovieRef
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WatchedViewModel(
    private val repository: LocalMovieRepository,
    private val watchedMovieRepository: WatchedMovieRepository? = null
) : ViewModel() {

    val watchedMovies = repository.getWatchedMovies()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun markAsWatched(movie: MovieEntity) {
        viewModelScope.launch {
            repository.addMovie(movie.copy(isWatched = true))
            watchedMovieRepository?.markMovieAsWatched(
                MovieRef(
                    movieId = movie.movieId,
                    title = movie.title,
                    posterPath = movie.posterPath
                )
            )
        }
    }

    fun removeFromWatched(movieId: Int) {
        viewModelScope.launch {
            repository.toggleWatched(movieId, false)
            watchedMovieRepository?.unmarkMovieAsWatched(movieId)
        }
    }
}
