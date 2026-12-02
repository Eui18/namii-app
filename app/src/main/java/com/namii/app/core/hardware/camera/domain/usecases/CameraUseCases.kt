package com.namii.app.core.hardware.camera.domain.usecases

import com.namii.app.core.hardware.camera.domain.CameraRepository
import com.namii.app.core.hardware.camera.domain.model.CameraCapture
import javax.inject.Inject

class IsCameraAvailableUseCase @Inject constructor(
    private val repository: CameraRepository
) {
    operator fun invoke(): Boolean = repository.isCameraAvailable()
}

class HasCameraPermissionUseCase @Inject constructor(
    private val repository: CameraRepository
) {
    operator fun invoke(): Boolean = repository.hasCameraPermission()
}

class PrepareCameraCaptureUseCase @Inject constructor(
    private val repository: CameraRepository
) {
    operator fun invoke(): Result<CameraCapture> = repository.createCapture()
}

class ValidateCapturedPhotoUseCase @Inject constructor(
    private val repository: CameraRepository
) {
    operator fun invoke(filePath: String): Boolean = repository.isValidCapture(filePath)
}

class ImportGalleryPhotoUseCase @Inject constructor(
    private val repository: CameraRepository
) {
    suspend operator fun invoke(uriString: String): Result<String> =
        repository.importFromGallery(uriString)
}

class DiscardPhotoUseCase @Inject constructor(
    private val repository: CameraRepository
) {
    operator fun invoke(filePath: String) = repository.discard(filePath)
}