package com.anselmo.smartguia.domain.usecase

import com.anselmo.smartguia.domain.error.AuthError
import com.anselmo.smartguia.domain.fake.FakeAuthRepository
import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.model.UserId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class SignInWithEmailUseCaseTest {

    private lateinit var repository: FakeAuthRepository
    private lateinit var useCase: SignInWithEmailUseCase

    @Before
    fun setUp() {
        repository = FakeAuthRepository()
        useCase = SignInWithEmailUseCase(repository)
    }

    @Test
    fun `returns AuthUser on successful email sign-in`() = runTest {
        val user = AuthUser(
            id = UserId("uid-456"),
            email = "user@example.com",
            displayName = "Test User",
        )
        repository.setSignInWithEmailResult(Result.success(user))

        val result = useCase("user@example.com", "password123")

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrNull()).isEqualTo(user)
    }

    @Test
    fun `returns InvalidCredentials when email or password is wrong`() = runTest {
        repository.setSignInWithEmailResult(Result.failure(AuthError.InvalidCredentials))

        val result = useCase("wrong@example.com", "wrongpassword")

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf(AuthError.InvalidCredentials::class.java)
    }

    @Test
    fun `returns NetworkError on connection failure`() = runTest {
        val cause = RuntimeException("timeout")
        repository.setSignInWithEmailResult(Result.failure(AuthError.NetworkError(cause)))

        val result = useCase("user@example.com", "password123")

        assertThat(result.isFailure).isTrue()
        val error = result.exceptionOrNull()
        assertThat(error).isInstanceOf(AuthError.NetworkError::class.java)
        assertThat((error as AuthError.NetworkError).originalCause).isEqualTo(cause)
    }
}
