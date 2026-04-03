package com.anselmo.smartguia.auth.state

import com.anselmo.smartguia.domain.model.AuthUser

data class ProfileUiState(
    val isLoading: Boolean = true,
    val user: AuthUser? = null,
    val errorMessage: String? = null,
)
