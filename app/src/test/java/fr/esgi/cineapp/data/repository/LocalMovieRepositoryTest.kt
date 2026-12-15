package fr.esgi.cineapp.data.repository

import fr.esgi.cineapp.data.database.MovieDao
import fr.esgi.cineapp.data.database.MovieEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMovieRepositoryTest {

    @Test
    fun addMovie_newMovieInsertsItUnchanged() = runTest {
        val movie = movie(isFavorite = true)
        val dao = RecordingMovieDao()

        LocalMovieRepository(dao).addMovie(movie)

        assertEquals(movie, dao.insertedMovie)
    }

    @Test
    fun addMovie_existingMoviePreservesListMembershipAndUpdatesMovieDetails() = runTest {
        val existing = movie(
            title = "Old title",
            isFavorite = true,
            isInWatchlist = false,
            isWatched = true
        )
        val updated = movie(
            title = "Updated title",
            isFavorite = false,
            isInWatchlist = true,
            isWatched = false
        )
        val dao = RecordingMovieDao(existing)

        LocalMovieRepository(dao).addMovie(updated)

        assertEquals(
            updated.copy(
                isFavorite = true,
                isInWatchlist = true,
                isWatched = true
            ),
            dao.insertedMovie
        )
    }

    @Test
    fun addMovie_existingMovieWithoutMembership_doesNotAddMembership() = runTest {
        val existing = movie(title = "Old title")
        val updated = movie(title = "Updated title")
        val dao = RecordingMovieDao(existing)

        LocalMovieRepository(dao).addMovie(updated)

        assertEquals(updated, dao.insertedMovie)
    }

    @Test
    fun addMovie_existingMovieWithoutFavorite_preservesIncomingFavorite() = runTest {
        val existing = movie(title = "Old title")
        val updated = movie(title = "Updated title", isFavorite = true)
        val dao = RecordingMovieDao(existing)

        LocalMovieRepository(dao).addMovie(updated)

        assertEquals(updated, dao.insertedMovie)
    }

    private fun movie(
        title: String = "Movie",
        isFavorite: Boolean = false,
        isInWatchlist: Boolean = false,
        isWatched: Boolean = false
    ) = MovieEntity(
        movieId = 42,
        title = title,
        posterPath = "/poster.jpg",
        releaseDate = "2024-01-01",
        voteAverage = 8.0,
        isFavorite = isFavorite,
        isInWatchlist = isInWatchlist,
        isWatched = isWatched
    )

    private class RecordingMovieDao(
        private val existingMovie: MovieEntity? = null
    ) : MovieDao {
        var insertedMovie: MovieEntity? = null
            private set

        override suspend fun insertMovie(movie: MovieEntity) {
            insertedMovie = movie
        }

        override suspend fun updateFavorite(movieId: Int, isFavorite: Boolean) = unsupported()
        override suspend fun updateWatchlist(movieId: Int, isInWatchlist: Boolean) = unsupported()
        override suspend fun updateWatched(movieId: Int, isWatched: Boolean) = unsupported()
        override fun getFavorites(): Flow<List<MovieEntity>> = unsupported()
        override fun getWatchlist(): Flow<List<MovieEntity>> = unsupported()
        override fun getWatchedMovies(): Flow<List<MovieEntity>> = unsupported()

        override suspend fun getMovieById(movieId: Int): MovieEntity? =
            existingMovie?.takeIf { it.movieId == movieId }

        override suspend fun deleteMovie(movieId: Int) = unsupported()

        private fun unsupported(): Nothing =
            error("This DAO operation is not used by LocalMovieRepositoryTest")
    }
}
