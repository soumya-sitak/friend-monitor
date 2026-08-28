package com.friendmonitor.app.ui.dashboard

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.friendmonitor.app.FriendMonitorApp
import com.friendmonitor.app.data.DecryptedNotification
import com.friendmonitor.app.data.MediaItem
import com.friendmonitor.app.data.Repository
import com.friendmonitor.app.data.Telemetry
import com.friendmonitor.app.data.User
import com.friendmonitor.app.services.LiveEvent
import com.friendmonitor.app.services.LocationSharingService
import com.friendmonitor.app.ui.permissions.PermissionHelper
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(repository: Repository) {
    val context = LocalContext.current
    val app = context.applicationContext as FriendMonitorApp
    val scope = rememberCoroutineScope()

    var tabIndex by remember { mutableIntStateOf(0) }
    var friend by remember { mutableStateOf<User?>(null) }
    var telemetry by remember { mutableStateOf<Telemetry?>(null) }
    var notifications by remember { mutableStateOf<List<DecryptedNotification>>(emptyList()) }
    var mediaItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview(),
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            scope.launch {
                val file = File(context.cacheDir, "photo_${System.currentTimeMillis()}.jpg")
                file.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                repository.uploadMedia(file, "image")
                repository.listMedia().onSuccess { mediaItems = it }
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants.values.all { it }) {
            LocationSharingService.start(context)
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            scope.launch { captureAndUploadAudio(context, repository) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            takePictureLauncher.launch(null)
        }
    }

  LaunchedEffect(Unit) {
        app.liveClient.connect()

        repository.pairStatus()
            .onSuccess { status ->
                friend = status.friend
                if (status.status == "active") {
                    if (PermissionHelper.hasLocationPermission(context)) {
                        LocationSharingService.start(context)
                    } else {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            )
                        )
                    }
                }
            }
            .onFailure { error = it.message }

        repository.friendTelemetry().onSuccess { telemetry = it }
        repository.listNotifications().onSuccess { notifications = it }
        repository.listMedia().onSuccess { mediaItems = it }
        loading = false
    }

    LaunchedEffect(Unit) {
        app.liveClient.events.collect { event ->
            when (event) {
                is LiveEvent.Telemetry -> {
                    telemetry = Telemetry(
                        latitude = event.latitude,
                        longitude = event.longitude,
                        batteryLevel = event.batteryLevel,
                        isCharging = event.isCharging,
                    )
                }
                is LiveEvent.Notification -> {
                    repository.listNotifications().onSuccess { notifications = it }
                }
                is LiveEvent.Media -> {
                    repository.listMedia().onSuccess { mediaItems = it }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Keep location service running in background
        }
    }

    if (showSettings) {
        SettingsSheet(
            repository = repository,
            onDismiss = { showSettings = false },
            onUnpaired = {
                LocationSharingService.stop(context)
                app.liveClient.disconnect()
                repository.logout()
            },
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(friend?.displayName ?: "Friend Monitor") },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Map") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Alerts") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Media") })
            }

            when (tabIndex) {
                0 -> MapTab(
                    friend = friend,
                    telemetry = telemetry,
                    loading = loading,
                    error = error,
                    onCall = {
                        val phone = friend?.phoneNumber
                        if (phone.isNullOrBlank()) {
                            error = "Friend has no phone number saved"
                        } else {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                            context.startActivity(intent)
                        }
                    },
                    onCaptureAudio = {
                        if (PermissionHelper.hasAudioPermission(context)) {
                            scope.launch { captureAndUploadAudio(context, repository) }
                        } else {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onCaptureImage = {
                        if (PermissionHelper.hasCameraPermission(context)) {
                            takePictureLauncher.launch(null)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onOpenNotificationSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        )
                    },
                )
                1 -> NotificationsTab(notifications)
                2 -> MediaTab(mediaItems, repository)
            }
        }
    }
}

