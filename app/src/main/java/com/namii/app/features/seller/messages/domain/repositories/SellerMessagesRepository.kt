package com.namii.app.features.seller.messages.domain.repositories

import com.namii.app.features.seller.messages.domain.entities.ReceivedMessagesPage

interface SellerMessagesRepository {
    suspend fun getReceivedMessages(page: Int, pageSize: Int): Result<ReceivedMessagesPage>
}