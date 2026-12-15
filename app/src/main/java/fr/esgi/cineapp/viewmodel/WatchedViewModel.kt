package fr.esgi.cineapp.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.database.MovieEntity
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.repository.WatchedMovieRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.MovieRef
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _syncErrorRes = MutableStateFlow<Int?>(null)
    val syncErrorRes = _syncErrorRes.asStateFlow()

    fun markAsWatched(movie: MovieEntity) {
        viewModelScope.launch {
            _syncErrorRes.value = null
            repository.addMovie(movie.copy(isWatched = true))
            watchedMovieRepository?.markMovieAsWatched(
                MovieRef(
                    movieId = movie.movieId,
                    title = movie.title,
                    posterPath = movie.posterPath
                )
            )?.exceptionOrNull()?.let { error ->
                _syncErrorRes.value = error.toSyncErrorRes()
            }
        }
    }

    fun removeFromWatched(movieId: Int) {
        viewModelScope.launch {
            _syncErrorRes.value = null
            repository.toggleWatched(movieId, false)
            watchedMovieRepository?.unmarkMovieAsWatched(movieId)
                ?.exceptionOrNull()?.let { error ->
                    _syncErrorRes.value = error.toSyncErrorRes()
                }
        }
    }

    fun dismissSyncError() {
        _syncErrorRes.value = null
    }
}

@StringRes
internal fun Throwable.toSyncErrorRes(): Int = when (this) {
    is AppError.NetworkError, is AppError.NoConnection, is AppError.Timeout -> R.string.error_network
    is AppError.Unauthorized -> R.string.error_session_verification
    is AppError.TooManyRequests -> R.string.error_too_many_requests
    else -> R.string.error_unknown
}
