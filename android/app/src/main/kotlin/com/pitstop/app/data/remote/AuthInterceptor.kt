package com.pitstop.app.data.remote

import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokenProvider: () -> String?,
    private val onUnauthorized: () -> Unit
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath

        // Do not attach Authorization header to auth endpoints
        if (path.startsWith("/api/auth/")) {
            return chain.proceed(originalRequest)
        }

        val token = tokenProvider()
        val authenticatedRequest = if (!token.isNullOrBlank()) {
            originalRequest.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            originalRequest
        }

        val response = chain.proceed(authenticatedRequest)

        // If JWT is missing (401) or invalid/expired (403), trigger session expiration
        if (response.code == 401 || response.code == 403) {
            onUnauthorized()
        }

        return response
    }
}
