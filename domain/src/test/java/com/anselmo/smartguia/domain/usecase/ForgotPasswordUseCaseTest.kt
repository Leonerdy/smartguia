package com.anselmo.smartguia.domain.usecase

import com.anselmo.smartguia.domain.error.AuthError
import com.anselmo.smartguia.domain.fake.FakeAuthRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class ForgotPasswordUseCaseTest {

    private lateinit var repository: FakeAuthRepository
    private lateinit var useCase: ForgotPasswordUseCase

    @Before
    fun setUp() {
        repository = FakeAuthRepository()
        useCase = ForgotPasswordUseCase(repository)
    }

    @Test
    fun `returns success when reset link is sent`() = runTest {
        repository.setForgotPasswordResult(Result.success(Unit))

        val result = useCase("user@example.com")

        assertThat(result.isSuccess).isTrue()
    }

    @Test
    fun `returns Unknown on unexpected server error`() = runTest {
        repository.setForgotPasswordResult(
            Result.failure(AuthError.Unknown(RuntimeException("500")))
        )

        val result = useCase("user@example.com")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf(AuthError.Unknown::class.java)
    }

    @Test
    fun `returns NetworkError on connection failure`() = runTest {
        val cause = RuntimeException("no internet")
        repository.setForgotPasswordResult(Result.failure(AuthError.NetworkError(cause)))

        val result = useCase("user@example.com")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf(AuthError.NetworkError::class.java)
    }
}
