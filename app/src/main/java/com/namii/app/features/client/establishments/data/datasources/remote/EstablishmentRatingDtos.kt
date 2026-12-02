package com.namii.app.features.client.establishments.data.datasources.remote

import kotlinx.serialization.Serializable

@Serializable
data class RatingSummaryResponseDto(
    val rating: Double? = null,
    val ratingCount: Int = 0
)

@Serializable
data class MyRatingResponseDto(
    val stars: Int? = null
)