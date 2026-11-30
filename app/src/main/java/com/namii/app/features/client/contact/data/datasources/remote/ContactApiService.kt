package com.namii.app.features.client.contact.data.datasources.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
data class ContactMessageRequestDto(
    val name: String,
    val email: String,
    val message: String
)

@Serializable
data class ContactMessageResponseDto(
    val message: String = "",
    val id: Int = 0,
    val establishmentId: Int = 0,
    val createdAt: String = ""
)

interface ContactApiService {

    @POST("establishments/{establishmentId}/contact-messages")
    suspend fun sendMessage(
        @Path("establishmentId") establishmentId: Int,
        @Body body: ContactMessageRequestDto
    ): ContactMessageResponseDto
}