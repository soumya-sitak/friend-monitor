package com.friendmonitor.app.ui.pairing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.friendmonitor.app.data.Repository
import kotlinx.coroutines.launch

@Composable
fun PairingScreen(
    repository: Repository,
    onPaired: () -> Unit,
) {
    var inviteCode by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }
    var myInviteCode by remember { mutableStateOf<String?>(null) }
    var pairId by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        repository.pairStatus()
            .onSuccess { status ->
                when (status.status) {
                    "active" -> onPaired()
                    "pending_accept" -> {
                        pairId = status.pairId
                        myInviteCode = status.inviteCode
                        statusMessage = "Someone joined! Tap Accept to complete pairing."
                    }
                    "pending_waiting" -> {
                        statusMessage = "Waiting for your friend to accept the pairing."
                    }
                    else -> statusMessage = "Create an invite or join with a friend's code."
                }
            }
            .onFailure { error = it.message }
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Pair with Friend", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text(statusMessage, style = MaterialTheme.typography.bodyMedium)

        myInviteCode?.let { code ->
            Spacer(modifier = Modifier.height(16.dp))
            Text("Your invite code:", style = MaterialTheme.typography.titleMedium)
            Text(code, style = MaterialTheme.typography.headlineLarge)
        }

        error?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (loading) {
            CircularProgressIndicator()
        } else {
            if (pairId != null && myInviteCode != null) {
                Button(
                    onClick = {
                        scope.launch {
                            loading = true
                            repository.acceptPair(pairId!!)
                                .onSuccess { onPaired() }
                                .onFailure { error = it.message }
                            loading = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Accept Pairing")
                }
            } else {
                Button(
                    onClick = {
                        scope.launch {
                            loading = true
                            repository.createInvite()
                                .onSuccess { response ->
                                    myInviteCode = response.inviteCode
                                    pairId = response.pairId
                                    statusMessage = "Share this code with your friend."
                                }
                                .onFailure { error = it.message }
                            loading = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Create Invite Code")
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = joinCode,
                    onValueChange = { joinCode = it },
                    label = { Text("Friend's invite code") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        scope.launch {
                            loading = true
                            repository.joinPair(joinCode)
                                .onSuccess {
                                    statusMessage = it.message ?: "Waiting for friend to accept."
                                }
                                .onFailure { error = it.message }
                            loading = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Join with Code")
                }
            }
        }
    }
}
