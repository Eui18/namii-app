package com.namii.app.features.client.favorites.data.repositories

import com.namii.app.core.network.ApiErrorParser
import com.namii.app.features.client.establishments.data.datasources.remote.EstablishmentApiService
import com.namii.app.features.client.establishments.data.datasources.remote.EstablishmentRatingFetcher
import com.namii.app.features.client.establishments.data.mapper.toDomain
import com.namii.app.features.client.establishments.domain.entities.Establishment
import com.namii.app.features.client.favorites.data.datasources.remote.FavoritesApiService
import com.namii.app.features.client.favorites.domain.repositories.FavoritesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val apiService: FavoritesApiService,
    private val establishmentApiService: EstablishmentApiService,
    private val ratingFetcher: EstablishmentRatingFetcher,
    private val errorParser: ApiErrorParser
) : FavoritesRepository {

    private val _favoriteIdsFlow = MutableStateFlow<Set<Int>>(emptySet())
    override val favoriteIdsFlow: StateFlow<Set<Int>> = _favoriteIdsFlow.asStateFlow()

    override suspend fun getFavorites(): Result<List<Establishment>> {
        return try {
            val favorites = apiService.getFavorites()
            // GET /favorites no incluye isOpen: se toma del listado público.
            val openById = try {
                establishmentApiService.getEstablishments().associate { it.id to it.isOpen }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyMap()
            }
            val ratings = ratingFetcher.fetchAll(favorites.map { it.id })
            val list = favorites.map { dto ->
                val rating = ratings[dto.id]
                dto.toDomain().copy(
                    isFavorite = true,
                    isOpen = openById[dto.id] ?: false,
                    averageRating = rating?.rating ?: 0.0,
                    ratingCount = rating?.ratingCount ?: 0
                )
            }
            _favoriteIdsFlow.value = list.map { it.id }.toSet()
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }

    override suspend fun toggleFavorite(establishmentId: Int): Result<Boolean> {
        val currentlyFavorite = _favoriteIdsFlow.value.contains(establishmentId)
        return try {
            val response = if (currentlyFavorite) {
                apiService.removeFavorite(establishmentId)
            } else {
                apiService.addFavorite(establishmentId)
            }
            if (!response.isSuccessful) {
                throw HttpException(response)
            }
            val nowFavorite = !currentlyFavorite
            _favoriteIdsFlow.value = if (nowFavorite) {
                _favoriteIdsFlow.value + establishmentId
            } else {
                _favoriteIdsFlow.value - establishmentId
            }
            Result.success(nowFavorite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }

    override fun clearLocalCache() {
        _favoriteIdsFlow.value = emptySet()
    }
}