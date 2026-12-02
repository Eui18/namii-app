package com.namii.app

import com.namii.app.features.client.contact.domain.entities.ContactMessageInput
import com.namii.app.features.client.contact.domain.repositories.ContactRepository
import com.namii.app.features.client.contact.domain.usecases.SendContactMessageUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SendContactMessageUseCaseTest {

    private class FakeContactRepository(
        private val result: Result<String> = Result.success("Mensaje enviado correctamente")
    ) : ContactRepository {
        var calls = 0
        override suspend fun sendMessage(input: ContactMessageInput): Result<String> {
            calls++
            return result
        }
    }

    private fun input(
        name: String = "Ana López",
        email: String = "ana@correo.com",
        message: String = "Hola, ¿tienen mesas para seis personas?"
    ) = ContactMessageInput(establishmentId = 1, name = name, email = email, message = message)

    @Test
    fun validMessageIsSentAndServerConfirmationIsReturned() = runBlocking {
        val repo = FakeContactRepository()
        val result = SendContactMessageUseCase(repo)(input())

        assertTrue(result.isSuccess)
        assertEquals("Mensaje enviado correctamente", result.getOrNull())
        assertEquals(1, repo.calls)
    }

    @Test
    fun invalidInputNeverReachesTheServer() = runBlocking {
        val repo = FakeContactRepository()
        val useCase = SendContactMessageUseCase(repo)

        assertTrue(useCase(input(name = " ")).isFailure)
        assertTrue(useCase(input(email = "sin-arroba")).isFailure)
        assertTrue(useCase(input(message = "corto")).isFailure)
        assertEquals(0, repo.calls)
    }

    @Test
    fun serverErrorIsPropagatedSoTheUserCanRetry() = runBlocking {
        val repo = FakeContactRepository(Result.failure(Exception("Has enviado demasiados mensajes")))
        val result = SendContactMessageUseCase(repo)(input())

        assertFalse(result.isSuccess)
        assertEquals("Has enviado demasiados mensajes", result.exceptionOrNull()?.message)
    }
}