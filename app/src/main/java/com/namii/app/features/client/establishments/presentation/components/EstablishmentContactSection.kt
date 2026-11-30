package com.namii.app.features.client.establishments.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.namii.app.BuildConfig
import com.namii.app.core.intents.ContactIntents
import com.namii.app.features.client.contact.domain.entities.ContactMessageValidators
import com.namii.app.features.client.contact.presentation.viewmodels.ContactFormUiState
import com.namii.app.features.client.contact.presentation.viewmodels.ContactFormViewModel
import com.namii.app.features.client.establishments.domain.entities.Establishment
import com.namii.app.ui.theme.BorderLight
import com.namii.app.ui.theme.CacaoDark
import com.namii.app.ui.theme.DuraznoLight
import com.namii.app.ui.theme.ErrorRed
import com.namii.app.ui.theme.PureWhite
import com.namii.app.ui.theme.TextoPrincipal
import com.namii.app.ui.theme.TextoSecundario

@Composable
fun EstablishmentContactSection(
    establishment: Establishment,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ContactFormViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hasPhone = establishment.phone.isNotBlank()
    val supportEmail = BuildConfig.CONTACT_EMAIL
    val hasEmail = supportEmail.isNotBlank()

    LaunchedEffect(state.wasSent) {
        if (state.wasSent) onShowMessage("Mensaje enviado correctamente")
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Contáctame",
            style = MaterialTheme.typography.titleMedium,
            color = TextoPrincipal,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (hasPhone || hasEmail) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (hasPhone) {
                    ContactButton(
                        label = "Llamar",
                        icon = Icons.Rounded.Call,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (!ContactIntents.dial(context, establishment.phone)) {
                                onShowMessage("No hay una aplicación de teléfono disponible")
                            }
                        }
                    )
                    ContactButton(
                        label = "WhatsApp",
                        icon = Icons.Rounded.Chat,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val message = "Hola, vi ${establishment.name} en Ñamii y me gustaría obtener información."
                            if (!ContactIntents.whatsApp(context, establishment.phone, message)) {
                                onShowMessage("No se pudo abrir WhatsApp en este dispositivo")
                            }
                        }
                    )
                }
                if (hasEmail) {
                    ContactButton(
                        label = "Correo",
                        icon = Icons.Rounded.Email,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val sent = ContactIntents.email(
                                context = context,
                                to = supportEmail,
                                subject = "Consulta sobre ${establishment.name}",
                                body = "Hola, quisiera solicitar información acerca de ${establishment.name}."
                            )
                            if (!sent) {
                                onShowMessage("No hay una aplicación de correo disponible")
                            }
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        ContactMessageForm(
            state = state,
            onNameChange = viewModel::onNameChange,
            onEmailChange = viewModel::onEmailChange,
            onMessageChange = viewModel::onMessageChange,
            onSend = { viewModel.send(establishment.id) },
            onNewMessage = viewModel::startNewMessage
        )
    }
}

@Composable
private fun ContactMessageForm(
    state: ContactFormUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onMessageChange: (String) -> Unit,
    onSend: () -> Unit,
    onNewMessage: () -> Unit
) {
    when {
        !state.isAuthenticated -> {
            Text(
                text = "Inicia sesión como cliente para enviarle un mensaje al negocio.",
                fontSize = 12.sp,
                color = TextoSecundario
            )
        }

        !state.isClient -> Unit

        state.wasSent -> {
            Surface(
                color = DuraznoLight,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "¡Mensaje enviado!",
                        fontWeight = FontWeight.Bold,
                        color = TextoPrincipal
                    )
                    Text(
                        text = "El negocio recibió tu mensaje.",
                        fontSize = 12.sp,
                        color = TextoSecundario
                    )
                    TextButton(onClick = onNewMessage) {
                        Text(text = "Enviar otro mensaje", color = CacaoDark)
                    }
                }
            }
        }

        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = { Text("Nombre") },
                    singleLine = true,
                    enabled = !state.isSending,
                    isError = state.nameError != null,
                    supportingText = { state.nameError?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.email,
                    onValueChange = onEmailChange,
                    label = { Text("Correo electrónico") },
                    singleLine = true,
                    enabled = !state.isSending,
                    isError = state.emailError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    supportingText = { state.emailError?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.message,
                    onValueChange = onMessageChange,
                    label = { Text("Mensaje") },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !state.isSending,
                    isError = state.messageError != null,
                    supportingText = {
                        Text(
                            state.messageError
                                ?: "${state.message.length}/${ContactMessageValidators.MESSAGE_MAX}"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                state.errorMessage?.let { error ->
                    Text(text = error, fontSize = 12.sp, color = ErrorRed)
                }

                Button(
                    onClick = onSend,
                    enabled = !state.isSending,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CacaoDark,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.isSending) {
                        CircularProgressIndicator(
                            color = PureWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = if (state.errorMessage != null) "Reintentar" else "Enviar mensaje",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = CacaoDark,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = CacaoDark,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}