package com.namii.app.core.intents

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

object ContactIntents {

    fun dial(context: Context, phone: String): Boolean {
        val number = phone.filter { it.isDigit() || it == '+' }
        if (number.isBlank()) return false
        return start(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    }

    fun email(context: Context, to: String, subject: String, body: String): Boolean {
        if (to.isBlank()) return false
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        return start(context, intent)
    }

    fun whatsApp(context: Context, phone: String, message: String): Boolean {
        val digits = phone.filter { it.isDigit() }
        if (digits.length !in MIN_WHATSAPP_DIGITS..MAX_WHATSAPP_DIGITS) return false
        // Los números nacionales de 10 dígitos se completan con la lada de México.
        val international = if (digits.length == MEXICO_LOCAL_LENGTH) "52$digits" else digits
        val uri = Uri.parse("https://wa.me/$international?text=${Uri.encode(message)}")
        return start(context, Intent(Intent.ACTION_VIEW, uri))
    }

    private fun start(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    private const val MEXICO_LOCAL_LENGTH = 10
    private const val MIN_WHATSAPP_DIGITS = 10
    private const val MAX_WHATSAPP_DIGITS = 15
}