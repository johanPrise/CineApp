package fr.esgi.cineapp.testing

import fr.esgi.cineapp.data.database.MovieDao
import fr.esgi.cineapp.data.database.MovieEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class InMemoryMovieDao : MovieDao {
    private val movies = MutableStateFlow<List<MovieEntity>>(emptyList())

    override suspend fun insertMovie(movie: MovieEntity) {
        movies.value = movies.value.filterNot { it.movieId == movie.movieId } + movie
    }

    override suspend fun updateFavorite(movieId: Int, isFavorite: Boolean) {
        update(movieId) { it.copy(isFavorite = isFavorite) }
    }

    override suspend fun updateWatchlist(movieId: Int, isInWatchlist: Boolean) {
        update(movieId) { it.copy(isInWatchlist = isInWatchlist) }
    }

    override suspend fun updateWatched(movieId: Int, isWatched: Boolean) {
        update(movieId) { it.copy(isWatched = isWatched) }
    }

    override fun getFavorites(): Flow<List<MovieEntity>> =
        movies.map { items -> items.filter { it.isFavorite } }

    override fun getWatchlist(): Flow<List<MovieEntity>> =
        movies.map { items -> items.filter { it.isInWatchlist } }

    override fun getWatchedMovies(): Flow<List<MovieEntity>> =
        movies.map { items -> items.filter { it.isWatched } }

    override suspend fun getMovieById(movieId: Int): MovieEntity? =
        movies.value.firstOrNull { it.movieId == movieId }

    override suspend fun deleteMovie(movieId: Int) {
        movies.value = movies.value.filterNot { it.movieId == movieId }
    }

    private fun update(movieId: Int, transform: (MovieEntity) -> MovieEntity) {
        movies.value = movies.value.map { movie ->
            if (movie.movieId == movieId) transform(movie) else movie
        }
    }
}
