package com.namii.app.features.client.contact.data.repositories

import com.namii.app.core.network.ApiErrorParser
import com.namii.app.features.client.contact.data.datasources.remote.ContactApiService
import com.namii.app.features.client.contact.data.datasources.remote.ContactMessageRequestDto
import com.namii.app.features.client.contact.domain.entities.ContactMessageInput
import com.namii.app.features.client.contact.domain.repositories.ContactRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class ContactRepositoryImpl @Inject constructor(
    private val apiService: ContactApiService,
    private val errorParser: ApiErrorParser
) : ContactRepository {

    override suspend fun sendMessage(input: ContactMessageInput): Result<String> {
        return try {
            val response = apiService.sendMessage(
                establishmentId = input.establishmentId,
                body = ContactMessageRequestDto(
                    name = input.name.trim(),
                    email = input.email.trim(),
                    message = input.message.trim()
                )
            )
            Result.success(response.message.ifBlank { "Mensaje enviado correctamente" })
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(Exception(errorParser.parse(t)))
        }
    }
}