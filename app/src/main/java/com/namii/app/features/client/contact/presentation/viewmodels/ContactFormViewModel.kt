package com.namii.app.features.client.contact.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.namii.app.features.auth.domain.entities.AuthSession
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.domain.usecases.ObserveSessionUseCase
import com.namii.app.features.client.contact.domain.entities.ContactMessageInput
import com.namii.app.features.client.contact.domain.entities.ContactMessageValidators
import com.namii.app.features.client.contact.domain.usecases.SendContactMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContactFormUiState(
    val name: String = "",
    val email: String = "",
    val message: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val messageError: String? = null,
    val isAuthenticated: Boolean = false,
    val isClient: Boolean = false,
    val isSending: Boolean = false,
    val wasSent: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class ContactFormViewModel @Inject constructor(
    private val observeSessionUseCase: ObserveSessionUseCase,
    private val sendContactMessageUseCase: SendContactMessageUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        applySession(observeSessionUseCase().value, ContactFormUiState())
    )
    val uiState: StateFlow<ContactFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeSessionUseCase().collect { session ->
                _uiState.update { applySession(session, it) }
            }
        }
    }

    private fun applySession(session: AuthSession?, base: ContactFormUiState): ContactFormUiState {
        return base.copy(
            isAuthenticated = session != null,
            isClient = session?.user?.role == UserRole.CLIENTE,
            name = if (base.name.isBlank()) session?.user?.name.orEmpty() else base.name,
            email = if (base.email.isBlank()) session?.user?.email.orEmpty() else base.email
        )
    }

    fun onNameChange(value: String) {
        _uiState.update {
            it.copy(
                name = value.take(ContactMessageValidators.NAME_MAX),
                nameError = null,
                errorMessage = null
            )
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(
                email = value.take(ContactMessageValidators.EMAIL_MAX),
                emailError = null,
                errorMessage = null
            )
        }
    }

    fun onMessageChange(value: String) {
        _uiState.update {
            it.copy(
                message = value.take(ContactMessageValidators.MESSAGE_MAX),
                messageError = null,
                errorMessage = null
            )
        }
    }

    fun startNewMessage() {
        _uiState.update { it.copy(wasSent = false, errorMessage = null) }
    }

    fun send(establishmentId: Int) {
        val current = _uiState.value
        if (current.isSending) return

        val nameError = ContactMessageValidators.validateName(current.name)
        val emailError = ContactMessageValidators.validateEmail(current.email)
        val messageError = ContactMessageValidators.validateMessage(current.message)
        if (nameError != null || emailError != null || messageError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    emailError = emailError,
                    messageError = messageError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, errorMessage = null) }
            sendContactMessageUseCase(
                ContactMessageInput(
                    establishmentId = establishmentId,
                    name = current.name,
                    email = current.email,
                    message = current.message
                )
            ).fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(isSending = false, message = "", wasSent = true)
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            isSending = false,
                            errorMessage = err.message ?: "No se pudo enviar el mensaje"
                        )
                    }
                }
            )
        }
    }
}