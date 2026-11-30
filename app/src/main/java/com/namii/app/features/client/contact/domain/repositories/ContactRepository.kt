package com.namii.app.features.client.contact.domain.repositories

import com.namii.app.features.client.contact.domain.entities.ContactMessageInput

interface ContactRepository {
    suspend fun sendMessage(input: ContactMessageInput): Result<String>
}