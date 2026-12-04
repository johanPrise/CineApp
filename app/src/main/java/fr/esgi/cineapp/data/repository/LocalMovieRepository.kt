package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.data.database.MovieDao
import fr.esgi.cineapp.data.database.MovieEntity
import kotlinx.coroutines.flow.Flow

class LocalMovieRepository(
    private val movieDao: MovieDao
) {

    suspend fun addMovie(movie: MovieEntity) {
        val existingMovie = movieDao.getMovieById(movie.movieId)

        val movieToSave = if (existingMovie != null) {
            movie.copy(
                isFavorite = movie.isFavorite || existingMovie.isFavorite,
                isInWatchlist = movie.isInWatchlist || existingMovie.isInWatchlist,
                isWatched = movie.isWatched || existingMovie.isWatched
            )
        } else {
            movie
        }

        movieDao.insertMovie(movieToSave)
    }

    suspend fun toggleFavorite(movieId: Int, isFavorite: Boolean) {
        movieDao.updateFavorite(movieId, isFavorite)
    }

    suspend fun toggleWatchlist(movieId: Int, isInWatchlist: Boolean) {
        movieDao.updateWatchlist(movieId, isInWatchlist)
    }

    suspend fun toggleWatched(movieId: Int, isWatched: Boolean) {
        movieDao.updateWatched(movieId, isWatched)
    }

    fun getFavorites(): Flow<List<MovieEntity>> {
        return movieDao.getFavorites()
    }

    fun getWatchlist(): Flow<List<MovieEntity>> {
        return movieDao.getWatchlist()
    }

    fun getWatchedMovies(): Flow<List<MovieEntity>> {
        return movieDao.getWatchedMovies()
    }

    suspend fun getMovieById(movieId: Int): MovieEntity? {
        return movieDao.getMovieById(movieId)
    }

    suspend fun deleteMovie(movieId: Int) {
        movieDao.deleteMovie(movieId)
    }
}
