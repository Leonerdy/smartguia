package com.anselmo.smartguia.auth.viewmodel

import app.cash.turbine.test
import com.anselmo.smartguia.auth.state.AuthUiEvent
import com.anselmo.smartguia.auth.state.AuthUiState
import com.anselmo.smartguia.domain.error.AuthError
import com.anselmo.smartguia.domain.fake.FakeAuthRepository
import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.model.UserId
import com.anselmo.smartguia.domain.usecase.SignInWithEmailUseCase
import com.anselmo.smartguia.domain.usecase.SignInWithGoogleUseCase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeAuthRepository

    private val testUser = AuthUser(
        id = UserId("uid-123"),
        email = "user@test.com",
        displayName = "Test User",
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeAuthRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = AuthViewModel(
        signInWithGoogle = SignInWithGoogleUseCase(repository),
        signInWithEmail = SignInWithEmailUseCase(repository),
    )

    @Test
    fun `initial state is idle — empty fields, not loading`() {
        assertThat(createViewModel().state.value).isEqualTo(AuthUiState())
    }

    // --- Google Sign-In ---

    @Test
    fun `signInWithGoogle sets isGoogleLoading true while in flight`() = runTest {
        repository.setSignInSuccess(testUser)
        val viewModel = createViewModel()

        viewModel.state.test {
            assertThat(awaitItem().isGoogleLoading).isFalse()

            viewModel.signInWithGoogle()
            assertThat(awaitItem().isGoogleLoading).isTrue()

            assertThat(awaitItem().isGoogleLoading).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signInWithGoogle emits NavigateToHealth on success`() = runTest {
        repository.setSignInSuccess(testUser)
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.signInWithGoogle()
            testDispatcher.scheduler.advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(AuthUiEvent.NavigateToHealth)
        }
    }

    @Test
    fun `signInWithGoogle emits ShowError on cancellation`() = runTest {
        repository.setSignInFailure(AuthError.Cancelled)
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.signInWithGoogle()
            testDispatcher.scheduler.advanceUntilIdle()

            val event = awaitItem()
            assertThat(event).isInstanceOf(AuthUiEvent.ShowError::class.java)
        }
    }

    @Test
    fun `duplicate signInWithGoogle taps are ignored while loading`() = runTest {
        repository.setSignInSuccess(testUser)
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.signInWithGoogle()
            viewModel.signInWithGoogle()
            testDispatcher.scheduler.advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(AuthUiEvent.NavigateToHealth)
            expectNoEvents()
        }
    }

    // --- Email Sign-In ---

    @Test
    fun `signInWithEmail emits NavigateToHealth on success`() = runTest {
        repository.setSignInWithEmailResult(Result.success(testUser))
        val viewModel = createViewModel()

        viewModel.onEmailChanged("user@test.com")
        viewModel.onPasswordChanged("password123")

        viewModel.events.test {
            viewModel.signInWithEmail()
            testDispatcher.scheduler.advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(AuthUiEvent.NavigateToHealth)
        }
    }

    @Test
    fun `signInWithEmail sets isLoading true while in flight`() = runTest {
        repository.setSignInWithEmailResult(Result.success(testUser))
        val viewModel = createViewModel()

        viewModel.onEmailChanged("user@test.com")
        viewModel.onPasswordChanged("password123")

        viewModel.signInWithEmail()
        assertThat(viewModel.state.value.isLoading).isTrue()

        testDispatcher.scheduler.advanceUntilIdle()
        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun `signInWithEmail shows field error for empty email`() = runTest {
        val viewModel = createViewModel()
        viewModel.onPasswordChanged("password123")

        viewModel.signInWithEmail()

        assertThat(viewModel.state.value.emailError).isNotNull()
        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun `signInWithEmail shows field error for invalid email format`() = runTest {
        val viewModel = createViewModel()
        viewModel.onEmailChanged("not-an-email")
        viewModel.onPasswordChanged("password123")

        viewModel.signInWithEmail()

        assertThat(viewModel.state.value.emailError).isNotNull()
    }

    @Test
    fun `signInWithEmail shows field error for empty password`() = runTest {
        val viewModel = createViewModel()
        viewModel.onEmailChanged("user@test.com")

        viewModel.signInWithEmail()

        assertThat(viewModel.state.value.passwordError).isNotNull()
        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun `signInWithEmail validates both fields in single atomic emission`() = runTest {
        val viewModel = createViewModel()

        viewModel.signInWithEmail()

        // Both errors set in a single state update
        val state = viewModel.state.value
        assertThat(state.emailError).isNotNull()
        assertThat(state.passwordError).isNotNull()
    }

    @Test
    fun `signInWithEmail emits ShowError on InvalidCredentials`() = runTest {
        repository.setSignInWithEmailResult(Result.failure(AuthError.InvalidCredentials))
        val viewModel = createViewModel()

        viewModel.onEmailChanged("user@test.com")
        viewModel.onPasswordChanged("wrongpassword")

        viewModel.events.test {
            viewModel.signInWithEmail()
            testDispatcher.scheduler.advanceUntilIdle()

            val event = awaitItem()
            assertThat(event).isInstanceOf(AuthUiEvent.ShowError::class.java)
        }

        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun `signInWithEmail emits ShowError on NetworkError`() = runTest {
        val cause = RuntimeException("timeout")
        repository.setSignInWithEmailResult(Result.failure(AuthError.NetworkError(cause)))
        val viewModel = createViewModel()

        viewModel.onEmailChanged("user@test.com")
        viewModel.onPasswordChanged("password123")

        viewModel.events.test {
            viewModel.signInWithEmail()
            testDispatcher.scheduler.advanceUntilIdle()

            val event = awaitItem()
            assertThat(event).isInstanceOf(AuthUiEvent.ShowError::class.java)
        }
    }

    @Test
    fun `signInWithEmail clears password on success`() = runTest {
        repository.setSignInWithEmailResult(Result.success(testUser))
        val viewModel = createViewModel()

        viewModel.onEmailChanged("user@test.com")
        viewModel.onPasswordChanged("password123")

        viewModel.signInWithEmail()
        testDispatcher.scheduler.advanceUntilIdle()

        assertThat(viewModel.state.value.password).isEmpty()
    }

    @Test
    fun `duplicate signInWithEmail taps are ignored while loading`() = runTest {
        repository.setSignInWithEmailResult(Result.success(testUser))
        val viewModel = createViewModel()

        viewModel.onEmailChanged("user@test.com")
        viewModel.onPasswordChanged("password123")

        viewModel.events.test {
            viewModel.signInWithEmail()
            viewModel.signInWithEmail()
            testDispatcher.scheduler.advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(AuthUiEvent.NavigateToHealth)
            expectNoEvents()
        }
    }

    @Test
    fun `onEmailChanged clears emailError`() {
        val viewModel = createViewModel()
        viewModel.signInWithEmail() // triggers empty email error
        assertThat(viewModel.state.value.emailError).isNotNull()

        viewModel.onEmailChanged("new@email.com")
        assertThat(viewModel.state.value.emailError).isNull()
    }

    @Test
    fun `onPasswordChanged clears passwordError`() {
        val viewModel = createViewModel()
        viewModel.onEmailChanged("user@test.com")
        viewModel.signInWithEmail() // triggers empty password error
        assertThat(viewModel.state.value.passwordError).isNotNull()

        viewModel.onPasswordChanged("newpassword")
        assertThat(viewModel.state.value.passwordError).isNull()
    }
}
