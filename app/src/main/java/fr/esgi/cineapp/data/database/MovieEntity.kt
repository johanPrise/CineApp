package fr.esgi.cineapp.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_movies")
data class MovieEntity(
    @PrimaryKey
    val movieId: Int,

    val title: String,
    val posterPath: String?,
    val releaseDate: String?,
    val voteAverage: Double,

    val isFavorite: Boolean = false,
    val isInWatchlist: Boolean = false,
    val isWatched: Boolean = false
)
