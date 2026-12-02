package com.namii.app.features.client.ratings.data.repositories

import com.namii.app.core.network.ApiErrorParser
import com.namii.app.features.client.establishments.data.datasources.remote.EstablishmentRatingFetcher
import com.namii.app.features.client.ratings.data.datasources.remote.RateRequestDto
import com.namii.app.features.client.ratings.data.datasources.remote.RatingsApiService
import com.namii.app.features.client.ratings.domain.repositories.RatingSummary
import com.namii.app.features.client.ratings.domain.repositories.RatingsRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class RatingsRepositoryImpl @Inject constructor(
    private val apiService: RatingsApiService,
    private val ratingFetcher: EstablishmentRatingFetcher,
    private val errorParser: ApiErrorParser
) : RatingsRepository {

    override suspend fun rateEstablishment(
        establishmentId: Int,
        stars: Int
    ): Result<RatingSummary> {
        return try {
            val coerced = stars.coerceIn(1, 5)
            val response = apiService.rateEstablishment(
                establishmentId = establishmentId,
                body = RateRequestDto(stars = coerced)
            )
            ratingFetcher.invalidate(establishmentId)
            Result.success(
                RatingSummary(
                    averageRating = response.rating ?: 0.0,
                    ratingCount = response.ratingCount,
                    userRating = coerced
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }
}