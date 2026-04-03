package com.anselmo.smartguia.auth.viewmodel

import app.cash.turbine.test
import com.anselmo.smartguia.auth.state.RegisterUiEvent
import com.anselmo.smartguia.auth.state.RegisterUiState
import com.anselmo.smartguia.domain.error.AuthError
import com.anselmo.smartguia.domain.fake.FakeAuthRepository
import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.model.UserId
import com.anselmo.smartguia.domain.usecase.RegisterUseCase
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
class RegisterViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeAuthRepository

    private val testUser = AuthUser(
        id = UserId("uid-789"),
        email = "new@test.com",
        displayName = "New User",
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

    private fun createViewModel() = RegisterViewModel(
        registerUseCase = RegisterUseCase(repository),
    )

    @Test
    fun `initial state is empty`() {
        assertThat(createViewModel().state.value).isEqualTo(RegisterUiState())
    }

    @Test
    fun `register validates name required`() {
        val viewModel = createViewModel()
        viewModel.onEmailChanged("new@test.com")
        viewModel.onPasswordChanged("password1")
        viewModel.onConfirmPasswordChanged("password1")

        viewModel.register()

        assertThat(viewModel.state.value.nameError).isNotNull()
        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun `register validates email format`() {
        val viewModel = createViewModel()
        viewModel.onNameChanged("Test")
        viewModel.onEmailChanged("invalid")
        viewModel.onPasswordChanged("password1")
        viewModel.onConfirmPasswordChanged("password1")

        viewModel.register()

        assertThat(viewModel.state.value.emailError).isNotNull()
    }

    @Test
    fun `register validates password minimum requirements`() {
        val viewModel = createViewModel()
        viewModel.onNameChanged("Test")
        viewModel.onEmailChanged("new@test.com")
        viewModel.onPasswordChanged("short")
        viewModel.onConfirmPasswordChanged("short")

        viewModel.register()

        assertThat(viewModel.state.value.passwordError).isNotNull()
    }

    @Test
    fun `register validates password requires letter and digit`() {
        val viewModel = createViewModel()
        viewModel.onNameChanged("Test")
        viewModel.onEmailChanged("new@test.com")
        viewModel.onPasswordChanged("12345678")
        viewModel.onConfirmPasswordChanged("12345678")

        viewModel.register()

        assertThat(viewModel.state.value.passwordError).isNotNull()
    }

    @Test
    fun `register validates passwords match`() {
        val viewModel = createViewModel()
        viewModel.onNameChanged("Test")
        viewModel.onEmailChanged("new@test.com")
        viewModel.onPasswordChanged("password1")
        viewModel.onConfirmPasswordChanged("different1")

        viewModel.register()

        assertThat(viewModel.state.value.confirmPasswordError).isNotNull()
    }

    @Test
    fun `register validates all fields in single atomic emission`() {
        val viewModel = createViewModel()

        viewModel.register()

        val state = viewModel.state.value
        assertThat(state.nameError).isNotNull()
        assertThat(state.emailError).isNotNull()
        assertThat(state.passwordError).isNotNull()
    }

    @Test
    fun `register success emits NavigateToHealth`() = runTest {
        repository.setRegisterResult(Result.success(testUser))
        val viewModel = createViewModel()

        viewModel.onNameChanged("New User")
        viewModel.onEmailChanged("new@test.com")
        viewModel.onPasswordChanged("password1")
        viewModel.onConfirmPasswordChanged("password1")

        viewModel.events.test {
            viewModel.register()
            testDispatcher.scheduler.advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(RegisterUiEvent.NavigateToHealth)
        }
    }

    @Test
    fun `register clears passwords on success`() = runTest {
        repository.setRegisterResult(Result.success(testUser))
        val viewModel = createViewModel()

        viewModel.onNameChanged("New User")
        viewModel.onEmailChanged("new@test.com")
        viewModel.onPasswordChanged("password1")
        viewModel.onConfirmPasswordChanged("password1")

        viewModel.register()
        testDispatcher.scheduler.advanceUntilIdle()

        assertThat(viewModel.state.value.password).isEmpty()
        assertThat(viewModel.state.value.confirmPassword).isEmpty()
    }

    @Test
    fun `register failure with EmailAlreadyInUse emits ShowError`() = runTest {
        repository.setRegisterResult(Result.failure(AuthError.EmailAlreadyInUse))
        val viewModel = createViewModel()

        viewModel.onNameChanged("New User")
        viewModel.onEmailChanged("new@test.com")
        viewModel.onPasswordChanged("password1")
        viewModel.onConfirmPasswordChanged("password1")

        viewModel.events.test {
            viewModel.register()
            testDispatcher.scheduler.advanceUntilIdle()

            val event = awaitItem()
            assertThat(event).isInstanceOf(RegisterUiEvent.ShowError::class.java)
        }

        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun `register failure with WeakPassword emits ShowError`() = runTest {
        repository.setRegisterResult(Result.failure(AuthError.WeakPassword))
        val viewModel = createViewModel()

        viewModel.onNameChanged("New User")
        viewModel.onEmailChanged("new@test.com")
        viewModel.onPasswordChanged("password1")
        viewModel.onConfirmPasswordChanged("password1")

        viewModel.events.test {
            viewModel.register()
            testDispatcher.scheduler.advanceUntilIdle()

            val event = awaitItem()
            assertThat(event).isInstanceOf(RegisterUiEvent.ShowError::class.java)
        }
    }

    @Test
    fun `duplicate register taps are ignored while loading`() = runTest {
        repository.setRegisterResult(Result.success(testUser))
        val viewModel = createViewModel()

        viewModel.onNameChanged("New User")
        viewModel.onEmailChanged("new@test.com")
        viewModel.onPasswordChanged("password1")
        viewModel.onConfirmPasswordChanged("password1")

        viewModel.events.test {
            viewModel.register()
            viewModel.register()
            testDispatcher.scheduler.advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(RegisterUiEvent.NavigateToHealth)
            expectNoEvents()
        }
    }

    @Test
    fun `onNameChanged clears nameError`() {
        val viewModel = createViewModel()
        viewModel.onEmailChanged("new@test.com")
        viewModel.onPasswordChanged("password1")
        viewModel.onConfirmPasswordChanged("password1")
        viewModel.register()
        assertThat(viewModel.state.value.nameError).isNotNull()

        viewModel.onNameChanged("Name")
        assertThat(viewModel.state.value.nameError).isNull()
    }

    @Test
    fun `onConfirmPasswordChanged clears confirmPasswordError`() {
        val viewModel = createViewModel()
        viewModel.onNameChanged("Test")
        viewModel.onEmailChanged("new@test.com")
        viewModel.onPasswordChanged("password1")
        viewModel.onConfirmPasswordChanged("different1")
        viewModel.register()
        assertThat(viewModel.state.value.confirmPasswordError).isNotNull()

        viewModel.onConfirmPasswordChanged("password1")
        assertThat(viewModel.state.value.confirmPasswordError).isNull()
    }
}
