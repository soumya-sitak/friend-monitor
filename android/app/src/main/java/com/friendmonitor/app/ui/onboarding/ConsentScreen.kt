package com.friendmonitor.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ConsentScreen(onAccept: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Privacy & Consent", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Before you continue, please understand:")
                Spacer(modifier = Modifier.height(8.dp))
                Text("• Both you and your friend must install this app and accept pairing.")
                Spacer(modifier = Modifier.height(4.dp))
                Text("• Location, battery, notifications, and media are shared only with your paired friend.")
                Spacer(modifier = Modifier.height(4.dp))
                Text("• Sensitive data is encrypted before upload. Keys stay on your devices.")
                Spacer(modifier = Modifier.height(4.dp))
                Text("• You can unpair at any time and delete all shared data from the server.")
                Spacer(modifier = Modifier.height(4.dp))
                Text("• Location sharing runs as a foreground service with a visible notification.")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onAccept,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("I understand and agree")
        }
    }
}
