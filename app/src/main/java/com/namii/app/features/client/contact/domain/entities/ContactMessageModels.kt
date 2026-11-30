package com.namii.app.features.client.contact.domain.entities

data class ContactMessageInput(
    val establishmentId: Int,
    val name: String,
    val email: String,
    val message: String
)

object ContactMessageValidators {
    const val NAME_MIN = 2
    const val NAME_MAX = 80
    const val EMAIL_MAX = 120
    const val MESSAGE_MIN = 10
    const val MESSAGE_MAX = 500

    private val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun validateName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Ingresa tu nombre"
            trimmed.length < NAME_MIN || trimmed.length > NAME_MAX ->
                "El nombre debe tener entre $NAME_MIN y $NAME_MAX caracteres"
            else -> null
        }
    }

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Ingresa tu correo electrónico"
            trimmed.length > EMAIL_MAX || !emailRegex.matches(trimmed) ->
                "Ingresa un correo electrónico válido"
            else -> null
        }
    }

    fun validateMessage(message: String): String? {
        val trimmed = message.trim()
        return when {
            trimmed.isEmpty() -> "Escribe tu mensaje"
            trimmed.length < MESSAGE_MIN -> "El mensaje debe tener al menos $MESSAGE_MIN caracteres"
            trimmed.length > MESSAGE_MAX -> "El mensaje no puede superar $MESSAGE_MAX caracteres"
            else -> null
        }
    }
}