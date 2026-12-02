package com.namii.app.features.auth.data.datasources.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String
)

@Serializable
data class RegisterRequestDto(
    val name: String,
    val email: String,
    val password: String,
    val confirmPassword: String
)

@Serializable
data class UserResponseDto(
    val id: Int,
    val name: String,
    val email: String,
    val role: String
)

@Serializable
data class AuthResponseDto(
    val token: String,
    val user: UserResponseDto
)

interface AuthApiService {
    @POST("auth/client/login")
    suspend fun loginClient(@Body request: LoginRequestDto): AuthResponseDto

    @POST("auth/client/register")
    suspend fun registerClient(@Body request: RegisterRequestDto): AuthResponseDto

    @POST("auth/seller/login")
    suspend fun loginSeller(@Body request: LoginRequestDto): AuthResponseDto

    @POST("auth/seller/register")
    suspend fun registerSeller(@Body request: RegisterRequestDto): AuthResponseDto
}