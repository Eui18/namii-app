package com.namii.app.features.seller.products.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

class PreparedPhoto(
    val file: File,
    val mimeType: String,
    val isTemporary: Boolean
) {
    fun toMultipartPart(partName: String = "photo"): MultipartBody.Part {
        return MultipartBody.Part.createFormData(
            partName,
            file.name,
            file.asRequestBody(mimeType.toMediaType())
        )
    }

    fun deleteIfTemporary() {
        if (isTemporary) file.delete()
    }
}

@Singleton
class ProductPhotoPreparer @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun prepare(source: File): PreparedPhoto {
        require(source.exists()) { "La imagen seleccionada no existe" }
        val mime = detectMimeType(source)
            ?: throw IllegalArgumentException("Formato de imagen no permitido. Usa JPEG, PNG o WEBP")
        if (source.length() <= MAX_BYTES) {
            return PreparedPhoto(source, mime, isTemporary = false)
        }
        return PreparedPhoto(reencodeAsJpeg(source), "image/jpeg", isTemporary = true)
    }

    private fun detectMimeType(file: File): String? {
        val header = ByteArray(12)
        val read = file.inputStream().use { it.read(header) }
        if (read < 12) return null
        val isJpeg = header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()
        val isPng = header[0] == 0x89.toByte() && header[1] == 'P'.code.toByte() &&
                header[2] == 'N'.code.toByte() && header[3] == 'G'.code.toByte()
        val isWebp = String(header, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                String(header, 8, 4, Charsets.US_ASCII) == "WEBP"
        return when {
            isJpeg -> "image/jpeg"
            isPng -> "image/png"
            isWebp -> "image/webp"
            else -> null
        }
    }

    private fun reencodeAsJpeg(source: File): File {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE_PX) sample *= 2

        val decoded = BitmapFactory.decodeFile(
            source.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: throw IllegalArgumentException("No se pudo leer la imagen seleccionada")

        val bitmap = rotateByExif(source, decoded)
        val dir = File(context.cacheDir, "namii_upload").apply { mkdirs() }
        val output = File(dir, "product_${System.currentTimeMillis()}.jpg")

        var quality = 90
        do {
            output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it) }
            quality -= 10
        } while (output.length() > MAX_BYTES && quality >= 40)

        if (bitmap !== decoded) decoded.recycle()
        bitmap.recycle()

        if (output.length() > MAX_BYTES) {
            output.delete()
            throw IllegalArgumentException("La imagen es demasiado grande. Elige una más pequeña")
        }
        return output
    }

    private fun rotateByExif(source: File, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(source.absolutePath)
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private companion object {
        const val MAX_BYTES = 4_500_000L
        const val MAX_SIDE_PX = 2048
    }
}