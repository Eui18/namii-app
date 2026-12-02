package com.namii.app.features.client.establishments.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.namii.app.R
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

    var isFormOpen by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(state.wasSent) {
        if (state.wasSent) {
            isFormOpen = false
            onShowMessage(
                context.getString(R.string.contact_sent_notification)
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {

        Text(
            text = stringResource(R.string.contact_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = TextoPrincipal,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ContactOption(
                label = stringResource(R.string.contact_call_establishment),
                icon = Icons.Rounded.Call,
                enabled = hasPhone,
                onClick = {
                    if (!ContactIntents.dial(context, establishment.phone)) {
                        onShowMessage(
                            context.getString(R.string.contact_no_phone_app)
                        )
                    }
                }
            )

            ContactOption(
                label = stringResource(R.string.contact_whatsapp),
                icon = Icons.Rounded.Chat,
                enabled = hasPhone,
                onClick = {
                    val message = context.getString(
                        R.string.contact_whatsapp_prefill,
                        establishment.name
                    )

                    if (!ContactIntents.whatsApp(
                            context,
                            establishment.phone,
                            message
                        )
                    ) {
                        onShowMessage(
                            context.getString(R.string.contact_whatsapp_unavailable)
                        )
                    }
                }
            )

            ContactOption(
                label = stringResource(R.string.contact_send_message),
                icon = Icons.Rounded.Email,
                enabled = !state.wasSent,
                trailingIcon = if (isFormOpen) {
                    Icons.Rounded.ExpandLess
                } else {
                    Icons.Rounded.ExpandMore
                },
                onClick = {
                    isFormOpen = !isFormOpen
                }
            )
        }

        AnimatedVisibility(
            visible = isFormOpen || state.wasSent
        ) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))

                ContactMessageForm(
                    state = state,
                    onNameChange = viewModel::onNameChange,
                    onEmailChange = viewModel::onEmailChange,
                    onMessageChange = viewModel::onMessageChange,
                    onSend = {
                        viewModel.send(establishment.id)
                    },
                    onNewMessage = {
                        viewModel.startNewMessage()
                        isFormOpen = true
                    }
                )
            }
        }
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
                text = stringResource(R.string.contact_login_required),
                fontSize = 12.sp,
                color = TextoSecundario
            )
        }

        !state.isClient -> {
            Text(
                text = stringResource(R.string.contact_client_only),
                fontSize = 12.sp,
                color = TextoSecundario
            )
        }

        state.wasSent -> {
            Surface(
                color = DuraznoLight,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.contact_success_title),
                        fontWeight = FontWeight.Bold,
                        color = TextoPrincipal
                    )

                    Text(
                        text = stringResource(R.string.contact_success_description),
                        fontSize = 12.sp,
                        color = TextoSecundario
                    )

                    TextButton(onClick = onNewMessage) {
                        Text(
                            text = stringResource(R.string.contact_send_another),
                            color = CacaoDark
                        )
                    }
                }
            }
        }

        else -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = {
                        Text(stringResource(R.string.contact_name_label))
                    },
                    singleLine = true,
                    enabled = !state.isSending,
                    isError = state.nameError != null,
                    supportingText = {
                        state.nameError?.let { Text(it) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.email,
                    onValueChange = onEmailChange,
                    label = {
                        Text(stringResource(R.string.contact_email_label))
                    },
                    singleLine = true,
                    enabled = !state.isSending,
                    isError = state.emailError != null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    ),
                    supportingText = {
                        state.emailError?.let { Text(it) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.message,
                    onValueChange = onMessageChange,
                    label = {
                        Text(stringResource(R.string.contact_message_label))
                    },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !state.isSending,
                    isError = state.messageError != null,
                    supportingText = {
                        Text(
                            state.messageError
                                ?: stringResource(
                                    R.string.contact_message_character_count,
                                    state.message.length,
                                    ContactMessageValidators.MESSAGE_MAX
                                )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                state.errorMessage?.let { error ->
                    Text(
                        text = error,
                        fontSize = 12.sp,
                        color = ErrorRed
                    )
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
                            text = stringResource(
                                if (state.errorMessage != null) {
                                    R.string.contact_retry_button
                                } else {
                                    R.string.contact_send_button
                                }
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactOption(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) CacaoDark else TextoSecundario,
            modifier = Modifier.size(18.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = label,
            color = if (enabled) CacaoDark else TextoSecundario,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )

        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = if (enabled) CacaoDark else TextoSecundario,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}