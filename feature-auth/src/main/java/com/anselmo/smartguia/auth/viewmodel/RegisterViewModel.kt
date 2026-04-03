package com.anselmo.smartguia.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anselmo.smartguia.auth.state.RegisterUiEvent
import com.anselmo.smartguia.auth.state.RegisterUiState
import com.anselmo.smartguia.domain.error.AuthError
import com.anselmo.smartguia.domain.usecase.RegisterUseCase
import com.anselmo.smartguia.domain.validation.EmailValidator
import com.anselmo.smartguia.domain.validation.PasswordValidator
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
class RegisterViewModel @Inject constructor(
    private val registerUseCase: RegisterUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    private val _events = Channel<RegisterUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onNameChanged(name: String) {
        _state.update { it.copy(name = name, nameError = null) }
    }

    fun onEmailChanged(email: String) {
        _state.update { it.copy(email = email, emailError = null) }
    }

    fun onPasswordChanged(password: String) {
        _state.update { it.copy(password = password, passwordError = null) }
    }

    fun onConfirmPasswordChanged(confirmPassword: String) {
        _state.update { it.copy(confirmPassword = confirmPassword, confirmPasswordError = null) }
    }

    fun register() {
        if (_state.value.isLoading) return

        val current = _state.value
        val name = current.name.trim()
        val email = current.email.trim()
        val password = current.password
        val confirmPassword = current.confirmPassword

        // Single atomic validation emission
        val nameError = if (name.isBlank()) R.string.error_name_required else null
        val emailError = if (!EmailValidator.isValid(email)) R.string.error_invalid_email else null
        val passwordError = if (!PasswordValidator.isValid(password)) R.string.error_password_weak else null
        val confirmPasswordError = if (password != confirmPassword) R.string.error_passwords_mismatch else null

        if (nameError != null || emailError != null || passwordError != null || confirmPasswordError != null) {
            _state.update {
                it.copy(
                    nameError = nameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError,
                )
            }
            return
        }

        _state.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            registerUseCase(name, email, password)
                .onSuccess {
                    _state.update { it.copy(isLoading = false, password = "", confirmPassword = "") }
                    _events.trySend(RegisterUiEvent.NavigateToHealth)
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false) }
                    _events.trySend(RegisterUiEvent.ShowError(mapErrorToRes(error)))
                }
        }
    }

    private fun mapErrorToRes(error: Throwable): Int = when (error) {
        is AuthError.EmailAlreadyInUse -> R.string.error_email_already_in_use
        is AuthError.WeakPassword -> R.string.error_password_weak
        is AuthError.NetworkError -> R.string.error_network
        else -> R.string.error_unknown
    }
}
