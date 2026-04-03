package com.anselmo.smartguia.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anselmo.smartguia.auth.state.AuthUiEvent
import com.anselmo.smartguia.auth.state.AuthUiState
import com.anselmo.smartguia.domain.error.AuthError
import com.anselmo.smartguia.domain.usecase.SignInWithEmailUseCase
import com.anselmo.smartguia.domain.usecase.SignInWithGoogleUseCase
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
import java.util.UUID
import javax.inject.Inject

/**
 * Owns the authentication sign-in flow for both email/password and Google Sign-In.
 *
 * Responsibility is narrow: handle sign-in actions and emit one-shot navigation/error
 * events. It does NOT check whether the user is already authenticated — that decision
 * belongs exclusively to [MainViewModel].
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val signInWithGoogle: SignInWithGoogleUseCase,
    private val signInWithEmail: SignInWithEmailUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    private val _events = Channel<AuthUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onEmailChanged(email: String) {
        _state.update { it.copy(email = email, emailError = null) }
    }

    fun onPasswordChanged(password: String) {
        _state.update { it.copy(password = password, passwordError = null) }
    }

    fun signInWithEmail() {
        val current = _state.value
        if (current.isLoading || current.isGoogleLoading) return

        val email = current.email.trim()
        val password = current.password

        // Single atomic validation emission
        val emailError = if (!EmailValidator.isValid(email)) R.string.error_invalid_email else null
        val passwordError = if (password.isBlank()) R.string.error_password_required else null

        if (emailError != null || passwordError != null) {
            _state.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }

        _state.update { it.copy(isLoading = true, emailError = null, passwordError = null) }

        viewModelScope.launch {
            signInWithEmail(email, password)
                .onSuccess {
                    _state.update { it.copy(isLoading = false, password = "") }
                    _events.trySend(AuthUiEvent.NavigateToHealth)
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false) }
                    _events.trySend(AuthUiEvent.ShowError(mapErrorToRes(error)))
                }
        }
    }

    fun signInWithGoogle() {
        if (_state.value.isLoading || _state.value.isGoogleLoading) return
        _state.update { it.copy(isGoogleLoading = true) }

        viewModelScope.launch {
            val nonce = UUID.randomUUID().toString()
            signInWithGoogle(nonce)
                .onSuccess {
                    _state.update { it.copy(isGoogleLoading = false) }
                    _events.trySend(AuthUiEvent.NavigateToHealth)
                }
                .onFailure { error ->
                    _state.update { it.copy(isGoogleLoading = false) }
                    _events.trySend(AuthUiEvent.ShowError(mapErrorToRes(error)))
                }
        }
    }

    private fun mapErrorToRes(error: Throwable): Int = when (error) {
        is AuthError.InvalidCredentials -> R.string.error_invalid_credentials
        is AuthError.NetworkError -> R.string.error_network
        is AuthError.Cancelled -> R.string.error_unknown
        is AuthError.NoCredentialFound -> R.string.error_unknown
        else -> R.string.error_unknown
    }
}
