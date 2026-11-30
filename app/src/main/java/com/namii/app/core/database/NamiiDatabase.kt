package com.namii.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.namii.app.core.database.dao.EstablishmentDao
import com.namii.app.core.database.dao.ProductDao
import com.namii.app.core.database.entities.EstablishmentEntity
import com.namii.app.core.database.entities.ProductEntity

@Database(
    entities = [EstablishmentEntity::class, ProductEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NamiiDatabase : RoomDatabase() {
    abstract fun establishmentDao(): EstablishmentDao
    abstract fun productDao(): ProductDao
}