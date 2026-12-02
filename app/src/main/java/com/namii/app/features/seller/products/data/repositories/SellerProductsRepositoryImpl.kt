package com.namii.app.features.seller.products.data.repositories

import com.namii.app.core.network.ApiErrorParser
import com.namii.app.features.client.establishments.data.mapper.toDomain
import com.namii.app.features.client.products.domain.entities.Product
import com.namii.app.features.seller.products.data.datasources.remote.SellerProductAvailabilityRequestDto
import com.namii.app.features.seller.products.data.datasources.remote.SellerProductsApiService
import com.namii.app.features.seller.products.data.media.PreparedPhoto
import com.namii.app.features.seller.products.data.media.ProductPhotoPreparer
import com.namii.app.features.seller.products.domain.entities.SellerProductFormInput
import com.namii.app.features.seller.products.domain.repositories.SellerProductsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.Locale
import javax.inject.Inject

class SellerProductsRepositoryImpl @Inject constructor(
    private val apiService: SellerProductsApiService,
    private val photoPreparer: ProductPhotoPreparer,
    private val errorParser: ApiErrorParser
) : SellerProductsRepository {

    // La API identifica al vendedor por el token; establishmentId se conserva solo por la firma del dominio.
    override suspend fun getMyProducts(establishmentId: Int): Result<List<Product>> {
        return try {
            Result.success(apiService.getMyProducts().map { it.toDomain() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }

    override suspend fun getProductById(productId: Int): Result<Product> {
        return try {
            Result.success(apiService.getProductById(productId).toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }

    override suspend fun createProduct(
        establishmentId: Int,
        input: SellerProductFormInput
    ): Result<Product> {
        var prepared: PreparedPhoto? = null
        return try {
            val path = input.localPhotoPath?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalArgumentException("Agrega una foto para el producto"))
            val photo = withContext(Dispatchers.IO) { photoPreparer.prepare(File(path)) }
            prepared = photo

            val created = apiService.createProduct(
                name = input.name.trim().text(),
                category = input.category.apiKey.text(),
                description = input.description?.trim()?.takeIf { it.isNotEmpty() }?.text(),
                price = String.format(Locale.US, "%.2f", input.price).text(),
                isAvailable = input.isAvailable.toString().text(),
                photo = photo.toMultipartPart()
            )
            Result.success(created.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        } finally {
            prepared?.deleteIfTemporary()
        }
    }

    override suspend fun updateProduct(
        productId: Int,
        input: SellerProductFormInput
    ): Result<Product> {
        var prepared: PreparedPhoto? = null
        return try {
            val newPhotoPath = input.localPhotoPath?.takeIf { it.isNotBlank() }
            val photo = newPhotoPath?.let {
                withContext(Dispatchers.IO) { photoPreparer.prepare(File(it)) }
            }
            prepared = photo

            val updated = apiService.updateProduct(
                productId = productId,
                name = input.name.trim().text(),
                category = input.category.apiKey.text(),
                // Cadena vacía: la API la guarda como null, así se puede borrar la descripción.
                description = input.description.orEmpty().trim().text(),
                price = String.format(Locale.US, "%.2f", input.price).text(),
                isAvailable = input.isAvailable.toString().text(),
                photo = photo?.toMultipartPart()
            )
            Result.success(updated.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        } finally {
            prepared?.deleteIfTemporary()
        }
    }

    override suspend fun toggleProductAvailability(
        productId: Int,
        isAvailable: Boolean
    ): Result<Product> {
        return try {
            val updated = apiService.toggleAvailability(
                productId = productId,
                body = SellerProductAvailabilityRequestDto(isAvailable = isAvailable)
            )
            Result.success(updated.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }

    override suspend fun deleteProduct(productId: Int): Result<Unit> {
        return try {
            apiService.deleteProduct(productId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }

    private fun String.text(): RequestBody = toRequestBody("text/plain".toMediaType())
}