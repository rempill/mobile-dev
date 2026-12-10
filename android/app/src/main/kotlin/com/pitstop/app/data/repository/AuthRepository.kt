package com.pitstop.app.data.repository

import com.pitstop.app.data.local.TokenManager
import com.pitstop.app.data.remote.PitStopApi
import com.pitstop.app.data.remote.dto.LoginRequest
import com.pitstop.app.data.remote.dto.RegisterRequest
import com.pitstop.app.data.remote.dto.UserDto
import kotlin.coroutines.cancellation.CancellationException

class AuthRepository(
    private val api: PitStopApi,
    private val tokenManager: TokenManager
) {
    suspend fun login(email: String, password: String): Result<UserDto> {
        return try {
            val response = api.login(LoginRequest(email.trim(), password))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                tokenManager.saveSession(body.token, body.user.email, body.user.name)
                Result.success(body.user)
            } else {
                val msg = ApiErrorParser.extractMessage(response, "Login failed (${response.code()})")
                Result.failure(Exception(msg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Network error"))
        }
    }

    suspend fun register(email: String, password: String, name: String?): Result<UserDto> {
        return try {
            val cleanName = name?.trim()?.takeIf { it.isNotEmpty() }
            val response = api.register(RegisterRequest(email.trim(), password, cleanName))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                tokenManager.saveSession(body.token, body.user.email, body.user.name)
                Result.success(body.user)
            } else {
                val msg = ApiErrorParser.extractMessage(response, "Registration failed (${response.code()})")
                Result.failure(Exception(msg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Network error"))
        }
    }

    suspend fun logout() {
        tokenManager.clearSession()
    }
}
