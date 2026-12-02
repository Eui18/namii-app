package com.namii.app.features.seller.messages.di

import com.namii.app.features.seller.messages.data.datasources.remote.SellerMessagesApiService
import com.namii.app.features.seller.messages.data.repositories.SellerMessagesRepositoryImpl
import com.namii.app.features.seller.messages.domain.repositories.SellerMessagesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SellerMessagesModule {

    @Binds
    @Singleton
    abstract fun bindSellerMessagesRepository(
        impl: SellerMessagesRepositoryImpl
    ): SellerMessagesRepository

    companion object {
        @Provides
        @Singleton
        fun provideSellerMessagesApiService(retrofit: Retrofit): SellerMessagesApiService {
            return retrofit.create(SellerMessagesApiService::class.java)
        }
    }
}