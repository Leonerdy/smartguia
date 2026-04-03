package com.anselmo.smartguia.domain.usecase

import com.anselmo.smartguia.domain.error.AuthError
import com.anselmo.smartguia.domain.fake.FakeAuthRepository
import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.model.UserId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class RegisterUseCaseTest {

    private lateinit var repository: FakeAuthRepository
    private lateinit var useCase: RegisterUseCase

    @Before
    fun setUp() {
        repository = FakeAuthRepository()
        useCase = RegisterUseCase(repository)
    }

    @Test
    fun `returns AuthUser on successful registration`() = runTest {
        val user = AuthUser(
            id = UserId("uid-789"),
            email = "new@example.com",
            displayName = "New User",
        )
        repository.setRegisterResult(Result.success(user))

        val result = useCase("New User", "new@example.com", "securePass1")

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()).isEqualTo(user)
    }

    @Test
    fun `returns EmailAlreadyInUse when email is taken`() = runTest {
        repository.setRegisterResult(Result.failure(AuthError.EmailAlreadyInUse))

        val result = useCase("User", "taken@example.com", "password123")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf(AuthError.EmailAlreadyInUse::class.java)
    }

    @Test
    fun `returns WeakPassword when password does not meet requirements`() = runTest {
        repository.setRegisterResult(Result.failure(AuthError.WeakPassword))

        val result = useCase("User", "user@example.com", "123")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf(AuthError.WeakPassword::class.java)
    }

    @Test
    fun `returns NetworkError on connection failure`() = runTest {
        val cause = RuntimeException("no internet")
        repository.setRegisterResult(Result.failure(AuthError.NetworkError(cause)))

        val result = useCase("User", "user@example.com", "password123")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf(AuthError.NetworkError::class.java)
    }
}
