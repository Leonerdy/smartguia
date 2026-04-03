package com.anselmo.smartguia.auth.state

import androidx.annotation.StringRes

sealed interface ForgotPasswordUiEvent {
    data class ShowError(@StringRes val messageRes: Int) : ForgotPasswordUiEvent
}
