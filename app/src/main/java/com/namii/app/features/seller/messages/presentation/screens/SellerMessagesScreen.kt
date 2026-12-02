package com.namii.app.features.seller.messages.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.namii.app.core.intents.ContactIntents
import com.namii.app.core.ui.components.EmptyStateBox
import com.namii.app.core.ui.components.ErrorStateBox
import com.namii.app.core.ui.components.LoadingStateBox
import com.namii.app.features.seller.messages.domain.entities.ReceivedContactMessage
import com.namii.app.features.seller.messages.presentation.viewmodels.SellerMessagesViewModel
import com.namii.app.ui.theme.BorderLight
import com.namii.app.ui.theme.DuraznoClear
import com.namii.app.ui.theme.DuraznoLight
import com.namii.app.ui.theme.NaranjaTostado
import com.namii.app.ui.theme.PureWhite
import com.namii.app.ui.theme.SellerCacaoInk
import com.namii.app.ui.theme.SellerSoftBrown

@Composable
fun SellerMessagesScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: SellerMessagesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Atrás",
                    tint = SellerCacaoInk
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mensajes recibidos",
                    style = MaterialTheme.typography.titleLarge,
                    color = SellerCacaoInk
                )
                Text(
                    text = if (state.total > 0) {
                        "${state.total} mensajes de clientes"
                    } else {
                        "Consultas que te envían los clientes"
                    },
                    fontSize = 12.sp,
                    color = SellerSoftBrown
                )
            }
        }

        when {
            state.isLoading -> LoadingStateBox()
            state.errorMessage != null -> ErrorStateBox(
                message = state.errorMessage!!,
                onRetry = viewModel::loadFirstPage
            )
            state.messages.isEmpty() -> EmptyStateBox(
                icon = Icons.Rounded.Email,
                title = "Aún no tienes mensajes",
                subtitle = "Cuando un cliente use «Contáctame» en tu negocio, lo verás aquí.",
                iconTint = NaranjaTostado,
                containerColor = DuraznoClear
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(state.messages, key = { it.id }) { message ->
                    ReceivedMessageCard(
                        message = message,
                        onReply = {
                            val opened = ContactIntents.email(
                                context = context,
                                to = message.email,
                                subject = "Respuesta a tu mensaje en Ñamii",
                                body = ""
                            )
                            if (!opened) {
                                onShowMessage("No hay una aplicación de correo disponible")
                            }
                        }
                    )
                }
                item {
                    when {
                        state.isLoadingMore -> LoadingMoreIndicator()
                        state.loadMoreError != null -> TextButton(
                            onClick = viewModel::loadMore,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${state.loadMoreError} · Reintentar",
                                color = NaranjaTostado,
                                fontSize = 12.sp
                            )
                        }
                        state.hasMore -> TextButton(
                            onClick = viewModel::loadMore,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Cargar más mensajes",
                                color = NaranjaTostado,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingMoreIndicator() {
    Text(
        text = "Cargando…",
        fontSize = 12.sp,
        color = SellerSoftBrown,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    )
}

@Composable
private fun ReceivedMessageCard(
    message: ReceivedContactMessage,
    onReply: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DuraznoLight,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = message.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = SellerCacaoInk,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = message.receivedAtLabel,
                    fontSize = 11.sp,
                    color = SellerSoftBrown
                )
            }
            Text(
                text = message.email,
                fontSize = 12.sp,
                color = SellerSoftBrown
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message.message,
                fontSize = 14.sp,
                color = SellerCacaoInk
            )
            TextButton(onClick = onReply) {
                Text(
                    text = "Responder por correo",
                    color = NaranjaTostado,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}