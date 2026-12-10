package com.pitstop.app.data.remote.dto

data class ServiceItemDto(
    val id: String,
    val userId: String,
    val serviceName: String,
    val cost: Double,
    val mileage: Double,
    val serviceDate: String, // YYYY-MM-DD
    val category: String,    // "Maintenance", "Repair", "Inspection"
    val isCompleted: Boolean,
    val createdAt: String? = null
)

data class PaginationDto(
    val total: Int,
    val page: Int,
    val limit: Int,
    val totalPages: Int,
    val hasMore: Boolean
)

data class PaginatedItemsResponse(
    val data: List<ServiceItemDto>,
    val pagination: PaginationDto
)

data class ItemUpsertRequest(
    val serviceName: String,
    val cost: Double,
    val mileage: Double,
    val serviceDate: String,
    val category: String,
    val isCompleted: Boolean
)
