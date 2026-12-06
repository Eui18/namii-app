package com.namii.app.core.notifications.data.remote

import retrofit2.http.Body
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.PUT

interface DeviceTokenApiService {

    @PUT("devices/token")
    suspend fun register(@Body body: RegisterDeviceTokenRequestDto): DeviceTokenResponseDto

    @HTTP(method = "DELETE", path = "devices/token", hasBody = true)
    suspend fun unregister(
        @Header("Authorization") authorization: String,
        @Body body: UnregisterDeviceTokenRequestDto
    ): DeviceTokenResponseDto
}
