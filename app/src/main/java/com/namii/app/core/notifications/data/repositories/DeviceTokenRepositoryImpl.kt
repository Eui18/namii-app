package com.namii.app.core.notifications.data.repositories

import com.namii.app.core.network.ApiErrorParser
import com.namii.app.core.notifications.data.remote.DeviceTokenApiService
import com.namii.app.core.notifications.data.remote.RegisterDeviceTokenRequestDto
import com.namii.app.core.notifications.data.remote.UnregisterDeviceTokenRequestDto
import com.namii.app.core.notifications.domain.repositories.DeviceTokenRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class DeviceTokenRepositoryImpl @Inject constructor(
    private val apiService: DeviceTokenApiService,
    private val errorParser: ApiErrorParser
) : DeviceTokenRepository {

    override suspend fun registerToken(token: String, platform: String): Result<Unit> {
        return try {
            apiService.register(RegisterDeviceTokenRequestDto(token = token, platform = platform))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }

    override suspend fun unregisterToken(jwtToken: String, fcmToken: String): Result<Unit> {
        return try {
            apiService.unregister(
                authorization = "Bearer $jwtToken",
                body = UnregisterDeviceTokenRequestDto(token = fcmToken)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }
}
