package fr.esgi.cineapp.ui.profile

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FollowRepository
import fr.esgi.cineapp.data.repository.LocalMovieRepository
import fr.esgi.cineapp.data.repository.ReviewRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.User
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val userProfile: User? = null,
    val email: String? = null,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val favoritesCount: Int = 0,
    val watchlistCount: Int = 0,
    val watchedCount: Int = 0,
    val reviewsCount: Int = 0,
    val isLoading: Boolean = true,
    val isUpdatingAvatar: Boolean = false,
    val showEditAvatarDialog: Boolean = false,
    @StringRes val avatarErrorRes: Int? = null,
    @StringRes val errorRes: Int? = null
)

class ProfileViewModel(
    private val repo: AuthRepository,
    private val followRepository: FollowRepository,
    private val localMovieRepository: LocalMovieRepository,
    private val reviewRepository: ReviewRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var countsJob: Job? = null

    init {
        loadProfile()
    }

    fun loadProfile() {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorRes = null) }
        loadJob = viewModelScope.launch {
            repo.loadCurrentProfile().fold(
                onSuccess = { user ->
                    _uiState.update {
                        it.copy(
                            userProfile = user,
                            email = repo.currentEmail,
                            isLoading = false
                        )
                    }
                    if (user != null) {
                        observeCounts(user.id)
                    } else {
                        countsJob?.cancel()
                    }
                },
                onFailure = { e ->
                    val errorRes = if (e is AppError.NetworkError) R.string.error_network else R.string.error_unknown
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorRes = errorRes
                        )
                    }
                }
            )
        }
    }

    private fun observeCounts(uid: String) {
        countsJob?.cancel()
        countsJob = viewModelScope.launch {
            launch {
                followRepository.observeFollowerIds(uid)
                    .catch { emit(emptyList()) }
                    .collect { ids ->
                        _uiState.update { it.copy(followersCount = ids.size) }
                    }
            }
            launch {
                followRepository.observeFollowingIds(uid)
                    .catch { emit(emptyList()) }
                    .collect { ids ->
                        _uiState.update { it.copy(followingCount = ids.size) }
                    }
            }
            launch {
                localMovieRepository.getFavorites()
                    .catch { emit(emptyList()) }
                    .collect { favorites ->
                        _uiState.update { it.copy(favoritesCount = favorites.size) }
                    }
            }
            launch {
                localMovieRepository.getWatchlist()
                    .catch { emit(emptyList()) }
                    .collect { watchlist ->
                        _uiState.update { it.copy(watchlistCount = watchlist.size) }
                    }
            }
            launch {
                localMovieRepository.getWatchedMovies()
                    .catch { emit(emptyList()) }
                    .collect { watched ->
                        _uiState.update { it.copy(watchedCount = watched.size) }
                    }
            }
            launch {
                reviewRepository.getUserReviews(uid)
                    .onSuccess { reviews ->
                        _uiState.update { it.copy(reviewsCount = reviews.size) }
                    }
            }
        }
    }

    fun openEditAvatarDialog() {
        _uiState.update { it.copy(showEditAvatarDialog = true, avatarErrorRes = null) }
    }

    fun dismissEditAvatarDialog() {
        _uiState.update { it.copy(showEditAvatarDialog = false, avatarErrorRes = null) }
    }

    fun updateAvatarUrl(avatarUrl: String?) {
        val cleanUrl = avatarUrl?.trim()?.ifBlank { null }
        if (cleanUrl != null && (cleanUrl.length > 500 || (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")))) {
            _uiState.update { it.copy(avatarErrorRes = R.string.profile_edit_avatar_invalid_url) }
            return
        }
        _uiState.update { it.copy(isUpdatingAvatar = true, avatarErrorRes = null) }
        viewModelScope.launch {
            repo.updateAvatarUrl(cleanUrl).fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            userProfile = state.userProfile?.copy(avatarUrl = cleanUrl),
                            isUpdatingAvatar = false,
                            showEditAvatarDialog = false,
                            avatarErrorRes = null
                        )
                    }
                },
                onFailure = { e ->
                    val errRes = if (e is AppError.NetworkError) R.string.error_network else R.string.error_unknown
                    _uiState.update { it.copy(isUpdatingAvatar = false, avatarErrorRes = errRes) }
                }
            )
        }
    }

    fun logout() {
        repo.logout()
    }
}

