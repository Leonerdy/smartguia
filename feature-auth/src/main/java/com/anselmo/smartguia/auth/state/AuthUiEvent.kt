package com.anselmo.smartguia.auth.state

import androidx.annotation.StringRes

sealed interface AuthUiEvent {
    data object NavigateToHealth : AuthUiEvent
    data class ShowError(@StringRes val messageRes: Int) : AuthUiEvent
}
