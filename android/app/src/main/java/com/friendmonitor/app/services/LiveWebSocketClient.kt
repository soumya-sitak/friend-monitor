package com.friendmonitor.app.services

import android.content.Context
import com.friendmonitor.app.data.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

class LiveWebSocketClient(
    private val context: Context,
    private val sessionManager: SessionManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var webSocket: WebSocket? = null
    private val client = OkHttpClient()

    private val _events = MutableSharedFlow<LiveEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<LiveEvent> = _events

    fun connect() {
        scope.launch {
            val token = sessionManager.getToken() ?: return@launch
            val url = "${com.friendmonitor.app.BuildConfig.API_BASE_URL}/live?token=$token"
            val request = Request.Builder().url(url).build()
            webSocket = client.newWebSocket(request, object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, text: String) {
                    try {
                        val json = JSONObject(text)
                        when (json.getString("type")) {
                            "telemetry" -> {
                                val data = json.getJSONObject("data")
                                _events.tryEmit(
                                    LiveEvent.Telemetry(
                                        latitude = data.getDouble("latitude"),
                                        longitude = data.getDouble("longitude"),
                                        batteryLevel = data.optInt("battery_level", -1),
                                        isCharging = data.optBoolean("is_charging", false),
                                    )
                                )
                            }
                            "notification" -> _events.tryEmit(LiveEvent.Notification)
                            "media" -> _events.tryEmit(LiveEvent.Media)
                        }
                    } catch (_: Exception) {
                        // ignore parse errors
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    scope.launch {
                        kotlinx.coroutines.delay(5000)
                        connect()
                    }
                }
            })
        }
    }

    fun disconnect() {
        webSocket?.close(1000, "User disconnected")
        webSocket = null
    }
}

sealed class LiveEvent {
    data class Telemetry(
        val latitude: Double,
        val longitude: Double,
        val batteryLevel: Int,
        val isCharging: Boolean,
    ) : LiveEvent()

    data object Notification : LiveEvent()
    data object Media : LiveEvent()
}
