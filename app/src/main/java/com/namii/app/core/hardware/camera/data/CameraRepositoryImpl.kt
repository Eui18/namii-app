package com.namii.app.core.hardware.camera.data

import android.net.Uri
import com.namii.app.core.hardware.camera.domain.CameraRepository
import com.namii.app.core.hardware.camera.domain.model.CameraCapture
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class CameraRepositoryImpl @Inject constructor(
    private val dataSource: CameraDataSource
) : CameraRepository {

    override fun isCameraAvailable(): Boolean = dataSource.isCameraAvailable()

    override fun hasCameraPermission(): Boolean = dataSource.hasCameraPermission()

    override fun createCapture(): Result<CameraCapture> {
        return try {
            val file = dataSource.createCaptureFile()
            Result.success(
                CameraCapture(
                    filePath = file.absolutePath,
                    uriString = dataSource.uriFor(file).toString()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun isValidCapture(filePath: String): Boolean = dataSource.isNonEmptyFile(filePath)

    override suspend fun importFromGallery(uriString: String): Result<String> {
        return try {
            Result.success(dataSource.copyToCache(Uri.parse(uriString)).absolutePath)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun discard(filePath: String) = dataSource.delete(filePath)
}