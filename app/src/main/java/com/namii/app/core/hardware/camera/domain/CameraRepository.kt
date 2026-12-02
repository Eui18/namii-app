package com.namii.app.core.hardware.camera.domain

import com.namii.app.core.hardware.camera.domain.model.CameraCapture

interface CameraRepository {
    fun isCameraAvailable(): Boolean
    fun hasCameraPermission(): Boolean
    fun createCapture(): Result<CameraCapture>
    fun isValidCapture(filePath: String): Boolean
    suspend fun importFromGallery(uriString: String): Result<String>
    fun discard(filePath: String)
}