package com.pitstop.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.dataStore by preferencesDataStore(name = "pitstop_auth")

sealed interface AuthStatus {
    data object Loading : AuthStatus
    data class Unauthenticated(val reason: String? = null) : AuthStatus
    data class Authenticated(
        val token: String,
        val email: String,
        val name: String?
    ) : AuthStatus
}

class TokenManager(
    private val context: Context,
    scope: CoroutineScope
) {
    companion object {
        private val TOKEN_KEY = stringPreferencesKey("jwt_token")
        private val EMAIL_KEY = stringPreferencesKey("user_email")
        private val NAME_KEY = stringPreferencesKey("user_name")
    }

    private val mutex = Mutex()
    private val _authStatus = MutableStateFlow<AuthStatus>(AuthStatus.Loading)
    val authStatus: StateFlow<AuthStatus> = _authStatus.asStateFlow()

    init {
        scope.launch {
            mutex.withLock {
                if (_authStatus.value !is AuthStatus.Loading) return@withLock
                val prefs = context.dataStore.data.first()
                val token = prefs[TOKEN_KEY]
                val email = prefs[EMAIL_KEY]
                val name = prefs[NAME_KEY]
                _authStatus.value = if (!token.isNullOrBlank() && !email.isNullOrBlank()) {
                    AuthStatus.Authenticated(token = token, email = email, name = name)
                } else {
                    AuthStatus.Unauthenticated()
                }
            }
        }
    }

    fun currentToken(): String? = (_authStatus.value as? AuthStatus.Authenticated)?.token

    suspend fun saveSession(token: String, email: String, name: String?) {
        mutex.withLock {
            context.dataStore.edit { prefs ->
                prefs[TOKEN_KEY] = token
                prefs[EMAIL_KEY] = email
                if (name != null) {
                    prefs[NAME_KEY] = name
                } else {
                    prefs.remove(NAME_KEY)
                }
            }
            _authStatus.value = AuthStatus.Authenticated(token = token, email = email, name = name)
        }
    }

    suspend fun clearSession() {
        mutex.withLock {
            clearPrefs()
            _authStatus.value = AuthStatus.Unauthenticated(reason = null)
        }
    }

    suspend fun expireSession() {
        mutex.withLock {
            if (_authStatus.value is AuthStatus.Unauthenticated) return@withLock
            clearPrefs()
            _authStatus.value = AuthStatus.Unauthenticated(
                reason = "Your session expired. Please sign in again."
            )
        }
    }

    fun consumeAuthReason() {
        _authStatus.update { status ->
            if (status is AuthStatus.Unauthenticated && status.reason != null) {
                status.copy(reason = null)
            } else {
                status
            }
        }
    }

    private suspend fun clearPrefs() {
        context.dataStore.edit { prefs ->
            prefs.remove(TOKEN_KEY)
            prefs.remove(EMAIL_KEY)
            prefs.remove(NAME_KEY)
        }
    }
}
