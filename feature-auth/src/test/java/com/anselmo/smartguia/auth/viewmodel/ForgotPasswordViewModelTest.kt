package com.anselmo.smartguia.auth.viewmodel

import app.cash.turbine.test
import com.anselmo.smartguia.auth.state.ForgotPasswordUiEvent
import com.anselmo.smartguia.auth.state.ForgotPasswordUiState
import com.anselmo.smartguia.domain.error.AuthError
import com.anselmo.smartguia.domain.fake.FakeAuthRepository
import com.anselmo.smartguia.domain.usecase.ForgotPasswordUseCase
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
class ForgotPasswordViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeAuthRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeAuthRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = ForgotPasswordViewModel(
        forgotPasswordUseCase = ForgotPasswordUseCase(repository),
    )

    @Test
    fun `initial state is empty`() {
        assertThat(createViewModel().state.value).isEqualTo(ForgotPasswordUiState())
    }

    @Test
    fun `sendResetLink validates email required`() {
        val viewModel = createViewModel()

        viewModel.sendResetLink()

        assertThat(viewModel.state.value.emailError).isNotNull()
        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun `sendResetLink validates email format`() {
        val viewModel = createViewModel()
        viewModel.onEmailChanged("invalid-email")

        viewModel.sendResetLink()

        assertThat(viewModel.state.value.emailError).isNotNull()
    }

    @Test
    fun `sendResetLink success sets emailSent true`() = runTest {
        repository.setForgotPasswordResult(Result.success(Unit))
        val viewModel = createViewModel()
        viewModel.onEmailChanged("user@test.com")

        viewModel.sendResetLink()
        testDispatcher.scheduler.advanceUntilIdle()

        assertThat(viewModel.state.value.emailSent).isTrue()
        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun `sendResetLink failure emits ShowError`() = runTest {
        val cause = RuntimeException("no internet")
        repository.setForgotPasswordResult(Result.failure(AuthError.NetworkError(cause)))
        val viewModel = createViewModel()
        viewModel.onEmailChanged("user@test.com")

        viewModel.events.test {
            viewModel.sendResetLink()
            testDispatcher.scheduler.advanceUntilIdle()

            val event = awaitItem()
            assertThat(event).isInstanceOf(ForgotPasswordUiEvent.ShowError::class.java)
        }

        assertThat(viewModel.state.value.isLoading).isFalse()
        assertThat(viewModel.state.value.emailSent).isFalse()
    }

    @Test
    fun `sendResetLink failure with Unknown error emits ShowError`() = runTest {
        repository.setForgotPasswordResult(
            Result.failure(AuthError.Unknown(RuntimeException("500")))
        )
        val viewModel = createViewModel()
        viewModel.onEmailChanged("user@test.com")

        viewModel.events.test {
            viewModel.sendResetLink()
            testDispatcher.scheduler.advanceUntilIdle()

            val event = awaitItem()
            assertThat(event).isInstanceOf(ForgotPasswordUiEvent.ShowError::class.java)
        }
    }

    @Test
    fun `onEmailChanged clears emailError`() {
        val viewModel = createViewModel()
        viewModel.sendResetLink()
        assertThat(viewModel.state.value.emailError).isNotNull()

        viewModel.onEmailChanged("user@test.com")
        assertThat(viewModel.state.value.emailError).isNull()
    }

    @Test
    fun `duplicate sendResetLink taps are ignored while loading`() = runTest {
        repository.setForgotPasswordResult(Result.success(Unit))
        val viewModel = createViewModel()
        viewModel.onEmailChanged("user@test.com")

        viewModel.state.test {
            skipItems(1) // initial
            viewModel.sendResetLink()
            viewModel.sendResetLink()

            val loadingState = awaitItem()
            assertThat(loadingState.isLoading).isTrue()

            val doneState = awaitItem()
            assertThat(doneState.isLoading).isFalse()
            assertThat(doneState.emailSent).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }
}
