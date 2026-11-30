package com.namii.app.features.seller.establishments.data.repositories

import com.namii.app.core.network.ApiErrorParser
import com.namii.app.features.seller.establishments.data.datasources.remote.CreateSellerEstablishmentRequestDto
import com.namii.app.features.seller.establishments.data.datasources.remote.SellerEstablishmentApiService
import com.namii.app.features.seller.establishments.data.datasources.remote.UpdateSellerEstablishmentRequestDto
import com.namii.app.features.seller.establishments.data.mapper.toDomain
import com.namii.app.features.seller.establishments.data.mapper.toRequestDto
import com.namii.app.features.seller.establishments.domain.entities.CreateEstablishmentInput
import com.namii.app.features.seller.establishments.domain.entities.SellerEstablishment
import com.namii.app.features.seller.establishments.domain.entities.UpdateEstablishmentInput
import com.namii.app.features.seller.establishments.domain.repositories.SellerEstablishmentRepository
import retrofit2.HttpException
import javax.inject.Inject

class SellerEstablishmentRepositoryImpl @Inject constructor(
    private val apiService: SellerEstablishmentApiService,
    private val errorParser: ApiErrorParser
) : SellerEstablishmentRepository {

    override suspend fun getMyEstablishment(): Result<SellerEstablishment?> {
        return try {
            Result.success(apiService.getMyEstablishment().toDomain())
        } catch (http: HttpException) {
            if (http.isMissingEstablishment()) {
                Result.success(null)
            } else {
                Result.failure(Exception(errorParser.parse(http)))
            }
        } catch (t: Throwable) {
            Result.failure(Exception(errorParser.parse(t)))
        }
    }

    override suspend fun createEstablishment(
        input: CreateEstablishmentInput
    ): Result<SellerEstablishment> {
        return try {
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
            apiService.setMyEstablishmentHours(input.businessHours.map { it.toRequestDto() })
            Result.success(apiService.getMyEstablishment().toDomain())
        } catch (t: Throwable) {
            Result.failure(Exception(errorParser.parse(t)))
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
            Result.success(apiService.getMyEstablishment().toDomain())
        } catch (t: Throwable) {
            Result.failure(Exception(errorParser.parse(t)))
        }
    }

    // 404 con el mensaje del servicio = el vendedor aún no registra su negocio.
    // El 404 "Ruta no encontrada" (URL base mal configurada) sí es un error.
    private fun HttpException.isMissingEstablishment(): Boolean {
        if (code() != 404) return false
        val body = runCatching { response()?.errorBody()?.string() }.getOrNull().orEmpty()
        return !body.contains("Ruta no encontrada", ignoreCase = true)
    }
}