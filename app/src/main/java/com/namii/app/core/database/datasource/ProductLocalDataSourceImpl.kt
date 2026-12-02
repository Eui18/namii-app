package com.namii.app.core.database.datasource

import com.namii.app.core.database.dao.ProductDao
import com.namii.app.core.database.entities.ProductEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductLocalDataSourceImpl @Inject constructor(
    private val dao: ProductDao
) : ProductLocalDataSource {

    override suspend fun getByEstablishment(establishmentId: Int): List<ProductEntity> =
        dao.getByEstablishment(establishmentId)

    override suspend fun deleteByEstablishment(establishmentId: Int) =
        dao.deleteByEstablishment(establishmentId)

    override suspend fun deleteOrphans() = dao.deleteOrphans()

    override suspend fun replaceForEstablishment(
        establishmentId: Int,
        items: List<ProductEntity>
    ) = dao.replaceForEstablishment(establishmentId, items)
}
