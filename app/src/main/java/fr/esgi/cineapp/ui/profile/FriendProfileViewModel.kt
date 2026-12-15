package fr.esgi.cineapp.ui.profile

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FollowRepository
import fr.esgi.cineapp.data.repository.WatchedMovieRepository
import fr.esgi.cineapp.model.User
import fr.esgi.cineapp.model.WatchedMovie
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FriendProfileHeaderData(
    val userProfile: User? = null,
    val isOwnProfile: Boolean = false,
    val isFollowing: Boolean = false,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    @StringRes val errorRes: Int? = null
)

sealed interface WatchedMoviesUiState {
    object Loading : WatchedMoviesUiState
    object Locked : WatchedMoviesUiState
    data class Unlocked(val movies: List<WatchedMovie>) : WatchedMoviesUiState
    data class Error(@StringRes val messageRes: Int) : WatchedMoviesUiState
}

data class FriendProfileUiState(
    val header: FriendProfileHeaderData = FriendProfileHeaderData(),
    val watchedMoviesState: WatchedMoviesUiState = WatchedMoviesUiState.Loading,
    val isActionLoading: Boolean = false,
    @StringRes val actionErrorRes: Int? = null
)

private data class ActionState(val isLoading: Boolean = false, @StringRes val errorRes: Int? = null)

@OptIn(ExperimentalCoroutinesApi::class)
class FriendProfileViewModel(
    val targetUserId: String,
    private val followRepository: FollowRepository,
    private val watchedMovieRepository: WatchedMovieRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val currentUid: String
        get() = authRepository.currentUserId.orEmpty()

    val isOwnProfile: Boolean = targetUserId.isNotBlank() && targetUserId == currentUid

    private val retryTrigger = MutableStateFlow(0)
    private val actionState = MutableStateFlow(ActionState())

    private fun observeCanViewWall(): Flow<Boolean> =
        followRepository.observeIsFollowing(targetUserId)
            .map { it || isOwnProfile }
            .distinctUntilChanged()

    private val headerFlow: Flow<FriendProfileHeaderData> = retryTrigger.flatMapLatest {
        combine(
            flow { emit(followRepository.getUserProfile(targetUserId)) }
                .catch { emit(Result.failure(it)) },
            followRepository.observeFollowerIds(targetUserId),
            followRepository.observeFollowingIds(targetUserId),
            observeCanViewWall()
        ) { profileResult, followers, following, canView ->
            FriendProfileHeaderData(
                userProfile = profileResult.getOrNull(),
                isOwnProfile = isOwnProfile,
                isFollowing = canView && !isOwnProfile,
                followersCount = followers.size,
                followingCount = following.size,
                errorRes = if (profileResult.isFailure) R.string.error_network else null
            )
        }.catch {
            emit(FriendProfileHeaderData(isOwnProfile = isOwnProfile, errorRes = R.string.error_network))
        }
    }

    private val wallFlow: Flow<WatchedMoviesUiState> = retryTrigger.flatMapLatest {
        observeCanViewWall().flatMapLatest { canView ->
            if (canView) {
                watchedMovieRepository.observeWatchedMovies(targetUserId)
                    .map<List<WatchedMovie>, WatchedMoviesUiState> { WatchedMoviesUiState.Unlocked(it) }
                    .onStart { emit(WatchedMoviesUiState.Loading) }
            } else {
                flowOf(WatchedMoviesUiState.Locked)
            }
        }.catch { emit(WatchedMoviesUiState.Error(R.string.error_network)) }
    }

    val uiState: StateFlow<FriendProfileUiState> =
        combine(headerFlow, wallFlow, actionState) { h, w, a ->
            FriendProfileUiState(
                header = h,
                watchedMoviesState = w,
                isActionLoading = a.isLoading,
                actionErrorRes = a.errorRes
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FriendProfileUiState())

    fun retry() {
        retryTrigger.update { it + 1 }
    }

    fun dismissActionError() {
        actionState.update { it.copy(errorRes = null) }
    }

    fun toggleFollow() {
        val currentlyFollowing = uiState.value.header.isFollowing
        viewModelScope.launch {
            actionState.update { it.copy(isLoading = true, errorRes = null) }
            val result = if (currentlyFollowing) {
                followRepository.unfollowUser(targetUserId)
            } else {
                followRepository.followUser(targetUserId)
            }

            result.fold(
                onSuccess = {
                    actionState.update { it.copy(isLoading = false) }
                },
                onFailure = {
                    actionState.update { it.copy(isLoading = false, errorRes = R.string.error_network) }
                }
            )
        }
    }
}
