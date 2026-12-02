package com.namii.app.features.seller.messages.data.repositories

import com.namii.app.core.network.ApiErrorParser
import com.namii.app.features.seller.messages.data.datasources.remote.SellerMessagesApiService
import com.namii.app.features.seller.messages.data.mapper.toDomain
import com.namii.app.features.seller.messages.domain.entities.ReceivedMessagesPage
import com.namii.app.features.seller.messages.domain.repositories.SellerMessagesRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class SellerMessagesRepositoryImpl @Inject constructor(
    private val apiService: SellerMessagesApiService,
    private val errorParser: ApiErrorParser
) : SellerMessagesRepository {

    override suspend fun getReceivedMessages(
        page: Int,
        pageSize: Int
    ): Result<ReceivedMessagesPage> {
        return try {
            Result.success(apiService.getMessages(page, pageSize).toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(errorParser.parse(e)))
        }
    }
}