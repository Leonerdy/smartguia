package com.anselmo.smartguia.auth.viewmodel

import app.cash.turbine.test
import com.anselmo.smartguia.auth.state.ProfileUiEvent
import com.anselmo.smartguia.domain.fake.FakeAuthRepository
import com.anselmo.smartguia.domain.model.AuthUser
import com.anselmo.smartguia.domain.model.UserId
import com.anselmo.smartguia.domain.usecase.GetCurrentUserUseCase
import com.anselmo.smartguia.domain.usecase.SignOutUseCase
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
class ProfileViewModelTest {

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

    private fun createViewModel() = ProfileViewModel(
        getCurrentUser = GetCurrentUserUseCase(repository),
        signOut = SignOutUseCase(repository),
    )

    @Test
    fun `initial state is loading`() {
        assertThat(createViewModel().uiState.value.isLoading).isTrue()
    }

    @Test
    fun `loads current user on init`() = runTest {
        repository.setCurrentUser(testUser)
        val viewModel = createViewModel()

        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.user).isEqualTo(testUser)
        assertThat(state.errorMessage).isNull()
    }

    @Test
    fun `loads null user when no user is signed in`() = runTest {
        repository.setCurrentUser(null)
        val viewModel = createViewModel()

        testDispatcher.scheduler.advanceUntilIdle()

        assertThat(viewModel.uiState.value.user).isNull()
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun `signOut emits SignedOut event`() = runTest {
        repository.setCurrentUser(testUser)
        val viewModel = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.events.test {
            viewModel.signOut()
            testDispatcher.scheduler.advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(ProfileUiEvent.SignedOut)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signOut clears user from repository`() = runTest {
        repository.setCurrentUser(testUser)
        val viewModel = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.signOut()
        testDispatcher.scheduler.advanceUntilIdle()

        assertThat(repository.getCurrentUser()).isNull()
    }
}
