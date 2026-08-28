package com.friendmonitor.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.friendmonitor.app.data.Repository
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appContext = applicationContext

        val app = application as FriendMonitorApp
        val repository = Repository(app.sessionManager)

        setContent {
            MaterialTheme {
                val isLoggedIn by app.sessionManager.isLoggedIn.collectAsState(initial = false)
                val consentGiven by app.sessionManager.consentFlow.collectAsState(initial = false)

                AppNavHost(
                    repository = repository,
                    isLoggedIn = isLoggedIn,
                    consentGiven = consentGiven,
                    onConsentGiven = {
                        kotlinx.coroutines.MainScope().launch {
                            app.sessionManager.setConsentGiven()
                        }
                    },
                )
            }
        }
    }

    companion object {
        lateinit var appContext: android.content.Context
    }
}
