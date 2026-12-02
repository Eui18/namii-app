package com.namii.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.namii.app.core.database.dao.EstablishmentDao
import com.namii.app.core.database.dao.ProductDao
import com.namii.app.core.database.entities.EstablishmentEntity
import com.namii.app.core.database.entities.ProductEntity

@Database(
    entities = [EstablishmentEntity::class, ProductEntity::class],
    version = 2,
    exportSchema = true
)
abstract class NamiiDatabase : RoomDatabase() {
    abstract fun establishmentDao(): EstablishmentDao
    abstract fun productDao(): ProductDao

    companion object {
        // v2: marca de tiempo para expirar registros de caché obsoletos.
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE establishments ADD COLUMN cachedAt INTEGER NOT NULL DEFAULT 0"
                )
            }
        }
    }
}
