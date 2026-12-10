package com.pitstop.app.data.repository

import com.pitstop.app.data.remote.PitStopApi
import com.pitstop.app.data.remote.dto.ItemUpsertRequest
import com.pitstop.app.data.remote.dto.PaginationDto
import com.pitstop.app.data.remote.dto.ServiceItemDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.coroutines.cancellation.CancellationException

class ItemRepository(private val api: PitStopApi) {

    private val _items = MutableStateFlow<List<ServiceItemDto>>(emptyList())
    val itemsFlow: StateFlow<List<ServiceItemDto>> = _items.asStateFlow()

    fun getCachedItem(id: String): ServiceItemDto? = _items.value.find { it.id == id }

    fun clearCache() {
        _items.value = emptyList()
    }

    fun onRemoteUpsert(item: ServiceItemDto) {
        _items.update { list ->
            (listOf(item) + list.filterNot { it.id == item.id })
                .sortedByDescending { it.serviceDate }
        }
    }

    fun onRemoteDelete(id: String) {
        _items.update { list -> list.filterNot { it.id == id } }
    }

    suspend fun fetchItems(
        page: Int = 1,
        limit: Int = 20,
        query: String = "",
        category: String = "all"
    ): Result<PaginationDto> {
        return try {
            val response = api.getItems(page, limit, query, category)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                if (page <= 1) {
                    _items.value = body.data
                } else {
                    _items.update { current ->
                        (current + body.data).distinctBy { it.id }
                    }
                }
                Result.success(body.pagination)
            } else {
                val msg = ApiErrorParser.extractMessage(response, "Failed to load items (${response.code()})")
                Result.failure(Exception(msg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Network error"))
        }
    }

    suspend fun getItemById(id: String): Result<ServiceItemDto> {
        return try {
            val response = api.getItemById(id)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                _items.update { list ->
                    if (list.any { it.id == body.id }) {
                        list.map { if (it.id == body.id) body else it }
                    } else {
                        list
                    }
                }
                Result.success(body)
            } else {
                val msg = ApiErrorParser.extractMessage(response, "Failed to load item (${response.code()})")
                Result.failure(Exception(msg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Network error"))
        }
    }

    suspend fun createItem(request: ItemUpsertRequest): Result<ServiceItemDto> {
        return try {
            val response = api.createItem(request)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                onRemoteUpsert(body)
                Result.success(body)
            } else {
                val msg = ApiErrorParser.extractMessage(response, "Failed to create item (${response.code()})")
                Result.failure(Exception(msg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Network error"))
        }
    }

    suspend fun updateItem(id: String, request: ItemUpsertRequest): Result<ServiceItemDto> {
        return try {
            val response = api.updateItem(id, request)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                onRemoteUpsert(body)
                Result.success(body)
            } else {
                val msg = ApiErrorParser.extractMessage(response, "Failed to update item (${response.code()})")
                Result.failure(Exception(msg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Network error"))
        }
    }

    suspend fun deleteItem(id: String): Result<Unit> {
        return try {
            val response = api.deleteItem(id)
            if (response.isSuccessful) {
                onRemoteDelete(id)
                Result.success(Unit)
            } else {
                val msg = ApiErrorParser.extractMessage(response, "Failed to delete item (${response.code()})")
                Result.failure(Exception(msg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Network error"))
        }
    }
}
