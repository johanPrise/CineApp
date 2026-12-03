package fr.esgi.cineapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import fr.esgi.cineapp.data.repository.MovieRepository

class HomeViewModel(
    repository: MovieRepository
) : ViewModel() {

    val trendingMovies = repository.getTrendingMovies()
        .cachedIn(viewModelScope)

    val popularMovies = repository.getPopularMovies()
        .cachedIn(viewModelScope)

    val nowPlayingMovies = repository.getNowPlayingMovies()
        .cachedIn(viewModelScope)
}
