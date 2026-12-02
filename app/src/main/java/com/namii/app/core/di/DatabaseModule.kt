package com.namii.app.core.di

import android.content.Context
import androidx.room.Room
import com.namii.app.core.database.NamiiDatabase
import com.namii.app.core.database.dao.EstablishmentDao
import com.namii.app.core.database.dao.ProductDao
import com.namii.app.core.database.datasource.EstablishmentLocalDataSource
import com.namii.app.core.database.datasource.EstablishmentLocalDataSourceImpl
import com.namii.app.core.database.datasource.ProductLocalDataSource
import com.namii.app.core.database.datasource.ProductLocalDataSourceImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NamiiDatabase {
        return Room.databaseBuilder(
            context,
            NamiiDatabase::class.java,
            "namii.db"
        )
            .addMigrations(NamiiDatabase.MIGRATION_1_2)
            .build()
    }

    @Provides
    fun provideEstablishmentDao(database: NamiiDatabase): EstablishmentDao {
        return database.establishmentDao()
    }

    @Provides
    fun provideProductDao(database: NamiiDatabase): ProductDao {
        return database.productDao()
    }

    @Provides
    @Singleton
    fun provideEstablishmentLocalDataSource(
        establishmentDao: EstablishmentDao
    ): EstablishmentLocalDataSource {
        return EstablishmentLocalDataSourceImpl(establishmentDao)
    }

    @Provides
    @Singleton
    fun provideProductLocalDataSource(
        productDao: ProductDao
    ): ProductLocalDataSource {
        return ProductLocalDataSourceImpl(productDao)
    }
}