package com.pitstop.app.data.remote

import com.pitstop.app.data.remote.dto.AuthResponse
import com.pitstop.app.data.remote.dto.ItemUpsertRequest
import com.pitstop.app.data.remote.dto.LoginRequest
import com.pitstop.app.data.remote.dto.PaginatedItemsResponse
import com.pitstop.app.data.remote.dto.RegisterRequest
import com.pitstop.app.data.remote.dto.ServiceItemDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface PitStopApi {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @GET("api/items")
    suspend fun getItems(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("q") query: String = "",
        @Query("category") category: String = "all"
    ): Response<PaginatedItemsResponse>

    @GET("api/items/{id}")
    suspend fun getItemById(@Path("id") id: String): Response<ServiceItemDto>

    @POST("api/items")
    suspend fun createItem(@Body request: ItemUpsertRequest): Response<ServiceItemDto>

    @PUT("api/items/{id}")
    suspend fun updateItem(
        @Path("id") id: String,
        @Body request: ItemUpsertRequest
    ): Response<ServiceItemDto>

    @DELETE("api/items/{id}")
    suspend fun deleteItem(@Path("id") id: String): Response<Unit>
}
