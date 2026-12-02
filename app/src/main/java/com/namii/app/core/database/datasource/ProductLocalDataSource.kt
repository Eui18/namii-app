package com.namii.app.core.database.datasource

import com.namii.app.core.database.entities.ProductEntity

interface ProductLocalDataSource {
    suspend fun getByEstablishment(establishmentId: Int): List<ProductEntity>
    suspend fun deleteByEstablishment(establishmentId: Int)
    suspend fun deleteOrphans()
    suspend fun replaceForEstablishment(establishmentId: Int, items: List<ProductEntity>)
}