package com.namii.app.core.hardware.gps.data

import com.namii.app.core.hardware.gps.domain.GpsRepository
import com.namii.app.core.hardware.gps.domain.model.LocationModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import javax.inject.Inject

class GpsRepositoryImpl @Inject constructor(
    private val dataSource: GpsDataSource
) : GpsRepository {

    override fun hasGpsFeature(): Boolean = dataSource.hasGpsFeature()

    override fun hasLocationPermission(): Boolean = dataSource.hasLocationPermission()

    override fun getLocationStream(intervalMs: Long): Flow<LocationModel> {
        return dataSource.getLocationStream(intervalMs).map { it.toLocationModel() }
    }

    override suspend fun getSingleLocation(): Result<LocationModel> {
        return try {
            Result.success(
                withTimeout(LOCATION_TIMEOUT_MS) {
                    getLocationStream(LOCATION_INTERVAL_MS).first()
                }
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(
                IllegalStateException(
                    "No se pudo obtener tu ubicación a tiempo. Verifica que el GPS esté activo"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private companion object {
        const val LOCATION_TIMEOUT_MS = 10_000L
        const val LOCATION_INTERVAL_MS = 1_000L
    }
}