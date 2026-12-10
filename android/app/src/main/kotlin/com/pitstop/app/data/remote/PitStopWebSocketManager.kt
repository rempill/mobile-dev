package com.pitstop.app.data.remote

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.pitstop.app.BuildConfig
import com.pitstop.app.data.remote.dto.ServiceItemDto
import com.pitstop.app.data.repository.ItemRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import kotlin.math.min

class PitStopWebSocketManager(
    private val client: OkHttpClient,
    private val itemRepository: ItemRepository,
    private val scope: CoroutineScope,
    private val onUnauthorized: () -> Unit
) {
    companion object {
        private const val TAG = "PitStopWS"
        private const val NORMAL_CLOSURE = 1000
        private const val BASE_RECONNECT_DELAY_MS = 2_000L
        private const val MAX_RECONNECT_DELAY_MS = 15_000L
    }

    private data class WsEnvelope(
        val event: String? = null,
        val payload: JsonElement? = null
    )

    private data class DeletedPayload(
        val id: String? = null
    )

    private val gson = Gson()
    private val lock = Any()

    private var activeToken: String? = null
    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0

    fun connect(token: String) {
        synchronized(lock) {
            if (activeToken == token && webSocket != null) return
            reconnectJob?.cancel()
            reconnectJob = null
            webSocket?.close(NORMAL_CLOSURE, "Reconnecting")
            webSocket = null
            activeToken = token
            reconnectAttempts = 0
            openSocketLocked(token)
        }
    }

    fun disconnect() {
        synchronized(lock) {
            activeToken = null
            reconnectAttempts = 0
            reconnectJob?.cancel()
            reconnectJob = null
            webSocket?.close(NORMAL_CLOSURE, "Disconnected")
            webSocket = null
        }
    }

    private fun openSocketLocked(token: String) {
        val wsUrl = buildWebSocketUrl(token)
        val request = Request.Builder().url(wsUrl).build()

        webSocket = client.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    synchronized(lock) {
                        if (this@PitStopWebSocketManager.webSocket !== webSocket) return
                        reconnectAttempts = 0
                    }
                    Log.d(TAG, "Connected to PitStop WebSocket")
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    handleMessage(text)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(NORMAL_CLOSURE, null)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    Log.d(TAG, "WebSocket closed ($code): $reason")
                    scheduleReconnectIfActive(webSocket, token)
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    val code = response?.code
                    Log.w(TAG, "WebSocket failure (http=$code): ${t.message}")
                    if (code == 401 || code == 403) {
                        disconnect()
                        onUnauthorized()
                        return
                    }
                    scheduleReconnectIfActive(webSocket, token)
                }
            }
        )
    }

    private fun scheduleReconnectIfActive(closedSocket: WebSocket, token: String) {
        val delayMs = synchronized(lock) {
            if (webSocket === closedSocket) {
                webSocket = null
            }
            if (activeToken != token) return
            val backoff = BASE_RECONNECT_DELAY_MS * (1L shl min(reconnectAttempts, 3))
            reconnectAttempts++
            min(backoff, MAX_RECONNECT_DELAY_MS)
        }

        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(delayMs)
            synchronized(lock) {
                if (activeToken == token && webSocket == null) {
                    openSocketLocked(token)
                }
            }
        }
    }

    private fun handleMessage(raw: String) {
        runCatching {
            val envelope = gson.fromJson(raw, WsEnvelope::class.java) ?: return
            val payload = envelope.payload ?: return
            when (envelope.event) {
                "ITEM_CREATED", "ITEM_UPDATED" -> {
                    val item = gson.fromJson(payload, ServiceItemDto::class.java) ?: return
                    itemRepository.onRemoteUpsert(item)
                }
                "ITEM_DELETED" -> {
                    val id = gson.fromJson(payload, DeletedPayload::class.java)?.id ?: return
                    itemRepository.onRemoteDelete(id)
                }
            }
        }.onFailure { error ->
            Log.w(TAG, "Failed to parse WebSocket message: ${error.message}")
        }
    }

    private fun buildWebSocketUrl(token: String): String {
        val httpUrl = BuildConfig.BASE_URL.toHttpUrl()
            .newBuilder()
            .addPathSegment("ws")
            .addQueryParameter("token", token)
            .build()
            .toString()

        return when {
            httpUrl.startsWith("https://") -> "wss://" + httpUrl.removePrefix("https://")
            httpUrl.startsWith("http://") -> "ws://" + httpUrl.removePrefix("http://")
            else -> httpUrl
        }
    }
}
