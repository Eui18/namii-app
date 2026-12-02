package com.namii.app.features.seller.messages.data.mapper

import com.namii.app.features.seller.messages.data.datasources.remote.ReceivedContactMessageDto
import com.namii.app.features.seller.messages.data.datasources.remote.ReceivedMessagesPageDto
import com.namii.app.features.seller.messages.domain.entities.ReceivedContactMessage
import com.namii.app.features.seller.messages.domain.entities.ReceivedMessagesPage
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

fun ReceivedContactMessageDto.toDomain(): ReceivedContactMessage {
    return ReceivedContactMessage(
        id = id,
        name = name,
        email = email,
        message = message,
        receivedAtLabel = formatReceivedAt(createdAt)
    )
}

fun ReceivedMessagesPageDto.toDomain(): ReceivedMessagesPage {
    return ReceivedMessagesPage(
        items = items.map { it.toDomain() },
        page = page,
        total = total,
        hasMore = hasMore
    )
}

fun formatReceivedAt(raw: String): String {
    if (raw.length < ISO_SECONDS_LENGTH) return raw
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(raw.take(ISO_SECONDS_LENGTH)) ?: return raw
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(date)
    } catch (e: java.text.ParseException) {
        raw
    }
}

private const val ISO_SECONDS_LENGTH = 19