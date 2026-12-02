package com.namii.app.features.seller.messages.domain.usecases

import com.namii.app.features.seller.messages.domain.entities.ReceivedMessagesPage
import com.namii.app.features.seller.messages.domain.repositories.SellerMessagesRepository
import javax.inject.Inject

class GetReceivedMessagesUseCase @Inject constructor(
    private val repository: SellerMessagesRepository
) {
    suspend operator fun invoke(
        page: Int,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): Result<ReceivedMessagesPage> {
        if (page < 1) {
            return Result.failure(IllegalArgumentException("La página debe ser 1 o mayor"))
        }
        if (pageSize !in 1..MAX_PAGE_SIZE) {
            return Result.failure(
                IllegalArgumentException("El tamaño de página debe estar entre 1 y $MAX_PAGE_SIZE")
            )
        }
        return repository.getReceivedMessages(page, pageSize)
    }

    companion object {
        const val DEFAULT_PAGE_SIZE = 20
        const val MAX_PAGE_SIZE = 50
    }
}