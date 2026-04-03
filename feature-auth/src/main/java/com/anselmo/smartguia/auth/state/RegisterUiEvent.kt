package com.anselmo.smartguia.auth.state

import androidx.annotation.StringRes

sealed interface RegisterUiEvent {
    data object NavigateToHealth : RegisterUiEvent
    data class ShowError(@StringRes val messageRes: Int) : RegisterUiEvent
}
