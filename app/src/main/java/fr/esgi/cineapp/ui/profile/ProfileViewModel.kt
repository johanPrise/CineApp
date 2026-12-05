package fr.esgi.cineapp.ui.profile

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FollowRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class ProfileUiState(
    val userProfile: User? = null,
    val email: String? = null,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val isLoading: Boolean = true,
    @StringRes val errorRes: Int? = null
)

class ProfileViewModel(
    private val repo: AuthRepository,
    private val followRepository: FollowRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        _uiState.value = _uiState.value.copy(isLoading = true, errorRes = null)
        viewModelScope.launch {
            repo.loadCurrentProfile().fold(
                onSuccess = { user ->
                    _uiState.value = ProfileUiState(
                        userProfile = user,
                        email = repo.currentEmail,
                        isLoading = false
                    )
                    if (user != null) {
                        observeCounts(user.id)
                    }
                },
                onFailure = { e ->
                    val errorRes = if (e is AppError.NetworkError) R.string.error_network else R.string.error_unknown
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorRes = errorRes
                    )
                }
            )
        }
    }

    private fun observeCounts(uid: String) {
        viewModelScope.launch {
            followRepository.observeFollowerIds(uid)
                .catch { emit(emptyList()) }
                .collect { ids ->
                    _uiState.value = _uiState.value.copy(followersCount = ids.size)
                }
        }
        viewModelScope.launch {
            followRepository.observeFollowingIds(uid)
                .catch { emit(emptyList()) }
                .collect { ids ->
                    _uiState.value = _uiState.value.copy(followingCount = ids.size)
                }
        }
    }

    fun logout() {
        repo.logout()
    }
}
