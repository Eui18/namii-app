package com.namii.app.core.hardware.actuator.di

import com.namii.app.core.hardware.actuator.data.ActuatorRepositoryImpl
import com.namii.app.core.hardware.actuator.domain.ActuatorRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ActuatorModule {

    @Binds
    @Singleton
    abstract fun bindActuatorRepository(impl: ActuatorRepositoryImpl): ActuatorRepository
}