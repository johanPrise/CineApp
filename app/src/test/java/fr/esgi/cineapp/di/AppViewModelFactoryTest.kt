package fr.esgi.cineapp.di

import androidx.lifecycle.ViewModel
import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.database.MovieEntity
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FeedRepository
import fr.esgi.cineapp.data.repository.FollowRepository
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.repository.ReviewRepository
import fr.esgi.cineapp.data.repository.WatchedMovieRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.FeedItem
import fr.esgi.cineapp.model.Genre
import fr.esgi.cineapp.model.Movie
import fr.esgi.cineapp.model.MovieRef
import fr.esgi.cineapp.model.Review
import fr.esgi.cineapp.model.User
import fr.esgi.cineapp.model.WatchedMovie
import fr.esgi.cineapp.testing.InMemoryMovieDao
import fr.esgi.cineapp.testing.MovieRepositoryFake
import fr.esgi.cineapp.ui.auth.AuthViewModel
import fr.esgi.cineapp.ui.feed.FeedUiState
import fr.esgi.cineapp.ui.feed.FeedViewModel
import fr.esgi.cineapp.ui.friends.FriendsViewModel
import fr.esgi.cineapp.ui.navigation.SessionViewModel
import fr.esgi.cineapp.ui.profile.FriendProfileViewModel
import fr.esgi.cineapp.ui.profile.ProfileViewModel
import fr.esgi.cineapp.viewmodel.CategoriesViewModel
import fr.esgi.cineapp.viewmodel.DetailsViewModel
import fr.esgi.cineapp.viewmodel.FavoritesViewModel
import fr.esgi.cineapp.viewmodel.HomeViewModel
import fr.esgi.cineapp.viewmodel.SearchViewModel
import fr.esgi.cineapp.viewmodel.WatchedViewModel
import fr.esgi.cineapp.viewmodel.WatchlistViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelFactoryTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var factory: AppViewModelFactory
    private lateinit var movieRepository: MovieRepositoryFake
    private lateinit var socialRepository: FactorySocialRepository
    private lateinit var movieDao: InMemoryMovieDao
    private lateinit var localMovieRepository: LocalMovieRepository

    private class UnsupportedViewModel : ViewModel()

    private class FactoryAuthRepository : AuthRepository {
        override val hasSession: Boolean = false
        override val currentEmail: String? = null
        override val currentUserId: String? = null
        override val isSignedIn: Flow<Boolean> = flowOf(false)

        override suspend fun login(email: String, password: String): Result<User> =
            Result.failure(AppError.Unknown())

        override suspend fun register(username: String, email: String, password: String): Result<User> =
            Result.failure(AppError.Unknown())

        override suspend fun profileExists(): Result<Boolean> = Result.success(false)
        override suspend fun loadCurrentProfile(): Result<User?> = Result.success(null)
        override suspend fun updateAvatarUrl(avatarUrl: String?): Result<Unit> = Result.success(Unit)
        override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = Result.success(Unit)
        override fun logout() = Unit
    }

    private class FactorySocialRepository :
        FollowRepository,
        FeedRepository,
        WatchedMovieRepository,
        ReviewRepository {

        val requestedProfileIds = mutableListOf<String>()
        var profileForUser: (String) -> User? = { null }

        override suspend fun searchUsers(query: String, limit: Int): Result<List<User>> =
            Result.success(emptyList())

        override suspend fun getUserProfile(userId: String): Result<User?> {
            requestedProfileIds += userId
            return Result.success(profileForUser(userId))
        }
        override suspend fun followUser(targetUserId: String): Result<Unit> = Result.success(Unit)
        override suspend fun unfollowUser(targetUserId: String): Result<Unit> = Result.success(Unit)
        override suspend fun isFollowing(targetUserId: String): Result<Boolean> = Result.success(false)
        override fun observeIsFollowing(targetUserId: String): Flow<Boolean> = flowOf(false)
        override suspend fun getFollowing(userId: String): Result<List<User>> = Result.success(emptyList())
        override suspend fun getFollowers(userId: String): Result<List<User>> = Result.success(emptyList())
        override suspend fun getFollowingIds(userId: String): Result<List<String>> = Result.success(emptyList())
        override fun observeFollowingIds(userId: String): Flow<List<String>> = flowOf(emptyList())
        override fun observeFollowerIds(userId: String): Flow<List<String>> = flowOf(emptyList())
        override suspend fun getFollowingCount(userId: String): Result<Int> = Result.success(0)
        override suspend fun getFollowersCount(userId: String): Result<Int> = Result.success(0)

        override suspend fun getFeed(
            limit: Int,
            beforeWatchedAt: Long?,
            beforeUserId: String?,
            beforeDocId: String?
        ): Result<List<FeedItem>> = Result.success(emptyList())

        override suspend fun getWatchedMovies(
            userId: String,
            limit: Int,
            beforeWatchedAt: Long?
        ): Result<List<WatchedMovie>> = Result.success(emptyList())

        override fun observeWatchedMovies(userId: String): Flow<List<WatchedMovie>> =
            flowOf(emptyList())

        override suspend fun getWatchedMoviesCount(userId: String): Result<Int> = Result.success(0)

        override suspend fun markMovieAsWatched(
            movie: MovieRef,
            rating: Float?,
            review: String?
        ): Result<WatchedMovie> {
            markedMovie = movie
            return Result.failure(AppError.NetworkError())
        }

        override suspend fun unmarkMovieAsWatched(movieId: Int): Result<Unit> = Result.success(Unit)

        override suspend fun getUserReviews(
            userId: String,
            limit: Int,
            beforeCreatedAt: Long?
        ): Result<List<Review>> = Result.success(emptyList())

        override suspend fun getMovieReviews(
            movieId: Int,
            limit: Int,
            beforeCreatedAt: Long?
        ): Result<List<Review>> = Result.success(emptyList())

        override suspend fun publishOrUpdateReview(
            movie: MovieRef,
            rating: Float,
            comment: String?
        ): Result<Review> = Result.failure(AppError.Unknown())

        override suspend fun deleteReview(movieId: Int): Result<Unit> = Result.success(Unit)

        var markedMovie: MovieRef? = null
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val authRepository = FactoryAuthRepository()
        socialRepository = FactorySocialRepository()
        movieRepository = MovieRepositoryFake()
        movieDao = InMemoryMovieDao()
        localMovieRepository = LocalMovieRepository(movieDao)
        factory = AppViewModelFactory(
            authRepository = authRepository,
            followRepository = socialRepository,
            feedRepository = socialRepository,
            watchedMovieRepository = socialRepository,
            reviewRepository = socialRepository,
            movieRepository = movieRepository,
            localMovieRepository = localMovieRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun create_authViewModel_returnsAuthViewModel() = runTest {
        val viewModel = factory.create(AuthViewModel::class.java)
        advanceUntilIdle()

        assertEquals(AuthViewModel::class.java, viewModel::class.java)
    }

    @Test
    fun create_sessionViewModel_returnsSessionViewModel() = runTest {
        val viewModel = factory.create(SessionViewModel::class.java)
        advanceUntilIdle()

        assertEquals(SessionViewModel::class.java, viewModel::class.java)
    }

    @Test
    fun create_profileViewModel_returnsLoadedProfileViewModel() = runTest {
        val viewModel = factory.create(ProfileViewModel::class.java)
        advanceUntilIdle()

        assertEquals(ProfileViewModel::class.java, viewModel::class.java)
        assertEquals(false, viewModel.uiState.value.isLoading)
        assertEquals(null, viewModel.uiState.value.userProfile)
    }

    @Test
    fun create_friendsViewModel_returnsFriendsViewModel() = runTest {
        val viewModel = factory.create(FriendsViewModel::class.java)
        advanceUntilIdle()

        assertEquals(FriendsViewModel::class.java, viewModel::class.java)
    }

    @Test
    fun create_feedViewModel_returnsEmptyFeedState() = runTest {
        val viewModel = factory.create(FeedViewModel::class.java)
        advanceUntilIdle()

        assertEquals(FeedViewModel::class.java, viewModel::class.java)
        assertEquals(FeedUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun create_homeViewModel_returnsHomeViewModel() = runTest {
        val viewModel = factory.create(HomeViewModel::class.java)
        advanceUntilIdle()

        assertEquals(HomeViewModel::class.java, viewModel::class.java)
    }

    @Test
    fun create_searchViewModel_returnsSearchViewModel() = runTest {
        val viewModel = factory.create(SearchViewModel::class.java)
        advanceUntilIdle()

        assertEquals(SearchViewModel::class.java, viewModel::class.java)
    }

    @Test
    fun create_categoriesViewModel_loadsGenresFromInjectedRepository() = runTest {
        val genres = listOf(Genre(id = 35, name = "Comedy"))
        movieRepository.movieGenresResult = Result.success(genres)

        val viewModel = factory.create(CategoriesViewModel::class.java)
        advanceUntilIdle()

        assertEquals(CategoriesViewModel::class.java, viewModel::class.java)
        assertEquals(genres, viewModel.genres.value)
        assertEquals(false, viewModel.isLoading.value)
    }

    @Test
    fun create_detailsViewModel_loadsMovieAndSynchronizesWatchedState() = runTest {
        val movie = Movie(id = 91, title = "Factory movie")
        movieRepository.movieDetailsResult = Result.success(movie)

        val viewModel = factory.create(DetailsViewModel::class.java)
        viewModel.loadMovieDetails(movie.id)
        advanceUntilIdle()

        assertEquals(DetailsViewModel::class.java, viewModel::class.java)
        assertEquals(movie, viewModel.movie.value)
        assertEquals(false, viewModel.isWatched.value)

        viewModel.toggleWatched()
        advanceUntilIdle()

        assertEquals(MovieRef(movieId = 91, title = "Factory movie", posterPath = null), socialRepository.markedMovie)
        assertEquals(true, localMovieRepository.getMovieById(movie.id)?.isWatched)
        assertEquals(R.string.error_network, viewModel.watchedSyncErrorRes.value)
    }

    @Test
    fun create_favoritesViewModel_persistsFavoriteUsingInjectedRepository() = runTest {
        val viewModel = factory.create(FavoritesViewModel::class.java)
        backgroundScope.launch { viewModel.favorites.collect {} }
        advanceUntilIdle()

        val movie = MovieEntity(movieId = 27, title = "Favorite", posterPath = null, releaseDate = null, voteAverage = 7.5)
        viewModel.addFavorite(movie)
        advanceUntilIdle()

        assertEquals(FavoritesViewModel::class.java, viewModel::class.java)
        assertEquals(listOf(movie.copy(isFavorite = true)), viewModel.favorites.value)
    }

    @Test
    fun create_watchlistViewModel_persistsMovieUsingInjectedRepository() = runTest {
        val viewModel = factory.create(WatchlistViewModel::class.java)
        backgroundScope.launch { viewModel.watchlist.collect {} }
        advanceUntilIdle()

        val movie = MovieEntity(movieId = 28, title = "Watch later", posterPath = null, releaseDate = null, voteAverage = 6.5)
        viewModel.addToWatchlist(movie)
        advanceUntilIdle()

        assertEquals(WatchlistViewModel::class.java, viewModel::class.java)
        assertEquals(listOf(movie.copy(isInWatchlist = true)), viewModel.watchlist.value)
    }

    @Test
    fun create_watchedViewModel_persistsMovieAndMapsInjectedSyncError() = runTest {
        val viewModel = factory.create(WatchedViewModel::class.java)
        backgroundScope.launch { viewModel.watchedMovies.collect {} }
        advanceUntilIdle()

        val movie = MovieEntity(movieId = 29, title = "Watched", posterPath = null, releaseDate = null, voteAverage = 8.0)
        viewModel.markAsWatched(movie)
        advanceUntilIdle()

        assertEquals(WatchedViewModel::class.java, viewModel::class.java)
        assertEquals(listOf(movie.copy(isWatched = true)), viewModel.watchedMovies.value)
        assertEquals(
            MovieRef(movieId = 29, title = "Watched", posterPath = null),
            socialRepository.markedMovie
        )
        assertEquals(R.string.error_network, viewModel.syncErrorRes.value)
    }

    @Test
    fun create_friendProfileViewModel_usesTargetUserIdAndInjectedRepositories() = runTest {
        val targetUserId = "friend_42"
        val profile = User(id = targetUserId, username = "friend")
        socialRepository.profileForUser = { profile }

        val viewModel = factory.createFriendProfileViewModel(targetUserId)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(targetUserId, viewModel.targetUserId)
        assertEquals(listOf(targetUserId), socialRepository.requestedProfileIds)
        assertEquals(profile, viewModel.uiState.value.header.userProfile)
        assertEquals(false, viewModel.isOwnProfile)
    }

    @Test
    fun create_unsupportedViewModel_throwsWithQualifiedClassName() {
        val exception = assertThrows(IllegalArgumentException::class.java) {
            factory.create(UnsupportedViewModel::class.java)
        }

        assertEquals(
            "ViewModel inconnu : ${UnsupportedViewModel::class.java.name}",
            exception.message
        )
    }
}
