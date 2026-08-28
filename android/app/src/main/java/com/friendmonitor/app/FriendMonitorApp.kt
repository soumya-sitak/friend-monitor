package com.friendmonitor.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.friendmonitor.app.data.SessionManager
import com.friendmonitor.app.services.LiveWebSocketClient

class FriendMonitorApp : Application() {
    lateinit var sessionManager: SessionManager
    lateinit var liveClient: LiveWebSocketClient

    override fun onCreate() {
        super.onCreate()
        sessionManager = SessionManager(this)
        liveClient = LiveWebSocketClient(this, sessionManager)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                LOCATION_CHANNEL_ID,
                "Location Sharing",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Shows when location is being shared with your friend"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val LOCATION_CHANNEL_ID = "location_sharing"
    }
}
