package com.namii.app.core.notifications.data

import android.os.Bundle
import com.namii.app.core.notifications.domain.model.NotificationDestination

object NotificationPayloadParser {

    fun parseDataMap(data: Map<String, String?>?): NotificationDestination? {
        if (data.isNullOrEmpty()) return null
        val type = data[NotificationConstants.KEY_TYPE]?.trim()
        return when (type) {
            NotificationConstants.TYPE_CONTACT_MESSAGE -> {
                NotificationDestination.ContactMessages(
                    establishmentId = data[NotificationConstants.KEY_ESTABLISHMENT_ID]?.trim()?.toIntOrNull(),
                    messageId = data[NotificationConstants.KEY_MESSAGE_ID]?.trim()?.toIntOrNull()
                )
            }
            else -> null
        }
    }

    fun parseIntentExtras(extras: Bundle?): NotificationDestination? {
        if (extras == null || extras.isEmpty) return null
        val map = buildMap {
            put(NotificationConstants.KEY_TYPE, extras.readExtraString(NotificationConstants.KEY_TYPE))
            put(
                NotificationConstants.KEY_ESTABLISHMENT_ID,
                extras.readExtraString(NotificationConstants.KEY_ESTABLISHMENT_ID)
            )
            put(
                NotificationConstants.KEY_MESSAGE_ID,
                extras.readExtraString(NotificationConstants.KEY_MESSAGE_ID)
            )
        }
        return parseDataMap(map)
    }

    private fun Bundle.readExtraString(key: String): String? {
        if (!containsKey(key)) return null
        @Suppress("DEPRECATION")
        return get(key)?.toString()
    }
}
