package com.namii.app

import com.namii.app.features.seller.messages.data.mapper.formatReceivedAt
import com.namii.app.features.seller.messages.domain.entities.ReceivedMessagesPage
import com.namii.app.features.seller.messages.domain.repositories.SellerMessagesRepository
import com.namii.app.features.seller.messages.domain.usecases.GetReceivedMessagesUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetReceivedMessagesUseCaseTest {

    private class CountingRepository : SellerMessagesRepository {
        var calls = 0
        override suspend fun getReceivedMessages(page: Int, pageSize: Int): Result<ReceivedMessagesPage> {
            calls++
            return Result.success(ReceivedMessagesPage(emptyList(), page, 0, false))
        }
    }

    @Test
    fun invalidPaginationIsRejectedBeforeCallingTheRepository() = runBlocking {
        val repo = CountingRepository()
        val useCase = GetReceivedMessagesUseCase(repo)

        assertTrue(useCase(page = 0).isFailure)
        assertTrue(useCase(page = 1, pageSize = 0).isFailure)
        assertTrue(useCase(page = 1, pageSize = 51).isFailure)
        assertEquals(0, repo.calls)
    }

    @Test
    fun validPaginationReachesTheRepository() = runBlocking {
        val repo = CountingRepository()

        assertTrue(GetReceivedMessagesUseCase(repo)(page = 2).isSuccess)
        assertEquals(1, repo.calls)
    }

    @Test
    fun unparseableDateIsShownAsReceived() {
        assertEquals("ayer", formatReceivedAt("ayer"))
    }
}