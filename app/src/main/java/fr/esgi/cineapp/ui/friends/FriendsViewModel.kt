package fr.esgi.cineapp.ui.friends

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FollowRepository
import fr.esgi.cineapp.model.User
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

enum class FriendsTab {
    FOLLOWING,
    FOLLOWERS
}

sealed interface SearchUiState {
    object Idle : SearchUiState
    object Loading : SearchUiState
    data class Success(val users: List<User>) : SearchUiState
    object Empty : SearchUiState
    data class Error(@StringRes val messageRes: Int) : SearchUiState
}

data class FriendsUiState(
    val selectedTab: FriendsTab = FriendsTab.FOLLOWING,
    val searchQuery: String = "",
    val followingUsers: List<User> = emptyList(),
    val followerUsers: List<User> = emptyList(),
    val followingIds: Set<String> = emptySet(),
    val isLoadingLists: Boolean = true,
    val actionErrorRes: Int? = null
)

private data class SocialListsState(
    val followingUsers: List<User> = emptyList(),
    val followerUsers: List<User> = emptyList(),
    val followingIds: Set<String> = emptySet(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class FriendsViewModel(
    private val followRepository: FollowRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val currentUid: String
        get() = authRepository.currentUserId.orEmpty()

    private val _selectedTab = MutableStateFlow(FriendsTab.FOLLOWING)
    val selectedTab: StateFlow<FriendsTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _actionErrorRes = MutableStateFlow<Int?>(null)

    val searchState: StateFlow<SearchUiState> = _searchQuery
        .debounce(300.milliseconds)
        .distinctUntilChanged()
        .flatMapLatest { q ->
            val clean = q.trim()
            if (clean.length < 2) {
                flowOf(SearchUiState.Idle)
            } else {
                flow {
                    emit(SearchUiState.Loading)
                    val result = followRepository.searchUsers(clean).getOrThrow()
                    val filtered = if (currentUid.isNotBlank()) result.filter { it.id != currentUid } else result
                    if (filtered.isEmpty()) {
                        emit(SearchUiState.Empty)
                    } else {
                        emit(SearchUiState.Success(filtered))
                    }
                }.catch {
                    emit(SearchUiState.Error(R.string.error_network))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SearchUiState.Idle
        )

    private val _followingUsers = MutableStateFlow<List<User>>(emptyList())
    val followingUsers: StateFlow<List<User>> = _followingUsers.asStateFlow()

    private val _followerUsers = MutableStateFlow<List<User>>(emptyList())
    val followerUsers: StateFlow<List<User>> = _followerUsers.asStateFlow()

    private val _followingIds = MutableStateFlow<Set<String>>(emptySet())
    val followingIds: StateFlow<Set<String>> = _followingIds.asStateFlow()

    private val _isLoadingLists = MutableStateFlow(true)
    val isLoadingLists: StateFlow<Boolean> = _isLoadingLists.asStateFlow()

    private var listsJob: Job? = null

    private val listsFlow = combine(
        _followingUsers,
        _followerUsers,
        _followingIds,
        _isLoadingLists
    ) { following, followers, followingSet, isLoading ->
        SocialListsState(
            followingUsers = following,
            followerUsers = followers,
            followingIds = followingSet,
            isLoading = isLoading
        )
    }

    val uiState: StateFlow<FriendsUiState> = combine(
        _selectedTab,
        _searchQuery,
        listsFlow,
        _actionErrorRes
    ) { tab, query, lists, actionError ->
        FriendsUiState(
            selectedTab = tab,
            searchQuery = query,
            followingUsers = lists.followingUsers,
            followerUsers = lists.followerUsers,
            followingIds = lists.followingIds,
            isLoadingLists = lists.isLoading,
            actionErrorRes = actionError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FriendsUiState()
    )

    init {
        loadSocialLists()
    }

    fun setSelectedTab(tab: FriendsTab) {
        _selectedTab.value = tab
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun dismissActionError() {
        _actionErrorRes.value = null
    }

    fun loadSocialLists() {
        listsJob?.cancel()
        listsJob = viewModelScope.launch {
            _isLoadingLists.value = true
            val myUid = currentUid.ifBlank {
                authRepository.loadCurrentProfile().getOrNull()?.id.orEmpty()
            }

            if (myUid.isBlank()) {
                _isLoadingLists.value = false
                return@launch
            }

            var followingLoaded = false
            var followersLoaded = false
            fun updateLoadingDone() {
                if (followingLoaded && followersLoaded) {
                    _isLoadingLists.value = false
                }
            }

            launch {
                followRepository.observeFollowingIds(myUid)
                    .catch { emit(emptyList()) }
                    .collect { ids ->
                        _followingIds.value = ids.toSet()
                        if (ids.isEmpty()) {
                            _followingUsers.value = emptyList()
                        } else {
                            followRepository.getFollowing(myUid).onSuccess { users ->
                                _followingUsers.value = users
                            }
                        }
                        followingLoaded = true
                        updateLoadingDone()
                    }
            }

            launch {
                followRepository.observeFollowerIds(myUid)
                    .catch { emit(emptyList()) }
                    .collect { ids ->
                        if (ids.isEmpty()) {
                            _followerUsers.value = emptyList()
                        } else {
                            followRepository.getFollowers(myUid).onSuccess { users ->
                                _followerUsers.value = users
                            }
                        }
                        followersLoaded = true
                        updateLoadingDone()
                    }
            }
        }
    }

    fun toggleFollow(targetUserId: String) {
        val currentlyFollowing = _followingIds.value.contains(targetUserId)
        val previousFollowingUsers = _followingUsers.value
        viewModelScope.launch {
            if (currentlyFollowing) {
                _followingIds.value -= targetUserId
                _followingUsers.value = _followingUsers.value.filter { it.id != targetUserId }
            } else {
                _followingIds.value += targetUserId
            }

            val result = if (currentlyFollowing) {
                followRepository.unfollowUser(targetUserId)
            } else {
                followRepository.followUser(targetUserId)
            }

            result.onFailure {
                if (currentlyFollowing) {
                    _followingIds.value += targetUserId
                    _followingUsers.value = (
                            _followingUsers.value + previousFollowingUsers.filter { it.id == targetUserId }
                            ).distinctBy { it.id }
                } else {
                    _followingIds.value -= targetUserId
                }
                _actionErrorRes.value = R.string.error_network
            }
        }
    }
}
