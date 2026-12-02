package com.namii.app.features.client.establishments.data.repositories

import com.namii.app.core.database.datasource.EstablishmentLocalDataSource
import com.namii.app.core.database.datasource.ProductLocalDataSource
import com.namii.app.core.network.ApiErrorParser
import com.namii.app.core.network.TokenProvider
import com.namii.app.features.client.establishments.data.datasources.remote.EstablishmentApiService
import com.namii.app.features.client.establishments.data.datasources.remote.EstablishmentDto
import com.namii.app.features.client.establishments.data.datasources.remote.EstablishmentRatingFetcher
import com.namii.app.features.client.establishments.data.mapper.toDomain
import com.namii.app.features.client.establishments.data.mapper.toEntity
import com.namii.app.features.client.establishments.data.mapper.toEstablishment
import com.namii.app.features.client.establishments.data.mapper.toProduct
import com.namii.app.features.client.establishments.domain.entities.Establishment
import com.namii.app.features.client.establishments.domain.entities.EstablishmentCategory
import com.namii.app.features.client.establishments.domain.entities.EstablishmentDetail
import com.namii.app.features.client.establishments.domain.entities.MapBounds
import com.namii.app.features.client.establishments.domain.repositories.EstablishmentRepository
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EstablishmentRepositoryImpl @Inject constructor(
    private val apiService: EstablishmentApiService,
    private val ratingFetcher: EstablishmentRatingFetcher,
    private val localDataSource: EstablishmentLocalDataSource,
    private val productLocalDataSource: ProductLocalDataSource,
    private val tokenProvider: TokenProvider,
    private val errorParser: ApiErrorParser
) : EstablishmentRepository {

    override suspend fun getEstablishments(
        category: EstablishmentCategory?
    ): Result<List<Establishment>> {
        return loadList(
            fetch = { apiService.getEstablishments(category = category?.apiKey) },
            localFilter = { it.matches(category, null, null) }
        )
    }

    override suspend fun getPopularEstablishments(): Result<List<Establishment>> {
        return loadList(
            fetch = { apiService.getEstablishments() },
            localFilter = { true },
            isCompleteSnapshot = true
        ).map { list ->
            list.sortedWith(
                compareByDescending<Establishment> { it.averageRating }
                    .thenByDescending { it.ratingCount }
            )
        }
    }

    override suspend fun searchEstablishments(
        query: String
    ): Result<List<Establishment>> {
        val cleaned = query.trim().takeIf { it.isNotEmpty() }
        return loadList(
            fetch = { apiService.getEstablishments(search = cleaned) },
            localFilter = { it.matches(null, cleaned, null) }
        )
    }

    override suspend fun getEstablishmentsInMap(
        bounds: MapBounds?,
        query: String?
    ): Result<List<Establishment>> {
        val cleaned = query?.trim()?.takeIf { it.isNotEmpty() }
        return loadList(
            fetch = {
                apiService.getEstablishments(
                    search = cleaned,
                    minLat = bounds?.south,
                    maxLat = bounds?.north,
                    minLng = bounds?.west,
                    maxLng = bounds?.east
                )
            },
            localFilter = { it.matches(null, cleaned, bounds) }
        )
    }

    override suspend fun getEstablishmentDetail(id: Int): Result<EstablishmentDetail> {
        return try {
            val detail = apiService.getEstablishmentDetail(id).toDomain()

            val summary = optional {
                ratingFetcher.fetch(id, forceRefresh = true)
            }

            val myStars = if (tokenProvider.getToken().isNullOrBlank()) {
                null
            } else {
                optional { apiService.getMyRating(id).stars }
            }

            val establishment = detail.establishment.copy(
                averageRating = summary?.rating ?: detail.establishment.averageRating,
                ratingCount = summary?.ratingCount ?: detail.establishment.ratingCount,
                userRating = myStars
            )
            val result = detail.copy(establishment = establishment)

            optional { cacheDetail(result) }

            Result.success(result)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            recoverWithCache(e) { readCachedDetail(id) }
        }
    }

    private suspend fun loadList(
        fetch: suspend () -> List<EstablishmentDto>,
        localFilter: (Establishment) -> Boolean,
        isCompleteSnapshot: Boolean = false
    ): Result<List<Establishment>> {
        return try {
            val dtos = fetch()

            val cachedById = optional {
                localDataSource.getAll().associateBy { it.id }
            } ?: emptyMap()

            val ratings = optional {
                ratingFetcher.fetchAll(dtos.map { it.id })
            } ?: emptyMap()

            val list = dtos.map { dto ->
                val rating = ratings[dto.id]
                val cachedRow = cachedById[dto.id]
                dto.toDomain().copy(
                    averageRating = rating?.rating ?: cachedRow?.averageRating ?: 0.0,
                    ratingCount = rating?.ratingCount ?: cachedRow?.ratingCount ?: 0
                )
            }

            optional {
                val now = System.currentTimeMillis()
                val entities = list.map { it.toEntity(cachedAt = now) }
                if (isCompleteSnapshot) {
                    // El listado completo es la verdad del servidor: lo borrado allá se borra aquí.
                    localDataSource.replaceAll(entities)
                } else {
                    localDataSource.upsertAll(entities)
                }
                purgeExpiredCache(now)
            }

            Result.success(list)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            recoverWithCache(e) {
                localDataSource.getAll()
                    .map { it.toEstablishment() }
                    .filter(localFilter)
                    .ifEmpty { null }
            }
        }
    }

    private suspend fun <T> optional(block: suspend () -> T): T? {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun <T> recoverWithCache(
        error: Exception,
        readCache: suspend () -> T?
    ): Result<T> {
        if (error.isRecoverableWithCache()) {
            val cached = optional { readCache() }
            if (cached != null) return Result.success(cached)
        }
        return Result.failure(Exception(errorParser.parse(error), error))
    }

    // Política de caché: los registros no refrescados en CACHE_MAX_AGE_MS se eliminan,
    // junto con los productos que se quedan sin establecimiento.
    private suspend fun purgeExpiredCache(now: Long) {
        localDataSource.deleteCachedBefore(now - CACHE_MAX_AGE_MS)
        productLocalDataSource.deleteOrphans()
    }

    private suspend fun cacheDetail(detail: EstablishmentDetail) {
        localDataSource.upsertAll(listOf(detail.establishment.toEntity()))
        productLocalDataSource.replaceForEstablishment(
            detail.establishment.id,
            detail.products.map { it.toEntity() }
        )
    }

    private suspend fun readCachedDetail(id: Int): EstablishmentDetail? {
        val entity = localDataSource.getById(id) ?: return null
        val products = productLocalDataSource.getByEstablishment(id).map { it.toProduct() }
        return EstablishmentDetail(
            establishment = entity.toEstablishment(),
            products = products
        )
    }

    private companion object {
        const val CACHE_MAX_AGE_MS = 7L * 24L * 60L * 60L * 1000L
    }

    private fun Exception.isRecoverableWithCache(): Boolean {
        return when (this) {
            is IOException -> true
            is HttpException -> code() in 500..599 || code() == 408
            else -> false
        }
    }

    private fun Establishment.matches(
        category: EstablishmentCategory?,
        query: String?,
        bounds: MapBounds?
    ): Boolean {
        if (category != null && this.category != category) return false
        if (!query.isNullOrBlank()) {
            val found = listOf(name, description.orEmpty(), address)
                .any { it.contains(query, ignoreCase = true) }
            if (!found) return false
        }
        if (bounds != null) {
            val insideLat = latitude in bounds.south..bounds.north
            val insideLng = longitude in bounds.west..bounds.east
            if (!insideLat || !insideLng) return false
        }
        return true
    }
}