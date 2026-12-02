package com.namii.app.core.database.datasource

import com.namii.app.core.database.dao.EstablishmentDao
import com.namii.app.core.database.entities.EstablishmentEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EstablishmentLocalDataSourceImpl @Inject constructor(
    private val dao: EstablishmentDao
) : EstablishmentLocalDataSource {

    override suspend fun getAll(): List<EstablishmentEntity> = dao.getAll()

    override suspend fun getById(id: Int): EstablishmentEntity? = dao.getById(id)

    override suspend fun upsertAll(items: List<EstablishmentEntity>) = dao.upsertAll(items)

    override suspend fun replaceAll(items: List<EstablishmentEntity>) = dao.replaceAll(items)

    override suspend fun deleteCachedBefore(minCachedAt: Long) = dao.deleteCachedBefore(minCachedAt)

    override suspend fun clear() = dao.clear()
}