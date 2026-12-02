package com.namii.app

import com.namii.app.features.client.establishments.domain.entities.EstablishmentCategory
import com.namii.app.features.seller.establishments.domain.entities.CreateEstablishmentInput
import com.namii.app.features.seller.establishments.domain.entities.DailySchedule
import com.namii.app.features.seller.establishments.domain.entities.SellerEstablishment
import com.namii.app.features.seller.establishments.domain.entities.UpdateEstablishmentInput
import com.namii.app.features.seller.establishments.domain.repositories.SellerEstablishmentRepository
import com.namii.app.features.seller.establishments.domain.usecases.CreateEstablishmentUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateEstablishmentUseCaseTest {

    private class FakeRepository : SellerEstablishmentRepository {
        var created: CreateEstablishmentInput? = null
        override suspend fun getMyEstablishment(): Result<SellerEstablishment?> = Result.success(null)
        override suspend fun createEstablishment(input: CreateEstablishmentInput): Result<SellerEstablishment> {
            created = input
            return Result.failure(Exception("fin de la prueba"))
        }
        override suspend fun updateEstablishment(id: Int, input: UpdateEstablishmentInput) =
            Result.failure<SellerEstablishment>(Exception("no aplica"))
    }

    private fun input(
        name: String = "Cafetería La Ceiba",
        lat: Double = 16.7528,
        lng: Double = -93.1158,
        localPhoto: String? = "/cache/foto.jpg"
    ) = CreateEstablishmentInput(
        name = name,
        category = EstablishmentCategory.CAFETERIAS,
        description = null,
        phone = "9611234567",
        address = "Av. Central 140",
        latitude = lat,
        longitude = lng,
        localCoverPhotoPath = localPhoto,
        businessHours = DailySchedule.defaultWeek()
    )

    @Test
    fun validInputIsForwardedWithLocalCoverPath() = runBlocking {
        val repo = FakeRepository()
        CreateEstablishmentUseCase(repo)(input())

        assertEquals("/cache/foto.jpg", repo.created?.localCoverPhotoPath)
    }

    @Test
    fun invalidNameOrLocationIsRejectedWithoutCallingTheApi() = runBlocking {
        val repo = FakeRepository()
        val useCase = CreateEstablishmentUseCase(repo)

        assertTrue(useCase(input(name = " ")).isFailure)
        assertTrue(useCase(input(lat = 0.0, lng = 0.0)).isFailure)
        assertEquals(null, repo.created)
    }
}