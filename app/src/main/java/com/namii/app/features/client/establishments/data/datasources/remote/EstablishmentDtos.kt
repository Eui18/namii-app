package com.namii.app.features.client.establishments.data.datasources.remote

import kotlinx.serialization.Serializable

@Serializable
data class BusinessHourDto(
    val dayOfWeek: Int,
    val isClosed: Boolean = false,
    val opensAt: String? = null,
    val closesAt: String? = null
)

@Serializable
data class MatchedProductDto(
    val id: Int,
    val name: String,
    val photoUrl: String? = null,
    val price: Double? = null
)

@Serializable
data class ProductDto(
    val id: Int,
    val establishmentId: Int = 0,
    val name: String,
    val description: String? = null,
    val price: Double = 0.0,
    val category: String = "",
    val isAvailable: Boolean = true,
    val photoUrl: String = ""
)

@Serializable
data class EstablishmentDto(
    val id: Int,
    val name: String,
    val category: String,
    val description: String? = null,
    val phone: String? = "",
    val address: String? = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val coverPhotoUrl: String? = null,
    val isOpen: Boolean = false,
    val averageRating: Double = 0.0,
    val ratingCount: Int = 0,
    val isFavorite: Boolean = false,
    val userRating: Int? = null,
    val businessHours: List<BusinessHourDto>? = null,
    val matchedProducts: List<MatchedProductDto>? = null
)

@Serializable
data class EstablishmentDetailDto(
    val id: Int,
    val name: String,
    val category: String,
    val description: String? = null,
    val phone: String? = "",
    val address: String? = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val coverPhotoUrl: String? = null,
    val isOpen: Boolean = false,
    val averageRating: Double = 0.0,
    val ratingCount: Int = 0,
    val isFavorite: Boolean = false,
    val userRating: Int? = null,
    val businessHours: List<BusinessHourDto>? = null,
    val products: List<ProductDto>? = null
)