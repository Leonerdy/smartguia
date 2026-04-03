package com.anselmo.smartguia.auth.state

sealed interface ProfileUiEvent {
    data object SignedOut : ProfileUiEvent
    data class ShowError(val message: String) : ProfileUiEvent
}
