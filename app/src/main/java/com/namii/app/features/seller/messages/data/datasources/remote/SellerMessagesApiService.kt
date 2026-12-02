package com.namii.app.features.seller.messages.data.datasources.remote

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

@Serializable
data class ReceivedContactMessageDto(
    val id: Int,
    val name: String,
    val email: String,
    val message: String,
    val createdAt: String = ""
)

@Serializable
data class ReceivedMessagesPageDto(
    val items: List<ReceivedContactMessageDto> = emptyList(),
    val page: Int = 1,
    val pageSize: Int = 20,
    val total: Int = 0,
    val hasMore: Boolean = false
)

interface SellerMessagesApiService {

    @GET("establishments/my-establishment/contact-messages")
    suspend fun getMessages(
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int
    ): ReceivedMessagesPageDto
}