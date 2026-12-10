package com.pitstop.app.data.repository

import com.google.gson.Gson
import com.pitstop.app.data.remote.dto.ApiErrorResponse
import retrofit2.Response

object ApiErrorParser {
    private val gson = Gson()

    fun <T> extractMessage(response: Response<T>, fallback: String): String {
        return try {
            val raw = response.errorBody()?.string()
            if (raw.isNullOrBlank()) {
                fallback
            } else {
                gson.fromJson(raw, ApiErrorResponse::class.java)?.error ?: fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }
}
