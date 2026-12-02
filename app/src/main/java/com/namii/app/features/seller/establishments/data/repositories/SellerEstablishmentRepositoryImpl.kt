package com.namii.app.features.seller.establishments.data.repositories

import com.namii.app.core.network.ApiErrorParser
import com.namii.app.features.client.establishments.data.datasources.remote.EstablishmentRatingFetcher
import com.namii.app.features.seller.establishments.data.datasources.remote.CreateSellerEstablishmentRequestDto
import com.namii.app.features.seller.establishments.data.datasources.remote.SellerEstablishmentApiService
import com.namii.app.features.seller.establishments.data.datasources.remote.SellerEstablishmentDto
import com.namii.app.features.seller.establishments.data.datasources.remote.UpdateSellerEstablishmentRequestDto
import com.namii.app.features.seller.establishments.data.mapper.toDomain
import com.namii.app.features.seller.establishments.data.mapper.toRequestDto
import com.namii.app.features.seller.establishments.domain.entities.CreateEstablishmentInput
import com.namii.app.features.seller.establishments.domain.entities.SellerEstablishment
import com.namii.app.features.seller.establishments.domain.entities.UpdateEstablishmentInput
import com.namii.app.features.seller.establishments.domain.repositories.SellerEstablishmentRepository
import com.namii.app.features.seller.products.data.media.PreparedPhoto
import com.namii.app.features.seller.products.data.media.ProductPhotoPreparer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.File
import javax.inject.Inject

class SellerEstablishmentRepositoryImpl @Inject constructor(
    private val apiService: SellerEstablishmentApiService,
    private val ratingFetcher: EstablishmentRatingFetcher,
    private val photoPreparer: ProductPhotoPreparer,
    private val errorParser: ApiErrorParser
) : SellerEstablishmentRepository {

    override suspend fun getMyEstablishment(): Result<SellerEstablishment?> {
        return try {
            val dto = fetchMyEstablishmentOrNull()
            Result.success(dto?.let { buildWithRating(it) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }

    override suspend fun createEstablishment(
        input: CreateEstablishmentInput
    ): Result<SellerEstablishment> {
        return try {
            // Si un intento anterior creó el negocio pero falló después (horarios o portada),
            // se continúa desde ahí en lugar de chocar con el 409 del servidor.
            if (fetchMyEstablishmentOrNull() == null) {
                apiService.createEstablishment(
                    CreateSellerEstablishmentRequestDto(
                        name = input.name.trim(),
                        category = input.category.apiKey,
                        description = input.description?.trim().orEmpty(),
                        phone = input.phone.trim(),
                        address = input.address.trim(),
                        latitude = input.latitude,
                        longitude = input.longitude
                    )
                )
            }
            apiService.setMyEstablishmentHours(input.businessHours.map { it.toRequestDto() })

            val localPhoto = input.localCoverPhotoPath?.takeIf { it.isNotBlank() }
            if (localPhoto != null) {
                uploadCoverPhoto(localPhoto)
            }

            Result.success(loadMyEstablishmentWithRating())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }

    override suspend fun updateEstablishment(
        id: Int,
        input: UpdateEstablishmentInput
    ): Result<SellerEstablishment> {
        return try {
            apiService.updateEstablishment(
                UpdateSellerEstablishmentRequestDto(
                    name = input.name.trim(),
                    category = input.category.apiKey,
                    // Cadena vacía: la API la guarda como null y así se puede borrar la descripción.
                    description = input.description?.trim().orEmpty(),
                    phone = input.phone.trim(),
                    address = input.address.trim(),
                    latitude = input.latitude,
                    longitude = input.longitude
                )
            )
            apiService.setMyEstablishmentHours(input.businessHours.map { it.toRequestDto() })

            val localPhoto = input.localCoverPhotoPath?.takeIf { it.isNotBlank() }
            when {
                // La API sustituye la portada anterior y borra la imagen vieja del almacenamiento.
                localPhoto != null -> uploadCoverPhoto(localPhoto)
                input.removeCoverPhoto -> apiService.removeCoverPhoto()
            }

            ratingFetcher.invalidate(id)
            Result.success(loadMyEstablishmentWithRating())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }

    private suspend fun uploadCoverPhoto(localPath: String) {
        var prepared: PreparedPhoto? = null
        try {
            val photo = withContext(Dispatchers.IO) { photoPreparer.prepare(File(localPath)) }
            prepared = photo
            apiService.uploadCoverPhoto(photo.toMultipartPart())
        } finally {
            prepared?.deleteIfTemporary()
        }
    }

    private suspend fun fetchMyEstablishmentOrNull(): SellerEstablishmentDto? {
        return try {
            apiService.getMyEstablishment()
        } catch (http: HttpException) {
            if (http.isMissingEstablishment()) null else throw http
        }
    }

    private suspend fun loadMyEstablishmentWithRating(): SellerEstablishment {
        return buildWithRating(apiService.getMyEstablishment())
    }

    // La respuesta del vendedor no trae calificación: se toma la real del backend.
    private suspend fun buildWithRating(dto: SellerEstablishmentDto): SellerEstablishment {
        val establishment = dto.toDomain()
        val summary = ratingFetcher.fetch(establishment.id, forceRefresh = true)
            ?: return establishment
        return establishment.copy(
            averageRating = summary.rating ?: 0.0,
            ratingCount = summary.ratingCount
        )
    }

    // 404 con el mensaje del servicio = el vendedor aún no registra su negocio.
    // El 404 "Ruta no encontrada" (URL base mal configurada) sí es un error.
    // Se lee una copia del cuerpo para que ApiErrorParser todavía pueda leerlo.
    private fun HttpException.isMissingEstablishment(): Boolean {
        if (code() != 404) return false
        val body = runCatching {
            val source = response()?.errorBody()?.source() ?: return@runCatching ""
            source.request(Long.MAX_VALUE)
            source.buffer.clone().readUtf8()
        }.getOrDefault("")
        return !body.contains("Ruta no encontrada", ignoreCase = true)
    }
}