package com.friendmonitor.app.data

import com.google.gson.annotations.SerializedName

data class User(
    val id: String,
    val email: String,
    @SerializedName("display_name") val displayName: String,
    @SerializedName("phone_number") val phoneNumber: String? = null,
)

data class AuthResponse(
    val token: String,
    val user: User,
)

data class PairStatusResponse(
    val status: String,
    @SerializedName("pairId") val pairId: String? = null,
    @SerializedName("inviteCode") val inviteCode: String? = null,
    @SerializedName("encryptionKey") val encryptionKey: String? = null,
    val friend: User? = null,
)

data class InviteResponse(
    @SerializedName("inviteCode") val inviteCode: String,
    @SerializedName("pairId") val pairId: String,
)

data class JoinResponse(
    @SerializedName("pairId") val pairId: String,
    val status: String,
    @SerializedName("inviterName") val inviterName: String? = null,
    val message: String? = null,
)

data class AcceptResponse(
    val status: String,
    @SerializedName("encryptionKey") val encryptionKey: String,
    val friend: User,
)

data class Telemetry(
    val latitude: Double,
    val longitude: Double,
    @SerializedName("battery_level") val batteryLevel: Int? = null,
    @SerializedName("is_charging") val isCharging: Boolean = false,
    @SerializedName("recorded_at") val recordedAt: String? = null,
)

data class TelemetryResponse(
    val telemetry: Telemetry?,
)

data class TelemetryUploadResponse(
    val telemetry: Telemetry,
)

data class NotificationItem(
    val id: String,
    @SerializedName("encrypted_payload") val encryptedPayload: String,
    @SerializedName("created_at") val createdAt: String,
)

data class NotificationsResponse(
    val notifications: List<NotificationItem>,
)

data class MediaItem(
    val id: String,
    @SerializedName("media_type") val mediaType: String,
    @SerializedName("storage_key") val storageKey: String,
    @SerializedName("encrypted_metadata") val encryptedMetadata: String? = null,
    @SerializedName("created_at") val createdAt: String,
)

data class MediaListResponse(
    val media: List<MediaItem>,
)

data class MediaUploadResponse(
    val media: MediaItem,
)

data class RegisterRequest(
    val email: String,
    val password: String,
    @SerializedName("displayName") val displayName: String,
    @SerializedName("phoneNumber") val phoneNumber: String? = null,
)

data class LoginRequest(
    val email: String,
    val password: String,
)

data class JoinRequest(
    @SerializedName("inviteCode") val inviteCode: String,
)

data class AcceptRequest(
    @SerializedName("pairId") val pairId: String,
    @SerializedName("encryptionKey") val encryptionKey: String? = null,
)

data class TelemetryUploadRequest(
    val latitude: Double,
    val longitude: Double,
    @SerializedName("batteryLevel") val batteryLevel: Int? = null,
    @SerializedName("isCharging") val isCharging: Boolean = false,
)

data class NotificationUploadRequest(
    @SerializedName("encryptedPayload") val encryptedPayload: String,
)
