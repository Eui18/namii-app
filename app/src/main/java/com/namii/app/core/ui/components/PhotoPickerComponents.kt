package com.namii.app.core.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.namii.app.core.hardware.camera.presentation.PhotoCaptureViewModel
import com.namii.app.core.permissions.isPermissionPermanentlyDenied
import com.namii.app.core.permissions.markPermissionsRequested
import com.namii.app.core.permissions.openAppSettings
import com.namii.app.ui.theme.BorderLight
import com.namii.app.ui.theme.DuraznoClear
import com.namii.app.ui.theme.ErrorRed
import com.namii.app.ui.theme.InputBackground
import com.namii.app.ui.theme.NaranjaTostado
import com.namii.app.ui.theme.PureWhite
import com.namii.app.ui.theme.SellerCacaoInk
import com.namii.app.ui.theme.SellerSoftBrown
import java.io.File

private enum class PendingPhotoSource {
    CAMERA,
    GALLERY
}

@Composable
fun rememberPhotoPickerController(
    onPhotoConfirmed: (localPath: String) -> Unit,
    onPermissionDenied: (String) -> Unit
): PhotoPickerController {
    val context = LocalContext.current
    val captureViewModel: PhotoCaptureViewModel = hiltViewModel()
    var showSourceSheet by remember { mutableStateOf(false) }
    var showCameraSettingsDialog by remember { mutableStateOf(false) }
    var canRemoveOption by remember { mutableStateOf(false) }
    var onRemoveAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    var pendingCameraPath by remember { mutableStateOf<String?>(null) }
    var pendingPreviewPath by remember { mutableStateOf<String?>(null) }
    var pendingPreviewSource by remember { mutableStateOf(PendingPhotoSource.GALLERY) }
    var previewTitle by remember { mutableStateOf("Vista previa de foto") }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraPath
        if (success && path != null && captureViewModel.isCaptureValid(path)) {
            pendingPreviewSource = PendingPhotoSource.CAMERA
            pendingPreviewPath = path
        } else if (path != null) {
            captureViewModel.discard(path)
            pendingCameraPath = null
        }
    }

    fun launchCameraInternal() {
        val capture = captureViewModel.prepareCapture()
        if (capture == null) {
            onPermissionDenied("No se pudo preparar la cámara. Intenta de nuevo")
            return
        }
        pendingCameraPath = capture.filePath
        try {
            takePictureLauncher.launch(Uri.parse(capture.uriString))
        } catch (e: ActivityNotFoundException) {
            captureViewModel.discard(capture.filePath)
            pendingCameraPath = null
            onPermissionDenied("No hay una aplicación de cámara disponible en este dispositivo")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraInternal()
        } else if (context.isPermissionPermanentlyDenied(Manifest.permission.CAMERA)) {
            showCameraSettingsDialog = true
        } else {
            onPermissionDenied("Activa el permiso de cámara para tomar fotos")
        }
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            captureViewModel.importFromGallery(uri.toString()) { result ->
                result.fold(
                    onSuccess = { copied ->
                        pendingPreviewSource = PendingPhotoSource.GALLERY
                        pendingPreviewPath = copied
                    },
                    onFailure = { onPermissionDenied("No se pudo leer la imagen seleccionada") }
                )
            }
        }
    }

    fun startCamera() {
        when {
            !captureViewModel.isCameraAvailable() -> {
                onPermissionDenied("Este dispositivo no tiene cámara. Elige una imagen de la galería")
            }
            captureViewModel.hasCameraPermission() -> launchCameraInternal()
            context.isPermissionPermanentlyDenied(Manifest.permission.CAMERA) -> {
                showCameraSettingsDialog = true
            }
            else -> {
                context.markPermissionsRequested(Manifest.permission.CAMERA)
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    fun startGallery() {
        pickGalleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun discardPreview(path: String) {
        captureViewModel.discard(path)
        pendingPreviewPath = null
        pendingCameraPath = null
    }

    if (showSourceSheet) {
        PhotoSourceBottomSheet(
            showRemoveOption = canRemoveOption,
            onDismiss = { showSourceSheet = false },
            onTakePhoto = {
                showSourceSheet = false
                startCamera()
            },
            onPickFromGallery = {
                showSourceSheet = false
                startGallery()
            },
            onRemovePhoto = {
                showSourceSheet = false
                onRemoveAction?.invoke()
            }
        )
    }

    if (showCameraSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showCameraSettingsDialog = false },
            title = { Text("Permiso de cámara bloqueado") },
            text = {
                Text("Para tomar fotos, activa el permiso de cámara en Ajustes > Permisos. También puedes elegir una imagen de la galería.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCameraSettingsDialog = false
                        if (!context.openAppSettings()) {
                            onPermissionDenied("No se pudieron abrir los ajustes de la aplicación")
                        }
                    }
                ) {
                    Text("Abrir ajustes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCameraSettingsDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    pendingPreviewPath?.let { previewPath ->
        MandatoryPhotoPreviewDialog(
            title = previewTitle,
            localPhotoPath = previewPath,
            source = pendingPreviewSource,
            onConfirmUsePhoto = {
                captureViewModel.confirm(previewPath)
                pendingPreviewPath = null
                pendingCameraPath = null
                onPhotoConfirmed(previewPath)
            },
            onRetakeCamera = {
                discardPreview(previewPath)
                startCamera()
            },
            onChooseAnotherGallery = {
                discardPreview(previewPath)
                startGallery()
            },
            onCancel = {
                discardPreview(previewPath)
            }
        )
    }

    return remember {
        PhotoPickerController(
            openSourcePicker = { title, allowRemove, onRemove ->
                previewTitle = title
                canRemoveOption = allowRemove
                onRemoveAction = onRemove
                showSourceSheet = true
            }
        )
    }
}

class PhotoPickerController(
    private val openSourcePicker: (title: String, allowRemove: Boolean, onRemove: (() -> Unit)?) -> Unit
) {
    fun launch(
        title: String = "Vista previa de foto",
        allowRemove: Boolean = false,
        onRemove: (() -> Unit)? = null
    ) {
        openSourcePicker(title, allowRemove, onRemove)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoSourceBottomSheet(
    showRemoveOption: Boolean,
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickFromGallery: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(
                text = "Elegir fotografía",
                style = MaterialTheme.typography.titleMedium,
                color = SellerCacaoInk
            )
            Spacer(modifier = Modifier.height(14.dp))

            SourceOptionTile(
                icon = Icons.Rounded.CameraAlt,
                title = "Tomar foto con cámara",
                subtitle = "Captura una foto al momento",
                onClick = onTakePhoto
            )

            Spacer(modifier = Modifier.height(10.dp))

            SourceOptionTile(
                icon = Icons.Rounded.PhotoLibrary,
                title = "Seleccionar de la galería",
                subtitle = "Elige una imagen guardada en tu dispositivo",
                onClick = onPickFromGallery
            )

            if (showRemoveOption) {
                Spacer(modifier = Modifier.height(10.dp))
                SourceOptionTile(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Quitar foto actual",
                    subtitle = "Tu negocio conservará la imagen genérica de categoría",
                    tint = ErrorRed,
                    onClick = onRemovePhoto
                )
            }
        }
    }
}

@Composable
private fun SourceOptionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: androidx.compose.ui.graphics.Color = NaranjaTostado,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = InputBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DuraznoClear,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tint == ErrorRed) ErrorRed else SellerCacaoInk
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = SellerSoftBrown
                )
            }
        }
    }
}

@Composable
private fun MandatoryPhotoPreviewDialog(
    title: String,
    localPhotoPath: String,
    source: PendingPhotoSource,
    onConfirmUsePhoto: () -> Unit,
    onRetakeCamera: () -> Unit,
    onChooseAnotherGallery: () -> Unit,
    onCancel: () -> Unit
) {
    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = SellerCacaoInk
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Revisa cómo se verá antes de aplicarla.",
                    fontSize = 12.sp,
                    color = SellerSoftBrown
                )
                Spacer(modifier = Modifier.height(14.dp))

                AsyncImage(
                    model = File(localPhotoPath),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(InputBackground)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onConfirmUsePhoto,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NaranjaTostado,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "Usar esta foto",
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = if (source == PendingPhotoSource.CAMERA) {
                            onRetakeCamera
                        } else {
                            onChooseAnotherGallery
                        },
                        border = BorderStroke(1.dp, BorderLight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (source == PendingPhotoSource.CAMERA) {
                                "Tomar de nuevo"
                            } else {
                                "Elegir otra imagen"
                            },
                            color = SellerCacaoInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    TextButton(onClick = onCancel) {
                        Text(
                            text = "Cancelar",
                            color = SellerSoftBrown,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}