package com.pitstop.app.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pitstop.app.data.remote.dto.ServiceItemDto
import com.pitstop.app.data.repository.AuthRepository
import com.pitstop.app.data.repository.ItemRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ItemListUiState(
    val items: List<ServiceItemDto> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "all",
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val currentPage: Int = 1,
    val errorMessage: String? = null
)

private data class ListFilterAndStatus(
    val searchQuery: String = "",
    val selectedCategory: String = "all",
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val currentPage: Int = 1,
    val errorMessage: String? = null
)

class ItemListViewModel(
    private val itemRepository: ItemRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    companion object {
        private const val PAGE_SIZE = 20
        private const val SEARCH_DEBOUNCE_MS = 300L

        fun provideFactory(
            itemRepository: ItemRepository,
            authRepository: AuthRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ItemListViewModel(itemRepository, authRepository) as T
            }
        }
    }

    private val _status = MutableStateFlow(ListFilterAndStatus())
    private var fetchJob: Job? = null
    private var debounceJob: Job? = null

    val uiState: StateFlow<ItemListUiState> = combine(
        itemRepository.itemsFlow,
        _status
    ) { allItems, status ->
        val query = status.searchQuery.trim()
        val category = status.selectedCategory
        val filtered = allItems.filter { item ->
            val matchesQuery = query.isEmpty() || item.serviceName.contains(query, ignoreCase = true)
            val matchesCategory = category.equals("all", ignoreCase = true) ||
                item.category.equals(category, ignoreCase = true)
            matchesQuery && matchesCategory
        }
        ItemListUiState(
            items = filtered,
            searchQuery = status.searchQuery,
            selectedCategory = status.selectedCategory,
            isLoading = status.isLoading,
            isLoadingMore = status.isLoadingMore,
            hasMore = status.hasMore,
            currentPage = status.currentPage,
            errorMessage = status.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ItemListUiState(isLoading = true)
    )

    init {
        refresh()
    }

    fun refresh() {
        debounceJob?.cancel()
        fetchPage(page = 1)
    }

    fun loadNextPage() {
        val status = _status.value
        if (status.isLoading || status.isLoadingMore || !status.hasMore) return
        fetchPage(page = status.currentPage + 1)
    }

    fun onSearchQueryChange(query: String) {
        _status.update { it.copy(searchQuery = query) }
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            fetchPage(page = 1)
        }
    }

    fun onCategorySelected(category: String) {
        if (_status.value.selectedCategory.equals(category, ignoreCase = true)) return
        _status.update { it.copy(selectedCategory = category) }
        debounceJob?.cancel()
        fetchPage(page = 1)
    }

    fun clearError() {
        _status.update { it.copy(errorMessage = null) }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }

    private fun fetchPage(page: Int) {
        fetchJob?.cancel()
        val snapshot = _status.value
        fetchJob = viewModelScope.launch {
            _status.update {
                it.copy(
                    isLoading = page == 1,
                    isLoadingMore = page > 1,
                    errorMessage = null
                )
            }
            itemRepository.fetchItems(
                page = page,
                limit = PAGE_SIZE,
                query = snapshot.searchQuery,
                category = snapshot.selectedCategory
            ).fold(
                onSuccess = { pagination ->
                    _status.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            currentPage = pagination.page,
                            hasMore = pagination.hasMore
                        )
                    }
                },
                onFailure = { error ->
                    _status.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = error.message ?: "Failed to load records"
                        )
                    }
                }
            )
        }
    }
}
