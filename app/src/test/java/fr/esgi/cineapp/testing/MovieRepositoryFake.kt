package fr.esgi.cineapp.testing

import androidx.paging.PagingData
import fr.esgi.cineapp.data.repository.MovieRepository
import fr.esgi.cineapp.model.Genre
import fr.esgi.cineapp.model.Movie
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class MovieRepositoryFake : MovieRepository {
    var movieDetailsResult: Result<Movie> = Result.success(Movie(id = 1, title = "Movie"))
    var movieGenresResult: Result<List<Genre>> = Result.success(emptyList())
    var trendingMoviesResult: PagingData<Movie> = PagingData.empty()
    var popularMoviesResult: PagingData<Movie> = PagingData.empty()
    var nowPlayingMoviesResult: PagingData<Movie> = PagingData.empty()
    var genreMoviesResult: PagingData<Movie> = PagingData.empty()
    val requestedGenreIds = mutableListOf<Int>()
    var searchResults: PagingData<Movie> = PagingData.empty()
    val searchQueries = mutableListOf<String>()

    override fun getTrendingMovies(): Flow<PagingData<Movie>> = flowOf(trendingMoviesResult)

    override fun getPopularMovies(): Flow<PagingData<Movie>> = flowOf(popularMoviesResult)

    override fun getNowPlayingMovies(): Flow<PagingData<Movie>> = flowOf(nowPlayingMoviesResult)

    override fun searchMovies(query: String): Flow<PagingData<Movie>> {
        searchQueries += query
        return flowOf(searchResults)
    }

    override fun getMoviesByGenre(genreId: Int): Flow<PagingData<Movie>> {
        requestedGenreIds += genreId
        return flowOf(genreMoviesResult)
    }

    override suspend fun getMovieDetails(movieId: Int): Result<Movie> = movieDetailsResult

    override suspend fun getMovieGenres(): Result<List<Genre>> = movieGenresResult
}
