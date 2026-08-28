package com.friendmonitor.app.data

import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class Repository(private val sessionManager: SessionManager) {
    private val api = ApiClient.api

    private suspend fun token(): String? = sessionManager.getToken()

    suspend fun register(
        email: String,
        password: String,
        displayName: String,
        phoneNumber: String?,
    ): Result<User> = runCatching {
        val response = api.register(RegisterRequest(email, password, displayName, phoneNumber))
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Registration failed")
        val body = response.body()!!
        sessionManager.saveSession(body.token, body.user)
        body.user
    }

    suspend fun login(email: String, password: String): Result<User> = runCatching {
        val response = api.login(LoginRequest(email, password))
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Login failed")
        val body = response.body()!!
        sessionManager.saveSession(body.token, body.user)
        body.user
    }

    suspend fun pairStatus(): Result<PairStatusResponse> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val response = api.pairStatus(ApiClient.authHeader(t))
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Failed to get pair status")
        val body = response.body()!!
        if (body.encryptionKey != null) {
            sessionManager.saveEncryptionKey(body.encryptionKey)
        }
        body
    }

    suspend fun createInvite(): Result<InviteResponse> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val response = api.createInvite(ApiClient.authHeader(t))
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Failed to create invite")
        response.body()!!
    }

    suspend fun joinPair(inviteCode: String): Result<JoinResponse> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val response = api.joinPair(ApiClient.authHeader(t), JoinRequest(inviteCode))
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Failed to join pair")
        response.body()!!
    }

    suspend fun acceptPair(pairId: String): Result<AcceptResponse> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val encryptionKey = E2ECrypto.generateKey()
        val response = api.acceptPair(ApiClient.authHeader(t), AcceptRequest(pairId, encryptionKey))
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Failed to accept pair")
        val body = response.body()!!
        sessionManager.saveEncryptionKey(body.encryptionKey)
        body
    }

    suspend fun unpair(): Result<String> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val response = api.unpair(ApiClient.authHeader(t))
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Failed to unpair")
        response.body()?.get("message") ?: "Unpaired"
    }

    suspend fun uploadTelemetry(
        latitude: Double,
        longitude: Double,
        batteryLevel: Int,
        isCharging: Boolean,
    ): Result<Telemetry> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val response = api.uploadTelemetry(
            ApiClient.authHeader(t),
            TelemetryUploadRequest(latitude, longitude, batteryLevel, isCharging),
        )
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Telemetry upload failed")
        response.body()!!.telemetry
    }

    suspend fun friendTelemetry(): Result<Telemetry?> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val response = api.friendTelemetry(ApiClient.authHeader(t))
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Failed to fetch telemetry")
        response.body()!!.telemetry
    }

    suspend fun uploadNotification(appName: String, title: String, body: String): Result<Unit> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val key = sessionManager.getEncryptionKey() ?: throw ApiException("No encryption key")
        val plaintext = """{"app":"$appName","title":"$title","body":"$body"}"""
        val encrypted = E2ECrypto.encrypt(plaintext, key)
        val response = api.uploadNotification(
            ApiClient.authHeader(t),
            NotificationUploadRequest(encrypted),
        )
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Notification upload failed")
    }

    suspend fun listNotifications(): Result<List<DecryptedNotification>> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val key = sessionManager.getEncryptionKey() ?: throw ApiException("No encryption key")
        val response = api.listNotifications(ApiClient.authHeader(t))
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Failed to list notifications")
        response.body()!!.notifications.map { item ->
            val decrypted = E2ECrypto.decrypt(item.encryptedPayload, key)
            val parts = parseNotificationJson(decrypted)
            DecryptedNotification(
                id = item.id,
                appName = parts["app"] ?: "Unknown",
                title = parts["title"] ?: "",
                body = parts["body"] ?: "",
                createdAt = item.createdAt,
            )
        }
    }

    suspend fun listMedia(): Result<List<MediaItem>> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val response = api.listMedia(ApiClient.authHeader(t))
        if (!response.isSuccessful) throw ApiException(response.errorBody()?.string() ?: "Failed to list media")
        response.body()!!.media
    }

    suspend fun uploadMedia(file: File, mediaType: String): Result<MediaItem> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val contentType = if (mediaType == "image") "image/jpeg" else "audio/m4a"
        val requestFile = file.asRequestBody(contentType.toMediaType())
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("mediaType", mediaType)
            .addFormDataPart("file", file.name, requestFile)
            .build()

        val request = okhttp3.Request.Builder()
            .url(com.friendmonitor.app.BuildConfig.API_BASE_URL + "/media")
            .header("Authorization", ApiClient.authHeader(t))
            .post(body)
            .build()

        val client = okhttp3.OkHttpClient()
        val response = client.newCall(request).execute()
        if (!response.isSuccessful) throw ApiException(response.body?.string() ?: "Media upload failed")
        val gson = Gson()
        val parsed = gson.fromJson(response.body?.string(), MediaUploadResponse::class.java)
        parsed.media
    }

    suspend fun downloadMedia(id: String, dest: File): Result<File> = runCatching {
        val t = token() ?: throw ApiException("Not logged in")
        val response = api.downloadMedia(ApiClient.authHeader(t), id)
        if (!response.isSuccessful) throw ApiException("Download failed")
        val bytes = response.body()!!.bytes()
        dest.writeBytes(bytes)
        dest
    }

    suspend fun logout() {
        sessionManager.clear()
    }

    private fun parseNotificationJson(json: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val regex = """"(\w+)":"((?:\\.|[^"\\])*)"""".toRegex()
        regex.findAll(json).forEach { match ->
            result[match.groupValues[1]] = match.groupValues[2]
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
        }
        return result
    }
}

data class DecryptedNotification(
    val id: String,
    val appName: String,
    val title: String,
    val body: String,
    val createdAt: String,
)

class ApiException(message: String) : Exception(message)
