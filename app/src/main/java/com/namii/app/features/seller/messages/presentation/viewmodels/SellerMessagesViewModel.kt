package com.namii.app.features.seller.messages.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.namii.app.features.seller.messages.domain.entities.ReceivedContactMessage
import com.namii.app.features.seller.messages.domain.usecases.GetReceivedMessagesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SellerMessagesUiState(
    val messages: List<ReceivedContactMessage> = emptyList(),
    val total: Int = 0,
    val nextPage: Int = 1,
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val loadMoreError: String? = null
)

@HiltViewModel
class SellerMessagesViewModel @Inject constructor(
    private val getReceivedMessagesUseCase: GetReceivedMessagesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SellerMessagesUiState())
    val uiState: StateFlow<SellerMessagesUiState> = _uiState.asStateFlow()

    init {
        loadFirstPage()
    }

    fun loadFirstPage() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, loadMoreError = null)
            }
            getReceivedMessagesUseCase(page = 1).fold(
                onSuccess = { page ->
                    _uiState.update {
                        it.copy(
                            messages = page.items,
                            total = page.total,
                            nextPage = page.page + 1,
                            hasMore = page.hasMore,
                            isLoading = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "No se pudieron cargar los mensajes"
                        )
                    }
                }
            )
        }
    }

    fun loadMore() {
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || !current.hasMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
            getReceivedMessagesUseCase(page = current.nextPage).fold(
                onSuccess = { page ->
                    _uiState.update {
                        it.copy(
                            messages = (it.messages + page.items).distinctBy { m -> m.id },
                            total = page.total,
                            nextPage = page.page + 1,
                            hasMore = page.hasMore,
                            isLoadingMore = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            loadMoreError = err.message ?: "No se pudieron cargar más mensajes"
                        )
                    }
                }
            )
        }
    }
}