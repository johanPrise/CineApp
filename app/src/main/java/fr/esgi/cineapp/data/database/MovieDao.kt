package fr.esgi.cineapp.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovie(movie: MovieEntity)

    @Query("UPDATE local_movies SET isFavorite = :isFavorite WHERE movieId = :movieId")
    suspend fun updateFavorite(movieId: Int, isFavorite: Boolean)

    @Query("UPDATE local_movies SET isInWatchlist = :isInWatchlist WHERE movieId = :movieId")
    suspend fun updateWatchlist(movieId: Int, isInWatchlist: Boolean)

    @Query("UPDATE local_movies SET isWatched = :isWatched WHERE movieId = :movieId")
    suspend fun updateWatched(movieId: Int, isWatched: Boolean)

    @Query("SELECT * FROM local_movies WHERE isFavorite = 1")
    fun getFavorites(): Flow<List<MovieEntity>>

    @Query("SELECT * FROM local_movies WHERE isInWatchlist = 1")
    fun getWatchlist(): Flow<List<MovieEntity>>

    @Query("SELECT * FROM local_movies WHERE isWatched = 1")
    fun getWatchedMovies(): Flow<List<MovieEntity>>

    @Query("SELECT * FROM local_movies WHERE movieId = :movieId")
    suspend fun getMovieById(movieId: Int): MovieEntity?

    @Query("DELETE FROM local_movies WHERE movieId = :movieId")
    suspend fun deleteMovie(movieId: Int)
}
