package com.friendmonitor.app.ui.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.friendmonitor.app.data.Repository
import kotlinx.coroutines.launch

@Composable
fun SettingsSheet(
    repository: Repository,
    onDismiss: () -> Unit,
    onUnpaired: () -> Unit,
) {
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column {
                Text("Privacy controls", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Unpairing deletes all shared telemetry, notifications, and media from the server.")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        repository.unpair()
                        onUnpaired()
                    }
                },
            ) {
                Text("Unpair & Delete Data")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
