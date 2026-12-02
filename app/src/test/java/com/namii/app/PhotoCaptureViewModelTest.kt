package com.namii.app

import com.namii.app.core.hardware.camera.domain.CameraRepository
import com.namii.app.core.hardware.camera.domain.model.CameraCapture
import com.namii.app.core.hardware.camera.domain.usecases.DiscardPhotoUseCase
import com.namii.app.core.hardware.camera.domain.usecases.HasCameraPermissionUseCase
import com.namii.app.core.hardware.camera.domain.usecases.ImportGalleryPhotoUseCase
import com.namii.app.core.hardware.camera.domain.usecases.IsCameraAvailableUseCase
import com.namii.app.core.hardware.camera.domain.usecases.PrepareCameraCaptureUseCase
import com.namii.app.core.hardware.camera.domain.usecases.ValidateCapturedPhotoUseCase
import com.namii.app.core.hardware.camera.presentation.PhotoCaptureViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoCaptureViewModelTest {

    private class FakeCamera(var available: Boolean = true) : CameraRepository {
        val discarded = mutableListOf<String>()
        override fun isCameraAvailable() = available
        override fun hasCameraPermission() = true
        override fun createCapture(): Result<CameraCapture> =
            if (available) Result.success(CameraCapture("/cache/cam_1.jpg", "content://x/cam_1.jpg"))
            else Result.failure(IllegalStateException("sin cámara"))
        override fun isValidCapture(filePath: String) = filePath.endsWith(".jpg")
        override suspend fun importFromGallery(uriString: String) = Result.success("/cache/gal_1.jpg")
        override fun discard(filePath: String) { discarded += filePath }
    }

    private fun viewModel(camera: FakeCamera) = PhotoCaptureViewModel(
        IsCameraAvailableUseCase(camera),
        HasCameraPermissionUseCase(camera),
        PrepareCameraCaptureUseCase(camera),
        ValidateCapturedPhotoUseCase(camera),
        ImportGalleryPhotoUseCase(camera),
        DiscardPhotoUseCase(camera)
    )

    @Test
    fun deviceWithoutCameraReportsUnavailableAndCannotPrepareCapture() {
        val vm = viewModel(FakeCamera(available = false))

        assertFalse(vm.isCameraAvailable())
        assertNull(vm.prepareCapture())
    }

    @Test
    fun preparedCaptureIsReturnedAndDiscardDeletesTheFile() {
        val camera = FakeCamera()
        val vm = viewModel(camera)

        val capture = vm.prepareCapture()
        assertEquals("/cache/cam_1.jpg", capture?.filePath)
        assertTrue(vm.isCaptureValid(capture!!.filePath))

        vm.discard(capture.filePath)
        assertEquals(listOf("/cache/cam_1.jpg"), camera.discarded)
    }
}