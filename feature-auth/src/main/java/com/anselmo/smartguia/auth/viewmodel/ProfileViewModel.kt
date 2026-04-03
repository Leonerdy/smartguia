package com.anselmo.smartguia.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anselmo.smartguia.auth.state.ProfileUiEvent
import com.anselmo.smartguia.auth.state.ProfileUiState
import com.anselmo.smartguia.domain.usecase.GetCurrentUserUseCase
import com.anselmo.smartguia.domain.usecase.SignOutUseCase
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
class ProfileViewModel @Inject constructor(
    private val getCurrentUser: GetCurrentUserUseCase,
    private val signOut: SignOutUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<ProfileUiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        loadUser()
    }

    private fun loadUser() {
        viewModelScope.launch {
            val user = getCurrentUser()
            _uiState.update { it.copy(isLoading = false, user = user) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            signOut.invoke()
            _events.send(ProfileUiEvent.SignedOut)
        }
    }
}
