package com.namii.app

import com.namii.app.core.notifications.data.NotificationPayloadParser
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
}
