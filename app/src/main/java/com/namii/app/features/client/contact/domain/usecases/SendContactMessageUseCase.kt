package com.namii.app.features.client.contact.domain.usecases

import com.namii.app.features.client.contact.domain.entities.ContactMessageInput
import com.namii.app.features.client.contact.domain.entities.ContactMessageValidators
import com.namii.app.features.client.contact.domain.repositories.ContactRepository
import javax.inject.Inject

class SendContactMessageUseCase @Inject constructor(
    private val repository: ContactRepository
) {
    suspend operator fun invoke(input: ContactMessageInput): Result<String> {
        ContactMessageValidators.validateName(input.name)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        ContactMessageValidators.validateEmail(input.email)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        ContactMessageValidators.validateMessage(input.message)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        return repository.sendMessage(input)
    }
}