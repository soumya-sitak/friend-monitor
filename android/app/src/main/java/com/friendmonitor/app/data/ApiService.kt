package com.friendmonitor.app.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<AuthResponse>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<AuthResponse>

    @GET("auth/me")
    suspend fun me(@Header("Authorization") token: String): Response<Map<String, User>>

    @POST("pairs/invite")
    suspend fun createInvite(@Header("Authorization") token: String): Response<InviteResponse>

    @POST("pairs/join")
    suspend fun joinPair(
        @Header("Authorization") token: String,
        @Body body: JoinRequest,
    ): Response<JoinResponse>

    @POST("pairs/accept")
    suspend fun acceptPair(
        @Header("Authorization") token: String,
        @Body body: AcceptRequest,
    ): Response<AcceptResponse>

    @GET("pairs/status")
    suspend fun pairStatus(@Header("Authorization") token: String): Response<PairStatusResponse>

    @POST("pairs/unpair")
    suspend fun unpair(@Header("Authorization") token: String): Response<Map<String, String>>

    @POST("telemetry/location")
    suspend fun uploadTelemetry(
        @Header("Authorization") token: String,
        @Body body: TelemetryUploadRequest,
    ): Response<TelemetryUploadResponse>

    @GET("telemetry/friend")
    suspend fun friendTelemetry(@Header("Authorization") token: String): Response<TelemetryResponse>

    @POST("notifications")
    suspend fun uploadNotification(
        @Header("Authorization") token: String,
        @Body body: NotificationUploadRequest,
    ): Response<Map<String, NotificationItem>>

    @GET("notifications")
    suspend fun listNotifications(
        @Header("Authorization") token: String,
        @Query("limit") limit: Int = 50,
    ): Response<NotificationsResponse>

    @GET("media")
    suspend fun listMedia(
        @Header("Authorization") token: String,
        @Query("limit") limit: Int = 50,
    ): Response<MediaListResponse>

    @GET("media/{id}")
    suspend fun downloadMedia(
        @Header("Authorization") token: String,
        @Path("id") id: String,
    ): Response<okhttp3.ResponseBody>
}
