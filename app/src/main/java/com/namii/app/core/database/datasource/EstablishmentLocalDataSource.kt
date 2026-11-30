package com.namii.app.core.database.datasource

import com.namii.app.core.database.entities.EstablishmentEntity

interface EstablishmentLocalDataSource {
    suspend fun getAll(): List<EstablishmentEntity>
    suspend fun getById(id: Int): EstablishmentEntity?
    suspend fun upsertAll(items: List<EstablishmentEntity>)
    suspend fun clear()
}