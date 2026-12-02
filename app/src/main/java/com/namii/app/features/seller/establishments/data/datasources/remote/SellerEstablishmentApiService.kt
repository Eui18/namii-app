package com.namii.app.features.seller.establishments.data.datasources.remote

import com.namii.app.features.client.establishments.data.datasources.remote.BusinessHourDto
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part

@Serializable
data class SellerBusinessHourRequestDto(
    val dayOfWeek: Int,
    val isClosed: Boolean,
    val opensAt: String?,
    val closesAt: String?
)

@Serializable
data class CreateSellerEstablishmentRequestDto(
    val name: String,
    val category: String,
    val description: String?,
    val phone: String,
    val address: String,
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class UpdateSellerEstablishmentRequestDto(
    val name: String,
    val category: String,
    val description: String?,
    val phone: String,
    val address: String,
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class SellerEstablishmentDto(
    val id: Int,
    val ownerId: Int = 0,
    val name: String,
    val category: String,
    val description: String? = null,
    val phone: String? = "",
    val address: String? = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val coverPhotoUrl: String? = null,
    val isOpen: Boolean = false,
    val manualStatus: String? = null,
    val isManuallyOverridden: Boolean? = null,
    val businessHours: List<BusinessHourDto>? = null,
    val averageRating: Double = 0.0,
    val ratingCount: Int = 0
)

interface SellerEstablishmentApiService {

    @GET("establishments/my-establishment")
    suspend fun getMyEstablishment(): SellerEstablishmentDto

    @POST("establishments")
    suspend fun createEstablishment(
        @Body body: CreateSellerEstablishmentRequestDto
    ): SellerEstablishmentDto

    @PUT("establishments/my-establishment")
    suspend fun updateEstablishment(
        @Body body: UpdateSellerEstablishmentRequestDto
    ): SellerEstablishmentDto

    @Multipart
    @PUT("establishments/my-establishment/cover-photo")
    suspend fun uploadCoverPhoto(
        @Part photo: MultipartBody.Part
    ): SellerEstablishmentDto

    @DELETE("establishments/my-establishment/cover-photo")
    suspend fun removeCoverPhoto(): SellerEstablishmentDto

    @PUT("establishments/my-establishment/hours")
    suspend fun setMyEstablishmentHours(
        @Body hours: List<SellerBusinessHourRequestDto>
    ): List<BusinessHourDto>
}