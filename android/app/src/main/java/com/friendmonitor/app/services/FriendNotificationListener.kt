package com.friendmonitor.app.services

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.friendmonitor.app.FriendMonitorApp
import com.friendmonitor.app.data.Repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FriendNotificationListener : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: Repository

    override fun onCreate() {
        super.onCreate()
        repository = Repository((application as FriendMonitorApp).sessionManager)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return

        val extras = sbn.notification.extras
        val title = extras.getString("android.title") ?: ""
        val body = extras.getCharSequence("android.text")?.toString() ?: ""
        val appName = try {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(sbn.packageName, 0)
            ).toString()
        } catch (_: Exception) {
            sbn.packageName
        }

        scope.launch {
            repository.uploadNotification(appName, title, body)
        }
    }
}
