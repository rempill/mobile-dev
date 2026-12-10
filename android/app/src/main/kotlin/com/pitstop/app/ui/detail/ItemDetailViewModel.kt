package com.pitstop.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pitstop.app.data.remote.dto.ItemUpsertRequest
import com.pitstop.app.data.remote.dto.ServiceItemDto
import com.pitstop.app.data.repository.ItemRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ItemDetailUiState(
    val isEditMode: Boolean = false,
    val serviceName: String = "",
    val costText: String = "",
    val mileageText: String = "",
    val serviceDate: String = LocalDate.now().toString(),
    val category: String = "Maintenance",
    val isCompleted: Boolean = false,
    val isLoading: Boolean = false,
    val loadError: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

sealed interface ItemDetailEvent {
    data object Completed : ItemDetailEvent
}

class ItemDetailViewModel(
    private val itemId: String?,
    private val itemRepository: ItemRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ItemDetailUiState(isEditMode = itemId != null)
    )
    val uiState: StateFlow<ItemDetailUiState> = _uiState.asStateFlow()

    private val _events = Channel<ItemDetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        if (itemId != null) {
            val cached = itemRepository.getCachedItem(itemId)
            if (cached != null) {
                applyItem(cached)
            } else {
                loadItem(itemId)
            }
        }
    }

    fun retryLoad() {
        if (itemId != null) {
            loadItem(itemId)
        }
    }

    private fun loadItem(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            itemRepository.getItemById(id).fold(
                onSuccess = { item -> applyItem(item) },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = error.message ?: "Failed to load item"
                        )
                    }
                }
            )
        }
    }

    private fun applyItem(item: ServiceItemDto) {
        val mileageText = if (item.mileage % 1.0 == 0.0) {
            item.mileage.toLong().toString()
        } else {
            item.mileage.toString()
        }
        _uiState.update {
            it.copy(
                isLoading = false,
                loadError = null,
                serviceName = item.serviceName,
                costText = item.cost.toString(),
                mileageText = mileageText,
                serviceDate = item.serviceDate,
                category = item.category,
                isCompleted = item.isCompleted
            )
        }
    }

    fun onServiceNameChange(value: String) {
        _uiState.update { it.copy(serviceName = value, errorMessage = null) }
    }

    fun onCostChange(value: String) {
        _uiState.update { it.copy(costText = value, errorMessage = null) }
    }

    fun onMileageChange(value: String) {
        _uiState.update { it.copy(mileageText = value, errorMessage = null) }
    }

    fun onServiceDateChange(value: String) {
        _uiState.update { it.copy(serviceDate = value, errorMessage = null) }
    }

    fun onCategoryChange(value: String) {
        _uiState.update { it.copy(category = value, errorMessage = null) }
    }

    fun onCompletedChange(value: Boolean) {
        _uiState.update { it.copy(isCompleted = value) }
    }

    fun save() {
        val state = _uiState.value
        if (state.serviceName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Service name is required") }
            return
        }
        val cost = state.costText.replace(',', '.').toDoubleOrNull()
        if (cost == null || cost < 0) {
            _uiState.update { it.copy(errorMessage = "Cost must be a non-negative number") }
            return
        }
        val mileage = state.mileageText.replace(',', '.').toDoubleOrNull()
        if (mileage == null || mileage < 0) {
            _uiState.update { it.copy(errorMessage = "Mileage must be a non-negative number") }
            return
        }
        if (state.serviceDate.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Service date is required (YYYY-MM-DD)") }
            return
        }

        val request = ItemUpsertRequest(
            serviceName = state.serviceName.trim(),
            cost = cost,
            mileage = mileage,
            serviceDate = state.serviceDate.trim(),
            category = state.category,
            isCompleted = state.isCompleted
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val result = if (itemId == null) {
                itemRepository.createItem(request)
            } else {
                itemRepository.updateItem(itemId, request)
            }

            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(ItemDetailEvent.Completed)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = error.message ?: "Save failed")
                    }
                }
            )
        }
    }

    fun delete() {
        val id = itemId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            itemRepository.deleteItem(id).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(ItemDetailEvent.Completed)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = error.message ?: "Delete failed")
                    }
                }
            )
        }
    }

    companion object {
        fun provideFactory(
            itemId: String?,
            itemRepository: ItemRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ItemDetailViewModel(itemId, itemRepository) as T
            }
        }
    }
}
