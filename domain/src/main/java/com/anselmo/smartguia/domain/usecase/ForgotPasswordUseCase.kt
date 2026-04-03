package com.anselmo.smartguia.domain.usecase

import com.anselmo.smartguia.domain.repository.AuthRepository
import javax.inject.Inject

class ForgotPasswordUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String): Result<Unit> =
        repository.forgotPassword(email)
}
