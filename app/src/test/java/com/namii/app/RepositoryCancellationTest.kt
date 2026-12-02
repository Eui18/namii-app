package com.namii.app

import com.namii.app.core.network.ApiErrorParser
import com.namii.app.features.client.contact.data.datasources.remote.ContactApiService
import com.namii.app.features.client.contact.data.datasources.remote.ContactMessageRequestDto
import com.namii.app.features.client.contact.data.datasources.remote.ContactMessageResponseDto
import com.namii.app.features.client.contact.data.repositories.ContactRepositoryImpl
import com.namii.app.features.client.contact.domain.entities.ContactMessageInput
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class RepositoryCancellationTest {

    private class ThrowingApi(private val error: Exception) : ContactApiService {
        override suspend fun sendMessage(
            establishmentId: Int,
            body: ContactMessageRequestDto
        ): ContactMessageResponseDto = throw error
    }

    private val input = ContactMessageInput(1, "Ana", "ana@correo.com", "Mensaje de prueba largo")

    @Test
    fun cancellationIsRethrownAndNotConvertedToUiError() {
        val repo = ContactRepositoryImpl(
            ThrowingApi(CancellationException("cancelado")),
            ApiErrorParser(Json)
        )
        try {
            runBlocking { repo.sendMessage(input) }
            fail("La cancelación debía propagarse")
        } catch (e: CancellationException) {
            assertEquals("cancelado", e.message)
        }
    }

    @Test
    fun networkFailureBecomesReadableFailureResult() = runBlocking {
        val repo = ContactRepositoryImpl(ThrowingApi(IOException("sin red")), ApiErrorParser(Json))
        val result = repo.sendMessage(input)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message!!.contains("conectar"))
    }
}