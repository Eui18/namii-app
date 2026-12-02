package com.namii.app.core.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "products",
    indices = [Index(value = ["establishmentId"])]
)
data class ProductEntity(
    @PrimaryKey val id: Int,
    val establishmentId: Int,
    val name: String,
    val description: String?,
    val price: Double,
    val category: String,
    val isAvailable: Boolean,
    val photoUrl: String
)