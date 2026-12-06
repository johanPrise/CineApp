package fr.esgi.cineapp.ui.feed

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.repository.FeedRepository
import fr.esgi.cineapp.model.AppError
import fr.esgi.cineapp.model.FeedItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface FeedUiState {
    object Loading : FeedUiState
    object Empty : FeedUiState
    data class Success(
        val items: List<FeedItem>,
        val isRefreshing: Boolean = false,
        @StringRes val refreshErrorRes: Int? = null
    ) : FeedUiState
    data class Error(@StringRes val messageRes: Int) : FeedUiState
}

class FeedViewModel(
    private val feedRepository: FeedRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<FeedUiState>(FeedUiState.Loading)
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var isFirstResume = true

    init {
        loadFeed()
    }

    fun onResumed() {
        if (isFirstResume) {
            isFirstResume = false
            return
        }
        if (loadJob?.isActive == true) return
        refresh()
    }

    fun refresh() {
        loadFeed(isRefresh = true)
    }

    fun dismissRefreshError() {
        val current = _uiState.value as? FeedUiState.Success ?: return
        if (current.refreshErrorRes != null) {
            _uiState.value = current.copy(refreshErrorRes = null)
        }
    }

    fun loadFeed(isRefresh: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val existingSuccess = _uiState.value as? FeedUiState.Success
            if (isRefresh && existingSuccess != null) {
                _uiState.value = existingSuccess.copy(isRefreshing = true, refreshErrorRes = null)
            } else {
                _uiState.value = FeedUiState.Loading
            }

            feedRepository.getFeed(limit = 20).fold(
                onSuccess = { items ->
                    if (items.isEmpty()) {
                        _uiState.value = FeedUiState.Empty
                    } else {
                        _uiState.value = FeedUiState.Success(items = items, isRefreshing = false)
                    }
                },
                onFailure = { e ->
                    val messageRes = mapErrorToMessageRes(e)
                    val current = _uiState.value as? FeedUiState.Success
                    if (isRefresh && current != null) {
                        _uiState.value = current.copy(isRefreshing = false, refreshErrorRes = messageRes)
                    } else {
                        _uiState.value = FeedUiState.Error(messageRes)
                    }
                }
            )
        }
    }

    @StringRes
    private fun mapErrorToMessageRes(e: Throwable): Int = when (e) {
        is AppError.NetworkError, is AppError.NoConnection -> R.string.error_network
        is AppError.Unauthorized -> R.string.error_session_verification
        is AppError.TooManyRequests -> R.string.error_too_many_requests
        else -> R.string.error_unknown
    }
}