@Composable
private fun MapTab(
    friend: User?,
    telemetry: Telemetry?,
    loading: Boolean,
    error: String?,
    onCall: () -> Unit,
    onCaptureAudio: () -> Unit,
    onCaptureImage: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (loading) {
            CircularProgressIndicator()
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.height(8.dp))
        }

        telemetry?.let { t ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("${friend?.displayName ?: "Friend"}'s status", style = MaterialTheme.typography.titleMedium)
                    Text("Battery: ${t.batteryLevel ?: "?"}% ${if (t.isCharging) "(charging)" else ""}")
                    Text("Last update: ${t.recordedAt ?: "now"}")
                    Text("Location: ${t.latitude}, ${t.longitude}")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            FriendMap(latitude = t.latitude, longitude = t.longitude, label = friend?.displayName ?: "Friend")
        } ?: run {
            Text("No location data yet. Ask your friend to enable location sharing.")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Button(onClick = onCall) {
                Icon(Icons.Default.Call, contentDescription = null)
                Text(" Call ${friend?.displayName ?: "Friend"}")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Button(onClick = onCaptureAudio) {
                Icon(Icons.Default.Mic, contentDescription = null)
                Text(" Record")
            }
            Button(onClick = onCaptureImage) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Text(" Photo")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = onOpenNotificationSettings, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Notifications, contentDescription = null)
            Text(" Enable Notification Access")
        }
    }
}

@Composable
private fun FriendMap(latitude: Double, longitude: Double, label: String) {
    val context = LocalContext.current
    Configuration.getInstance().userAgentValue = context.packageName

    AndroidView(
        factory = { ctx ->
            MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(15.0)
                val point = GeoPoint(latitude, longitude)
                controller.setCenter(point)
                val marker = Marker(this)
                marker.position = point
                marker.title = label
                overlays.add(marker)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp),
        update = { mapView ->
            val point = GeoPoint(latitude, longitude)
            mapView.controller.setCenter(point)
            mapView.overlays.clear()
            val marker = Marker(mapView)
            marker.position = point
            marker.title = label
            mapView.overlays.add(marker)
            mapView.invalidate()
        },
    )
}

@Composable
private fun NotificationsTab(notifications: List<DecryptedNotification>) {
    if (notifications.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("No notifications from friend yet")
        }
        return
    }

    LazyColumn(modifier = Modifier.padding(16.dp)) {
        items(notifications) { item ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(item.appName, style = MaterialTheme.typography.labelMedium)
                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                    Text(item.body, style = MaterialTheme.typography.bodyMedium)
                    Text(item.createdAt, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun MediaTab(mediaItems: List<MediaItem>, repository: Repository) {
  val scope = rememberCoroutineScope()

    if (mediaItems.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("No media from friend yet")
        }
        return
    }

    LazyColumn(modifier = Modifier.padding(16.dp)) {
        items(mediaItems) { item ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${item.mediaType.uppercase()} - ${item.createdAt}")
                    Button(
                        onClick = {
                            scope.launch {
                                val file = File(
                                    com.friendmonitor.app.MainActivity.appContext.cacheDir,
                                    "download_${item.id}",
                                )
                                repository.downloadMedia(item.id, file)
                            }
                        },
                    ) {
                        Text("Download")
                    }
                }
            }
        }
    }
}

private suspend fun captureAndUploadAudio(context: android.content.Context, repository: Repository) {
    val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
    val recorder = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        android.media.MediaRecorder(context)
    } else {
        android.media.MediaRecorder()
    }
    try {
        recorder.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
        recorder.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
        recorder.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
        recorder.setOutputFile(file.absolutePath)
        recorder.prepare()
        recorder.start()
        kotlinx.coroutines.delay(3000)
        recorder.stop()
        recorder.release()
        repository.uploadMedia(file, "audio")
    } catch (_: Exception) {
        try { recorder.release() } catch (_: Exception) { }
    }
}
