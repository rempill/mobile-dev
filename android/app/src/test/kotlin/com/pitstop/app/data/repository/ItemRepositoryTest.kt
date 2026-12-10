package com.pitstop.app.data.repository

import com.pitstop.app.data.remote.PitStopApi
import com.pitstop.app.data.remote.dto.ItemUpsertRequest
import com.pitstop.app.data.remote.dto.PaginatedItemsResponse
import com.pitstop.app.data.remote.dto.ServiceItemDto
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response

class ItemRepositoryTest {

    private val repository = ItemRepository(FakePitStopApi())

    private fun sampleItem(
        id: String,
        name: String = "Oil Change",
        date: String = "2026-11-25"
    ) = ServiceItemDto(
        id = id,
        userId = "user-1",
        serviceName = name,
        cost = 50.0,
        mileage = 100000.0,
        serviceDate = date,
        category = "Maintenance",
        isCompleted = false
    )

    @Test
    fun onRemoteUpsert_insertsDeduplicatesAndSortsDescendingByDate() {
        repository.onRemoteUpsert(sampleItem("1", "Older", "2026-10-01"))
        repository.onRemoteUpsert(sampleItem("2", "Newer", "2026-11-20"))
        repository.onRemoteUpsert(sampleItem("1", "Older Updated", "2026-12-01"))

        val items = repository.itemsFlow.value
        assertEquals(2, items.size)
        assertEquals("1", items[0].id)
        assertEquals("Older Updated", items[0].serviceName)
        assertEquals("2", items[1].id)
    }

    @Test
    fun onRemoteDelete_removesMatchingItem() {
        repository.onRemoteUpsert(sampleItem("1"))
        repository.onRemoteUpsert(sampleItem("2"))

        repository.onRemoteDelete("1")

        val items = repository.itemsFlow.value
        assertEquals(1, items.size)
        assertEquals("2", items[0].id)
    }
}

private class FakePitStopApi : PitStopApi {
    override suspend fun login(request: com.pitstop.app.data.remote.dto.LoginRequest) =
        throw UnsupportedOperationException()

    override suspend fun register(request: com.pitstop.app.data.remote.dto.RegisterRequest) =
        throw UnsupportedOperationException()

    override suspend fun getItems(page: Int, limit: Int, query: String, category: String): Response<PaginatedItemsResponse> =
        throw UnsupportedOperationException()

    override suspend fun getItemById(id: String): Response<ServiceItemDto> =
        throw UnsupportedOperationException()

    override suspend fun createItem(request: ItemUpsertRequest): Response<ServiceItemDto> =
        throw UnsupportedOperationException()

    override suspend fun updateItem(id: String, request: ItemUpsertRequest): Response<ServiceItemDto> =
        throw UnsupportedOperationException()

    override suspend fun deleteItem(id: String): Response<Unit> =
        throw UnsupportedOperationException()
}
