package fr.esgi.cineapp.ui.feed

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.esgi.cineapp.R
import fr.esgi.cineapp.data.repository.FeedRepository
import fr.esgi.cineapp.model.FeedItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface FeedUiState {
    object Loading : FeedUiState
    object Empty : FeedUiState
    data class Success(val items: List<FeedItem>, val isRefreshing: Boolean = false) : FeedUiState
    data class Error(@StringRes val messageRes: Int) : FeedUiState
}

class FeedViewModel(
    private val feedRepository: FeedRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<FeedUiState>(FeedUiState.Loading)
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    init {
        loadFeed()
    }

    fun refresh() {
        loadFeed(isRefresh = true)
    }

    fun loadFeed(isRefresh: Boolean = false) {
        viewModelScope.launch {
            if (isRefresh && _uiState.value is FeedUiState.Success) {
                val current = _uiState.value as FeedUiState.Success
                _uiState.value = current.copy(isRefreshing = true)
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
                onFailure = {
                    _uiState.value = FeedUiState.Error(R.string.error_network)
                }
            )
        }
    }
}
