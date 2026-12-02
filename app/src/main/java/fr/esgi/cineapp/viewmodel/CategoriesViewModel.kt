package fr.esgi.cineapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.data.repository.MovieRepository
import fr.esgi.cineapp.model.Genre
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.paging.PagingData
import fr.esgi.cineapp.model.Movie
import kotlinx.coroutines.flow.Flow

class CategoriesViewModel(
    private val repository: MovieRepository
) : ViewModel() {

    private val _genres = MutableStateFlow<List<Genre>>(emptyList())
    val genres: StateFlow<List<Genre>> = _genres.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        loadGenres()
    }



    fun loadGenres() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            repository.getMovieGenres()
                .onSuccess { result ->
                    _genres.value = result
                }
                .onFailure { exception ->
                    _error.value = exception.message
                }

            _isLoading.value = false
        }
    }

    fun getMoviesByGenre(genreId: Int): Flow<PagingData<Movie>> {
        return repository.getMoviesByGenre(genreId)
    }
}
