package com.pitstop.app.data.remote.dto

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val email: String,
    val password: String,
    val name: String? = null
)

data class UserDto(
    val id: String,
    val email: String,
    val name: String? = null
)

data class AuthResponse(
    val token: String,
    val user: UserDto
)

data class ApiErrorResponse(
    val error: String
)
