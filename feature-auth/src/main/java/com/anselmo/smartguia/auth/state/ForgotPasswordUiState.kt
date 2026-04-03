package com.anselmo.smartguia.auth.state

import androidx.annotation.StringRes

data class ForgotPasswordUiState(
    val email: String = "",
    val isLoading: Boolean = false,
    val emailSent: Boolean = false,
    @StringRes val emailError: Int? = null,
)
