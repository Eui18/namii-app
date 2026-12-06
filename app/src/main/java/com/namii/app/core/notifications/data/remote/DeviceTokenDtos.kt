package com.namii.app.core.notifications.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class RegisterDeviceTokenRequestDto(
    val token: String,
    val platform: String = "ANDROID"
)

@Serializable
data class UnregisterDeviceTokenRequestDto(
    val token: String
)

@Serializable
data class DeviceTokenResponseDto(
    val message: String = ""
)
