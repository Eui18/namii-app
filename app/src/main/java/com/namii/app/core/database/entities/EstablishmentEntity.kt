package com.namii.app.core.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "establishments")
data class EstablishmentEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val category: String,
    val description: String?,
    val phone: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val coverPhotoUrl: String?,
    val isOpen: Boolean,
    val averageRating: Double,
    val ratingCount: Int,
    val businessHours: String,
    @ColumnInfo(defaultValue = "0") val cachedAt: Long = 0L
)