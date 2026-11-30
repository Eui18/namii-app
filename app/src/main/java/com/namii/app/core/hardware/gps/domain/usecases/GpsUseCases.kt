package com.namii.app.core.hardware.gps.domain.usecases

import com.namii.app.core.hardware.gps.domain.GpsRepository
import com.namii.app.core.hardware.gps.domain.model.LocationModel
import javax.inject.Inject

class HasLocationPermissionUseCase @Inject constructor(
    private val repository: GpsRepository
) {
    operator fun invoke(): Boolean = repository.hasLocationPermission()
}

class GetCurrentLocationUseCase @Inject constructor(
    private val repository: GpsRepository
) {
    suspend operator fun invoke(): Result<LocationModel> = repository.getSingleLocation()
}