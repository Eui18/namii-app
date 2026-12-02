package com.namii.app.features.client.establishments.data.mapper

import com.namii.app.core.database.entities.EstablishmentEntity
import com.namii.app.core.database.entities.ProductEntity
import com.namii.app.features.client.establishments.domain.entities.BusinessHour
import com.namii.app.features.client.establishments.domain.entities.Establishment
import com.namii.app.features.client.establishments.domain.entities.EstablishmentCategory
import com.namii.app.features.client.products.domain.entities.Product
import com.namii.app.features.client.products.domain.entities.ProductCategory

private const val ENTRY_SEPARATOR = ";"
private const val FIELD_SEPARATOR = "|"

fun Establishment.toEntity(cachedAt: Long = System.currentTimeMillis()): EstablishmentEntity {
    return EstablishmentEntity(
        id = id,
        name = name,
        category = category.apiKey,
        description = description,
        phone = phone,
        address = address,
        latitude = latitude,
        longitude = longitude,
        coverPhotoUrl = coverPhotoUrl,
        isOpen = isOpen,
        averageRating = averageRating,
        ratingCount = ratingCount,
        businessHours = encodeHours(businessHours),
        cachedAt = cachedAt
    )
}

fun EstablishmentEntity.toEstablishment(): Establishment {
    return Establishment(
        id = id,
        name = name,
        category = EstablishmentCategory.fromRaw(category),
        description = description,
        phone = phone,
        address = address,
        latitude = latitude,
        longitude = longitude,
        coverPhotoUrl = coverPhotoUrl,
        isOpen = isOpen,
        averageRating = averageRating,
        ratingCount = ratingCount,
        isFavorite = false,
        userRating = null,
        businessHours = decodeHours(businessHours)
    )
}

fun Product.toEntity(): ProductEntity {
    return ProductEntity(
        id = id,
        establishmentId = establishmentId,
        name = name,
        description = description,
        price = price,
        category = category.apiKey,
        isAvailable = isAvailable,
        photoUrl = photoUrl
    )
}

fun ProductEntity.toProduct(): Product {
    return Product(
        id = id,
        establishmentId = establishmentId,
        name = name,
        description = description,
        price = price,
        category = ProductCategory.fromRaw(category),
        isAvailable = isAvailable,
        photoUrl = photoUrl
    )
}

private fun encodeHours(hours: List<BusinessHour>): String {
    return hours.joinToString(ENTRY_SEPARATOR) { hour ->
        listOf(
            hour.dayOfWeek.toString(),
            if (hour.isClosed) "1" else "0",
            hour.opensAt.orEmpty(),
            hour.closesAt.orEmpty()
        ).joinToString(FIELD_SEPARATOR)
    }
}

private fun decodeHours(raw: String): List<BusinessHour> {
    if (raw.isBlank()) return emptyList()
    return raw.split(ENTRY_SEPARATOR).mapNotNull { entry ->
        val fields = entry.split(FIELD_SEPARATOR)
        if (fields.size != 4) return@mapNotNull null
        val day = fields[0].toIntOrNull() ?: return@mapNotNull null
        BusinessHour(
            dayOfWeek = day,
            isClosed = fields[1] == "1",
            opensAt = fields[2].ifBlank { null },
            closesAt = fields[3].ifBlank { null }
        )
    }
}