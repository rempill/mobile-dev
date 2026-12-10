package com.pitstop.app.di

import android.content.Context
import com.pitstop.app.data.local.AuthStatus
import com.pitstop.app.data.local.TokenManager
import com.pitstop.app.data.remote.PitStopWebSocketManager
import com.pitstop.app.data.remote.RetrofitClient
import com.pitstop.app.data.repository.AuthRepository
import com.pitstop.app.data.repository.ItemRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val tokenManager = TokenManager(context.applicationContext, appScope)

    private val onUnauthorized: () -> Unit = {
        appScope.launch {
            tokenManager.expireSession()
        }
    }

    private val api = RetrofitClient.create(
        tokenProvider = { tokenManager.currentToken() },
        onUnauthorized = onUnauthorized
    )

    val authRepository = AuthRepository(api, tokenManager)
    val itemRepository = ItemRepository(api)

    private val webSocketManager = PitStopWebSocketManager(
        client = RetrofitClient.createWebSocketClient(),
        itemRepository = itemRepository,
        scope = appScope,
        onUnauthorized = onUnauthorized
    )

    init {
        appScope.launch {
            tokenManager.authStatus.collect { status ->
                when (status) {
                    is AuthStatus.Authenticated -> {
                        webSocketManager.connect(status.token)
                    }
                    is AuthStatus.Unauthenticated -> {
                        webSocketManager.disconnect()
                        itemRepository.clearCache()
                    }
                    AuthStatus.Loading -> Unit
                }
            }
        }
    }
}
