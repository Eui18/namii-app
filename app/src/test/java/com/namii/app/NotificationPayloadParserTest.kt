package com.namii.app

import com.namii.app.core.notifications.data.NotificationPayloadParser
import com.namii.app.core.notifications.domain.model.IncomingPushParser
import com.namii.app.core.notifications.domain.model.NotificationDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPayloadParserTest {

    @Test
    fun parsesValidContactMessagePayload() {
        val data = mapOf(
            "type" to "CONTACT_MESSAGE",
            "establishmentId" to "14",
            "messageId" to "87"
        )

        val destination = NotificationPayloadParser.parseDataMap(data)

        assertTrue(destination is NotificationDestination.ContactMessages)
        val contact = destination as NotificationDestination.ContactMessages
        assertEquals(14, contact.establishmentId)
        assertEquals(87, contact.messageId)
    }

    @Test
    fun nonNumericOrMissingIdsBecomeNullWithoutFailing() {
        val data = mapOf(
            "type" to "CONTACT_MESSAGE",
            "establishmentId" to "abc",
            "messageId" to ""
        )

        val destination = NotificationPayloadParser.parseDataMap(data)

        assertTrue(destination is NotificationDestination.ContactMessages)
        val contact = destination as NotificationDestination.ContactMessages
        assertNull(contact.establishmentId)
        assertNull(contact.messageId)
    }

    @Test
    fun unknownTypeOrEmptyPayloadReturnsNull() {
        val unknown = NotificationPayloadParser.parseDataMap(
            mapOf("type" to "PROMO_ALERT", "establishmentId" to "5")
        )
        val missingType = NotificationPayloadParser.parseDataMap(
            mapOf("establishmentId" to "5")
        )
        val empty = NotificationPayloadParser.parseDataMap(emptyMap())
        val nullMap = NotificationPayloadParser.parseDataMap(null)

        assertNull(unknown)
        assertNull(missingType)
        assertNull(empty)
        assertNull(nullMap)
    }

    @Test
    fun parsesContactNotificationFromNotificationBlockOrDataOnlyPayload() {
        val dataWithNotification = mapOf(
            "type" to "CONTACT_MESSAGE",
            "establishmentId" to "21",
            "messageId" to "9"
        )
        val fromBlock = IncomingPushParser.parseContactNotification(
            data = dataWithNotification,
            notificationTitle = "Nuevo mensaje en tu negocio",
            notificationBody = "Juan: ¿Tienen servicio hoy?"
        )
        assertEquals("Nuevo mensaje en tu negocio", fromBlock?.title)
        assertEquals("Juan: ¿Tienen servicio hoy?", fromBlock?.body)
        assertEquals(21, fromBlock?.destination?.establishmentId)
        assertEquals(9, fromBlock?.destination?.messageId)

        val dataOnly = mapOf(
            "type" to "CONTACT_MESSAGE",
            "establishmentId" to "22",
            "messageId" to "10",
            "title" to "Consulta recibida",
            "body" to "Ana preguntó por horarios"
        )
        val fromDataOnly = IncomingPushParser.parseContactNotification(
            data = dataOnly,
            notificationTitle = null,
            notificationBody = null
        )
        assertEquals("Consulta recibida", fromDataOnly?.title)
        assertEquals("Ana preguntó por horarios", fromDataOnly?.body)
        assertEquals(22, fromDataOnly?.destination?.establishmentId)
        assertEquals(10, fromDataOnly?.destination?.messageId)

        val missingBody = IncomingPushParser.parseContactNotification(
            data = dataWithNotification,
            notificationTitle = "Título",
            notificationBody = null
        )
        assertNull(missingBody)
    }
}
