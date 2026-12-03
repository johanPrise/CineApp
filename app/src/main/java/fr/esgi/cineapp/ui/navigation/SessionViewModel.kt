package fr.esgi.cineapp.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SessionState {
    object Loading : SessionState
    object LoggedOut : SessionState
    object LoggedIn : SessionState
}

class SessionViewModel(
    private val repo: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.value = if (!repo.hasSession) SessionState.LoggedOut else
                repo.profileExists().fold(
                    onSuccess = { exists ->
                        if (!exists) {
                            repo.logout()
                            SessionState.LoggedOut
                        } else SessionState.LoggedIn
                    },
                    onFailure = { SessionState.LoggedIn }
                )

            repo.isSignedIn.collect { isSigned ->
                if (!isSigned) {
                    _state.value = SessionState.LoggedOut
                } else if (_state.value is SessionState.LoggedOut) {
                    _state.value = SessionState.LoggedIn
                }
            }
        }
    }
}
