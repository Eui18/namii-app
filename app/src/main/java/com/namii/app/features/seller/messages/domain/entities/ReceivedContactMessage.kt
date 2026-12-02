package com.namii.app.features.seller.messages.domain.entities

data class ReceivedContactMessage(
    val id: Int,
    val name: String,
    val email: String,
    val message: String,
    val receivedAtLabel: String
)

data class ReceivedMessagesPage(
    val items: List<ReceivedContactMessage>,
    val page: Int,
    val total: Int,
    val hasMore: Boolean
)