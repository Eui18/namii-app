package com.namii.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.namii.app.core.database.entities.ProductEntity

@Dao
abstract class ProductDao {

    @Query("SELECT * FROM products WHERE establishmentId = :establishmentId ORDER BY id")
    abstract suspend fun getByEstablishment(establishmentId: Int): List<ProductEntity>

    @Query("DELETE FROM products WHERE establishmentId = :establishmentId")
    abstract suspend fun deleteByEstablishment(establishmentId: Int)

    @Query("DELETE FROM products WHERE establishmentId NOT IN (SELECT id FROM establishments)")
    abstract suspend fun deleteOrphans()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAll(items: List<ProductEntity>)

    @Transaction
    open suspend fun replaceForEstablishment(establishmentId: Int, items: List<ProductEntity>) {
        deleteByEstablishment(establishmentId)
        upsertAll(items)
    }
}