package com.namii.app.core.hardware.camera.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.namii.app.core.hardware.camera.domain.model.CameraCapture
import com.namii.app.core.hardware.camera.domain.usecases.DiscardPhotoUseCase
import com.namii.app.core.hardware.camera.domain.usecases.HasCameraPermissionUseCase
import com.namii.app.core.hardware.camera.domain.usecases.ImportGalleryPhotoUseCase
import com.namii.app.core.hardware.camera.domain.usecases.IsCameraAvailableUseCase
import com.namii.app.core.hardware.camera.domain.usecases.PrepareCameraCaptureUseCase
import com.namii.app.core.hardware.camera.domain.usecases.ValidateCapturedPhotoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PhotoCaptureViewModel @Inject constructor(
    private val isCameraAvailableUseCase: IsCameraAvailableUseCase,
    private val hasCameraPermissionUseCase: HasCameraPermissionUseCase,
    private val prepareCameraCaptureUseCase: PrepareCameraCaptureUseCase,
    private val validateCapturedPhotoUseCase: ValidateCapturedPhotoUseCase,
    private val importGalleryPhotoUseCase: ImportGalleryPhotoUseCase,
    private val discardPhotoUseCase: DiscardPhotoUseCase
) : ViewModel() {

    // Archivos temporales aún no confirmados por el usuario; se borran al salir de la pantalla.
    private val unconfirmedFiles = mutableSetOf<String>()

    fun isCameraAvailable(): Boolean = isCameraAvailableUseCase()

    fun hasCameraPermission(): Boolean = hasCameraPermissionUseCase()

    fun prepareCapture(): CameraCapture? {
        val capture = prepareCameraCaptureUseCase().getOrNull() ?: return null
        unconfirmedFiles += capture.filePath
        return capture
    }

    fun isCaptureValid(filePath: String): Boolean = validateCapturedPhotoUseCase(filePath)

    fun importFromGallery(uriString: String, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = importGalleryPhotoUseCase(uriString)
            result.getOrNull()?.let { unconfirmedFiles += it }
            onResult(result)
        }
    }

    fun confirm(filePath: String) {
        unconfirmedFiles -= filePath
    }

    fun discard(filePath: String) {
        unconfirmedFiles -= filePath
        discardPhotoUseCase(filePath)
    }

    override fun onCleared() {
        unconfirmedFiles.toList().forEach { discardPhotoUseCase(it) }
        unconfirmedFiles.clear()
        super.onCleared()
    }
}