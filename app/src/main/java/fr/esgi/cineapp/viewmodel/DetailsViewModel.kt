package fr.esgi.cineapp.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.data.database.MovieEntity
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.repository.MovieRepository
import fr.esgi.cineapp.data.repository.WatchedMovieRepository
import fr.esgi.cineapp.model.Movie
import fr.esgi.cineapp.model.MovieRef
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DetailsViewModel(
    private val repository: MovieRepository,
    private val localMovieRepository: LocalMovieRepository,
    private val watchedMovieRepository: WatchedMovieRepository? = null
) : ViewModel() {

    private val _movie = MutableStateFlow<Movie?>(null)
    val movie: StateFlow<Movie?> = _movie.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _isFavorite = MutableStateFlow(false)
    val isFavorite: StateFlow<Boolean> = _isFavorite.asStateFlow()

    private val _isWatched = MutableStateFlow(false)
    val isWatched: StateFlow<Boolean> = _isWatched.asStateFlow()

    private val _isInWatchlist = MutableStateFlow(false)
    val isInWatchlist: StateFlow<Boolean> = _isInWatchlist.asStateFlow()

    @StringRes
    private val _watchedSyncErrorRes = MutableStateFlow<Int?>(null)
    val watchedSyncErrorRes: StateFlow<Int?> = _watchedSyncErrorRes.asStateFlow()

    fun dismissWatchedSyncError() {
        _watchedSyncErrorRes.value = null
    }

    fun loadMovieDetails(movieId: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            repository.getMovieDetails(movieId)
                .onSuccess { result ->
                    _movie.value = result

                    val localMovie =
                        localMovieRepository.getMovieById(movieId)

                    _isFavorite.value = localMovie?.isFavorite == true
                    _isInWatchlist.value = localMovie?.isInWatchlist == true
                    _isWatched.value = localMovie?.isWatched == true
                }
                .onFailure { exception ->
                    _error.value = exception.message
                }

            _isLoading.value = false
        }
    }

    fun toggleFavorite() {
        val currentMovie = _movie.value ?: return

        viewModelScope.launch {
            val newFavoriteState = !_isFavorite.value

            if (newFavoriteState) {
                localMovieRepository.addMovie(
                    MovieEntity(
                        movieId = currentMovie.id,
                        title = currentMovie.title,
                        posterPath = currentMovie.posterPath,
                        releaseDate = currentMovie.releaseDate,
                        voteAverage = currentMovie.voteAverage,
                        isFavorite = true
                    )
                )
            } else {
                localMovieRepository.toggleFavorite(
                    currentMovie.id,
                    false
                )
            }

            _isFavorite.value = newFavoriteState
        }
    }

    fun toggleWatchlist() {
        val currentMovie = _movie.value ?: return

        viewModelScope.launch {
            val newWatchlistState = !_isInWatchlist.value

            if (newWatchlistState) {
                localMovieRepository.addMovie(
                    MovieEntity(
                        movieId = currentMovie.id,
                        title = currentMovie.title,
                        posterPath = currentMovie.posterPath,
                        releaseDate = currentMovie.releaseDate,
                        voteAverage = currentMovie.voteAverage,
                        isInWatchlist = true
                    )
                )
            } else {
                localMovieRepository.toggleWatchlist(
                    currentMovie.id,
                    false
                )
            }

            _isInWatchlist.value = newWatchlistState
        }

    }

    fun toggleWatched() {
        val currentMovie = _movie.value ?: return

        viewModelScope.launch {
            _watchedSyncErrorRes.value = null
            val newWatchedState = !_isWatched.value

            if (newWatchedState) {
                localMovieRepository.addMovie(
                    MovieEntity(
                        movieId = currentMovie.id,
                        title = currentMovie.title,
                        posterPath = currentMovie.posterPath,
                        releaseDate = currentMovie.releaseDate,
                        voteAverage = currentMovie.voteAverage,
                        isWatched = true
                    )
                )
                watchedMovieRepository?.markMovieAsWatched(
                    MovieRef(
                        movieId = currentMovie.id,
                        title = currentMovie.title,
                        posterPath = currentMovie.posterPath
                    )
                )?.exceptionOrNull()?.let { error ->
                    _watchedSyncErrorRes.value = error.toSyncErrorRes()
                }
            } else {
                localMovieRepository.toggleWatched(
                    currentMovie.id,
                    false
                )
                watchedMovieRepository?.unmarkMovieAsWatched(currentMovie.id)
                    ?.exceptionOrNull()?.let { error ->
                        _watchedSyncErrorRes.value = error.toSyncErrorRes()
                    }
            }

            _isWatched.value = newWatchedState
        }
    }
}