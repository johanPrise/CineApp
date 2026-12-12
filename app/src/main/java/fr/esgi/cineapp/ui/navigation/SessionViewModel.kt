package fr.esgi.cineapp.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.data.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SessionState {
    object Loading : SessionState
    object LoggedOut : SessionState
    object LoggedIn : SessionState
    object Error : SessionState
}

class SessionViewModel(
    private val repo: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            repo.isSignedIn.collect { isSigned ->
                if (isSigned) {
                    refreshSession()
                } else {
                    refreshJob?.cancel()
                    _state.value = SessionState.LoggedOut
                }
            }
        }
    }

    fun retry() = refreshSession(forceLoading = true)

    fun logout() {
        refreshJob?.cancel()
        repo.logout()
    }

    private fun refreshSession(forceLoading: Boolean = false) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            if (_state.value == SessionState.Loading || _state.value == SessionState.Error || forceLoading) {
                _state.value = SessionState.Loading
            }

            if (!repo.hasSession) {
                _state.value = SessionState.LoggedOut
                return@launch
            }

            _state.value = repo.profileExists().fold(
                onSuccess = { exists ->
                    if (exists) SessionState.LoggedIn else {
                        repo.logout()
                        SessionState.LoggedOut
                    }
                },
                onFailure = { SessionState.Error }
            )
        }
    }
}
