package com.namii.app.core.notifications.di

import com.namii.app.core.notifications.data.DeviceTokenCleanupPreferences
import com.namii.app.core.notifications.data.NamiiNotificationManager
import com.namii.app.core.notifications.data.PendingNotificationNavigation
import com.namii.app.core.notifications.data.fcm.FcmPushTokenProvider
import com.namii.app.core.notifications.data.remote.DeviceTokenApiService
import com.namii.app.core.notifications.data.repositories.DeviceTokenRepositoryImpl
import com.namii.app.core.notifications.domain.repositories.DeviceTokenCleanupRepository
import com.namii.app.core.notifications.domain.repositories.DeviceTokenRepository
import com.namii.app.core.notifications.domain.repositories.LocalNotificationNotifier
import com.namii.app.core.notifications.domain.repositories.PendingNotificationRepository
import com.namii.app.core.notifications.domain.repositories.PushTokenProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationsModule {

    @Binds
    @Singleton
    abstract fun bindDeviceTokenRepository(
        impl: DeviceTokenRepositoryImpl
    ): DeviceTokenRepository

    @Binds
    @Singleton
    abstract fun bindPushTokenProvider(
        impl: FcmPushTokenProvider
    ): PushTokenProvider

    @Binds
    @Singleton
    abstract fun bindLocalNotificationNotifier(
        impl: NamiiNotificationManager
    ): LocalNotificationNotifier

    @Binds
    @Singleton
    abstract fun bindPendingNotificationRepository(
        impl: PendingNotificationNavigation
    ): PendingNotificationRepository

    @Binds
    @Singleton
    abstract fun bindDeviceTokenCleanupRepository(
        impl: DeviceTokenCleanupPreferences
    ): DeviceTokenCleanupRepository

    companion object {
        @Provides
        @Singleton
        fun provideDeviceTokenApiService(retrofit: Retrofit): DeviceTokenApiService {
            return retrofit.create(DeviceTokenApiService::class.java)
        }
    }
}
