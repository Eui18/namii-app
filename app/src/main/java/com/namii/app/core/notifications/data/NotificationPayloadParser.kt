package com.namii.app.core.notifications.data

import android.os.Bundle
import com.namii.app.core.notifications.domain.model.IncomingPushParser
import com.namii.app.core.notifications.domain.model.NotificationDestination

object NotificationConstants {
    const val CHANNEL_ID = "contact_messages"
    const val CHANNEL_NAME = "Mensajes de clientes"
    const val CHANNEL_DESCRIPTION = "Avisos cuando un cliente envía un mensaje de contacto a tu negocio"

    const val TYPE_CONTACT_MESSAGE = IncomingPushParser.TYPE_CONTACT_MESSAGE

    const val KEY_TYPE = IncomingPushParser.KEY_TYPE
    const val KEY_ESTABLISHMENT_ID = IncomingPushParser.KEY_ESTABLISHMENT_ID
    const val KEY_MESSAGE_ID = IncomingPushParser.KEY_MESSAGE_ID
}

object NotificationPayloadParser {

    fun parseDataMap(data: Map<String, String?>?): NotificationDestination? {
        return IncomingPushParser.parseDestination(data)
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
