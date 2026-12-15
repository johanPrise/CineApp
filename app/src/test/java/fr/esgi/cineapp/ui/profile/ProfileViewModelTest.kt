package fr.esgi.cineapp.ui.profile

import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.database.MovieDao
import fr.esgi.cineapp.data.database.MovieEntity
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FollowRepository
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.repository.ReviewRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.MovieRef
import fr.esgi.cineapp.model.Review
import fr.esgi.cineapp.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeAuthRepository(
        private val uid: String = "user_123",
        var shouldFail: Boolean = false
    ) : AuthRepository {
        var loggedOut = false
        override val hasSession: Boolean = true
        override val currentEmail: String = "user@test.com"
        override val currentUserId: String = uid
        override val isSignedIn: Flow<Boolean> = MutableStateFlow(true)
        override suspend fun login(email: String, password: String): Result<User> = Result.success(User(uid, "testuser"))
        override suspend fun register(username: String, email: String, password: String): Result<User> = Result.success(User(uid, username))
        override suspend fun profileExists(): Result<Boolean> = Result.success(true)
        override suspend fun loadCurrentProfile(): Result<User?> {
            return if (shouldFail) {
                Result.failure(AppError.NetworkError())
            } else {
                Result.success(User(uid, "testuser"))
            }
        }
        var updatedAvatarUrl: String? = null
        var avatarUpdateFailure: Throwable? = null
        override suspend fun updateAvatarUrl(avatarUrl: String?): Result<Unit> {
            val failure = avatarUpdateFailure
            return if (failure != null) {
                Result.failure(failure)
            } else {
                updatedAvatarUrl = avatarUrl
                Result.success(Unit)
            }
        }
        override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = Result.success(Unit)
        override fun logout() {
            loggedOut = true
        }
    }

    private class FakeFollowRepository : FollowRepository {
        val followerIdsFlow = MutableStateFlow<List<String>>(listOf("f1", "f2"))
        val followingIdsFlow = MutableStateFlow<List<String>>(listOf("u1"))

        override suspend fun searchUsers(query: String, limit: Int): Result<List<User>> = Result.success(emptyList())
        override suspend fun getUserProfile(userId: String): Result<User?> = Result.success(User(userId, "user_$userId"))
        override suspend fun followUser(targetUserId: String): Result<Unit> = Result.success(Unit)
        override suspend fun unfollowUser(targetUserId: String): Result<Unit> = Result.success(Unit)
        override suspend fun isFollowing(targetUserId: String): Result<Boolean> = Result.success(false)
        override fun observeIsFollowing(targetUserId: String): Flow<Boolean> = MutableStateFlow(false)
        override suspend fun getFollowing(userId: String): Result<List<User>> = Result.success(emptyList())
        override suspend fun getFollowers(userId: String): Result<List<User>> = Result.success(emptyList())
        override suspend fun getFollowingIds(userId: String): Result<List<String>> = Result.success(followingIdsFlow.value)
        override fun observeFollowingIds(userId: String): Flow<List<String>> = followingIdsFlow
        override fun observeFollowerIds(userId: String): Flow<List<String>> = followerIdsFlow
        override suspend fun getFollowingCount(userId: String): Result<Int> = Result.success(followingIdsFlow.value.size)
        override suspend fun getFollowersCount(userId: String): Result<Int> = Result.success(followerIdsFlow.value.size)
    }

    private class FakeMovieDao : MovieDao {
        val favoritesFlow = MutableStateFlow<List<MovieEntity>>(listOf(
            MovieEntity(1, "Movie 1", "", "", 0.0, isFavorite = true, isInWatchlist = false, isWatched = false)
        ))
        val watchlistFlow = MutableStateFlow<List<MovieEntity>>(listOf(
            MovieEntity(2, "Movie 2", "", "", 0.0, isFavorite = false, isInWatchlist = true, isWatched = false),
            MovieEntity(3, "Movie 3", "", "", 0.0, isFavorite = false, isInWatchlist = true, isWatched = false)
        ))
        val watchedFlow = MutableStateFlow<List<MovieEntity>>(listOf(
            MovieEntity(4, "Movie 4", "", "", 0.0, isFavorite = false, isInWatchlist = false, isWatched = true)
        ))

        override suspend fun insertMovie(movie: MovieEntity) {}
        override suspend fun updateFavorite(movieId: Int, isFavorite: Boolean) {}
        override suspend fun updateWatchlist(movieId: Int, isInWatchlist: Boolean) {}
        override suspend fun updateWatched(movieId: Int, isWatched: Boolean) {}
        override fun getFavorites(): Flow<List<MovieEntity>> = favoritesFlow
        override fun getWatchlist(): Flow<List<MovieEntity>> = watchlistFlow
        override fun getWatchedMovies(): Flow<List<MovieEntity>> = watchedFlow
        override suspend fun getMovieById(movieId: Int): MovieEntity? = null
        override suspend fun deleteMovie(movieId: Int) {}
    }

    private class FakeReviewRepository : ReviewRepository {
        val userReviews = listOf(
            Review(id = "r1", userId = "user_123", username = "testuser", movieId = 1, rating = 4.5f)
        )
        override suspend fun getUserReviews(userId: String, limit: Int, beforeCreatedAt: Long?): Result<List<Review>> {
            return Result.success(userReviews)
        }
        override suspend fun getMovieReviews(movieId: Int, limit: Int, beforeCreatedAt: Long?): Result<List<Review>> = Result.success(emptyList())
        override suspend fun publishOrUpdateReview(movie: MovieRef, rating: Float, comment: String?): Result<Review> = Result.failure(AppError.Unknown())
        override suspend fun deleteReview(movieId: Int): Result<Unit> = Result.success(Unit)
    }

    private lateinit var fakeAuth: FakeAuthRepository
    private lateinit var fakeFollow: FakeFollowRepository
    private lateinit var fakeMovieDao: FakeMovieDao
    private lateinit var localMovieRepository: LocalMovieRepository
    private lateinit var fakeReviewRepository: FakeReviewRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeAuth = FakeAuthRepository("user_123")
        fakeFollow = FakeFollowRepository()
        fakeMovieDao = FakeMovieDao()
        localMovieRepository = LocalMovieRepository(fakeMovieDao)
        fakeReviewRepository = FakeReviewRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadProfile_success_updatesUiStateWithProfileAndCounts() = runTest {
        val viewModel = ProfileViewModel(fakeAuth, fakeFollow, localMovieRepository, fakeReviewRepository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.errorRes)
        assertEquals("testuser", state.userProfile?.username)
        assertEquals("user@test.com", state.email)
        assertEquals(2, state.followersCount)
        assertEquals(1, state.followingCount)
        assertEquals(1, state.favoritesCount)
        assertEquals(2, state.watchlistCount)
        assertEquals(1, state.watchedCount)
        assertEquals(1, state.reviewsCount)
    }

    @Test
    fun loadProfile_failure_updatesErrorRes() = runTest {
        fakeAuth.shouldFail = true
        val viewModel = ProfileViewModel(fakeAuth, fakeFollow, localMovieRepository, fakeReviewRepository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(R.string.error_network, state.errorRes)
    }

    @Test
    fun logout_callsAuthRepositoryLogout() = runTest {
        val viewModel = ProfileViewModel(fakeAuth, fakeFollow, localMovieRepository, fakeReviewRepository)
        viewModel.logout()
        assertTrue(fakeAuth.loggedOut)
    }

    @Test
    fun editAvatarDialog_openAndDismiss_updatesUiState() = runTest {
        val viewModel = ProfileViewModel(fakeAuth, fakeFollow, localMovieRepository, fakeReviewRepository)
        viewModel.openEditAvatarDialog()
        assertTrue(viewModel.uiState.value.showEditAvatarDialog)

        viewModel.dismissEditAvatarDialog()
        assertFalse(viewModel.uiState.value.showEditAvatarDialog)
    }

    @Test
    fun updateAvatarUrl_success_updatesUserProfileAndClosesDialog() = runTest {
        val viewModel = ProfileViewModel(fakeAuth, fakeFollow, localMovieRepository, fakeReviewRepository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.openEditAvatarDialog()
        val validUrl = "https://example.com/avatar.jpg"
        viewModel.updateAvatarUrl(validUrl)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(validUrl, fakeAuth.updatedAvatarUrl)
        assertEquals(validUrl, state.userProfile?.avatarUrl)
        assertFalse(state.isUpdatingAvatar)
        assertFalse(state.showEditAvatarDialog)
        assertNull(state.avatarErrorRes)
    }

    @Test
    fun updateAvatarUrl_invalidUrl_setsAvatarErrorRes() = runTest {
        val viewModel = ProfileViewModel(fakeAuth, fakeFollow, localMovieRepository, fakeReviewRepository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.updateAvatarUrl("ftp://invalid-scheme.com")
        val state = viewModel.uiState.value

        assertEquals(R.string.profile_edit_avatar_invalid_url, state.avatarErrorRes)
        assertNull(fakeAuth.updatedAvatarUrl)
    }

    @Test
    fun updateAvatarUrl_repositoryFailuresStopLoadingAndKeepDialogOpen() = runTest {
        val viewModel = ProfileViewModel(fakeAuth, fakeFollow, localMovieRepository, fakeReviewRepository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        viewModel.openEditAvatarDialog()

        fakeAuth.avatarUpdateFailure = AppError.NetworkError()
        viewModel.updateAvatarUrl("https://example.com/avatar.jpg")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isUpdatingAvatar)
        assertTrue(viewModel.uiState.value.showEditAvatarDialog)
        assertEquals(R.string.error_network, viewModel.uiState.value.avatarErrorRes)

        fakeAuth.avatarUpdateFailure = IllegalStateException("write failed")
        viewModel.updateAvatarUrl("https://example.com/avatar.jpg")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isUpdatingAvatar)
        assertTrue(viewModel.uiState.value.showEditAvatarDialog)
        assertEquals(R.string.error_unknown, viewModel.uiState.value.avatarErrorRes)
    }
}
