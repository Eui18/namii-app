package com.namii.app.features.client.establishments.data.datasources.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EstablishmentRatingFetcher @Inject constructor(
    private val apiService: EstablishmentApiService
) {
    private class CachedRating(val summary: RatingSummaryResponseDto, val fetchedAt: Long)

    private val cache = ConcurrentHashMap<Int, CachedRating>()

    suspend fun fetch(establishmentId: Int, forceRefresh: Boolean = false): RatingSummaryResponseDto? {
        val now = System.currentTimeMillis()
        val cached = cache[establishmentId]
        if (!forceRefresh && cached != null && now - cached.fetchedAt < TTL_MS) {
            return cached.summary
        }
        return try {
            apiService.getRating(establishmentId).also {
                cache[establishmentId] = CachedRating(it, now)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    suspend fun fetchAll(ids: List<Int>): Map<Int, RatingSummaryResponseDto> = coroutineScope {
        val gate = Semaphore(MAX_PARALLEL)
        ids.distinct()
            .map { id ->
                async {
                    gate.withPermit { fetch(id) }?.let { summary -> id to summary }
                }
            }
            .awaitAll()
            .filterNotNull()
            .toMap()
    }

    fun invalidate(establishmentId: Int) {
        cache.remove(establishmentId)
    }

    private companion object {
        const val TTL_MS = 60_000L
        const val MAX_PARALLEL = 6
    }
}