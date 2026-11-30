package com.namii.app.features.client.ratings.data.datasources.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.PUT
import retrofit2.http.Path

@Serializable
data class RateRequestDto(
    val stars: Int
)

@Serializable
data class RatingSummaryDto(
    val rating: Double? = null,
    val ratingCount: Int = 0
)

interface RatingsApiService {
    @PUT("establishments/{establishmentId}/rating")
    suspend fun rateEstablishment(
        @Path("establishmentId") establishmentId: Int,
        @Body body: RateRequestDto
    ): RatingSummaryDto
}