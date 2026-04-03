package com.anselmo.smartguia.domain.usecase

import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.repository.AuthRepository
import javax.inject.Inject

class SignInWithEmailUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): Result<AuthUser> =
        repository.signInWithEmail(email, password)
}
