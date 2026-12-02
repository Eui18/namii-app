package com.namii.app.features.client.contact.di

import com.namii.app.features.client.contact.data.datasources.remote.ContactApiService
import com.namii.app.features.client.contact.data.repositories.ContactRepositoryImpl
import com.namii.app.features.client.contact.domain.repositories.ContactRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ContactModule {

    @Binds
    @Singleton
    abstract fun bindContactRepository(impl: ContactRepositoryImpl): ContactRepository

    companion object {
        @Provides
        @Singleton
        fun provideContactApiService(retrofit: Retrofit): ContactApiService {
            return retrofit.create(ContactApiService::class.java)
        }
    }
}