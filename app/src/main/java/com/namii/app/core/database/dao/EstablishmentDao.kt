package com.namii.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.namii.app.core.database.entities.EstablishmentEntity

@Dao
abstract class EstablishmentDao {

    @Query("SELECT * FROM establishments")
    abstract suspend fun getAll(): List<EstablishmentEntity>

    @Query("SELECT * FROM establishments WHERE id = :id")
    abstract suspend fun getById(id: Int): EstablishmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAll(items: List<EstablishmentEntity>)

    @Query("DELETE FROM establishments")
    abstract suspend fun clear()

    @Query("DELETE FROM establishments WHERE cachedAt < :minCachedAt")
    abstract suspend fun deleteCachedBefore(minCachedAt: Long)

    @Transaction
    open suspend fun replaceAll(items: List<EstablishmentEntity>) {
        clear()
        upsertAll(items)
    }
}
