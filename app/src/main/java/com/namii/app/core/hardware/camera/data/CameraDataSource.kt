package com.namii.app.core.hardware.camera.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CameraDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context
) {

    fun isCameraAvailable(): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun createCaptureFile(): File {
        deleteStalePhotos()
        return newPhotoFile("cam")
    }

    fun uriFor(file: File): Uri {
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun copyToCache(source: Uri): File = withContext(Dispatchers.IO) {
        val target = newPhotoFile("gal")
        try {
            val input = context.contentResolver.openInputStream(source)
                ?: throw IllegalStateException("No se pudo abrir la imagen seleccionada")
            input.use { stream ->
                target.outputStream().use { output -> stream.copyTo(output) }
            }
            check(target.length() > 0L) { "La imagen seleccionada está vacía" }
            target
        } catch (e: Exception) {
            target.delete()
            throw e
        }
    }

    fun delete(filePath: String) {
        val file = File(filePath)
        if (file.isInsideCaptureDir()) file.delete()
    }

    fun isNonEmptyFile(filePath: String): Boolean {
        val file = File(filePath)
        return file.isInsideCaptureDir() && file.isFile && file.length() > 0L
    }

    private fun newPhotoFile(prefix: String): File {
        return File(captureDir(), "${prefix}_${System.currentTimeMillis()}.jpg")
    }

    private fun captureDir(): File = File(context.cacheDir, CAPTURE_DIR).apply { mkdirs() }

    private fun File.isInsideCaptureDir(): Boolean {
        return runCatching { canonicalFile.parentFile == captureDir().canonicalFile }
            .getOrDefault(false)
    }

    // Las fotos descartadas por una caída de la app no deben acumularse en caché.
    private fun deleteStalePhotos() {
        val limit = System.currentTimeMillis() - STALE_AFTER_MS
        captureDir().listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < limit) file.delete()
        }
    }

    private companion object {
        const val CAPTURE_DIR = "namii_photos"
        const val STALE_AFTER_MS = 24L * 60L * 60L * 1000L
    }
}