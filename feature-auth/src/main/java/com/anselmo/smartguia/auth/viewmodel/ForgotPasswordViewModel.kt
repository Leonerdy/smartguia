package com.anselmo.smartguia.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anselmo.smartguia.auth.state.ForgotPasswordUiEvent
import com.anselmo.smartguia.auth.state.ForgotPasswordUiState
import com.anselmo.smartguia.domain.error.AuthError
import com.anselmo.smartguia.domain.usecase.ForgotPasswordUseCase
import com.anselmo.smartguia.domain.validation.EmailValidator
import com.anselmo.smartguia.feature.auth.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val forgotPasswordUseCase: ForgotPasswordUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ForgotPasswordUiState())
    val state: StateFlow<ForgotPasswordUiState> = _state.asStateFlow()

    private val _events = Channel<ForgotPasswordUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onEmailChanged(email: String) {
        _state.update { it.copy(email = email, emailError = null) }
    }

    fun sendResetLink() {
        if (_state.value.isLoading) return

        val email = _state.value.email.trim()

        if (!EmailValidator.isValid(email)) {
            _state.update { it.copy(emailError = R.string.error_invalid_email) }
            return
        }

        _state.update { it.copy(isLoading = true, emailError = null) }

        viewModelScope.launch {
            forgotPasswordUseCase(email)
                .onSuccess {
                    _state.update { it.copy(isLoading = false, emailSent = true) }
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false) }
                    _events.trySend(ForgotPasswordUiEvent.ShowError(mapErrorToRes(error)))
                }
        }
    }

    private fun mapErrorToRes(error: Throwable): Int = when (error) {
        is AuthError.NetworkError -> R.string.error_network
        else -> R.string.error_unknown
    }
}
