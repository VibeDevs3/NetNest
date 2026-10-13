package com.vibedevs3.netnest.feature.dashboard.viewmodel

import app.cash.turbine.test
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepo: FakeCloudAuthRepository
    private lateinit var viewModel: DashboardViewModel

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepo = FakeCloudAuthRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state maps authenticated user to UI model`() = runTest(testDispatcher) {
        val testUser = CloudUser(
            uid = "12345",
            email = "parent@netnest.com",
            displayName = "NetNest Parent"
        )
        fakeRepo.emitUser(testUser)

        viewModel = DashboardViewModel(fakeRepo)
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertNotNull(state.user)
            assertEquals("parent@netnest.com", state.user?.email)
            assertEquals("NetNest Parent", state.user?.displayName)
            assertEquals("NE", state.user?.initials)
        }
    }

    @Test
    fun `signOut successfully emits NavigateToAuth navigation event`() = runTest(testDispatcher) {
        fakeRepo.emitUser(CloudUser(uid = "123", email = "test@domain.com", displayName = "Test"))
        viewModel = DashboardViewModel(fakeRepo)
        testScheduler.advanceUntilIdle()

        viewModel.navigationEvents.test {
            viewModel.signOut()
            testScheduler.advanceUntilIdle()

            val event = awaitItem()
            assertEquals(DashboardNavigationEvent.NavigateToAuth, event)
        }
    }

    @Test
    fun `signOut failure updates error message in UI state`() = runTest(testDispatcher) {
        fakeRepo.emitUser(CloudUser(uid = "123", email = "test@domain.com", displayName = "Test"))
        fakeRepo.shouldSignOutFail = true
        viewModel = DashboardViewModel(fakeRepo)
        testScheduler.advanceUntilIdle()

        viewModel.signOut()
        testScheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("Sign out network error", state.errorMessage)
        }
    }

    private class FakeCloudAuthRepository : CloudAuthRepository {
        private val _userFlow = MutableStateFlow<CloudUser?>(null)
        override val currentUser: Flow<CloudUser?> = _userFlow.asStateFlow()

        var shouldSignOutFail = false

        fun emitUser(user: CloudUser?) {
            _userFlow.value = user
        }

        override suspend fun signInWithEmail(email: String, password: String): Result<CloudUser> =
            Result.success(CloudUser("1", email, "User"))

        override suspend fun signUpWithEmail(email: String, password: String): Result<CloudUser> =
            Result.success(CloudUser("1", email, "User"))

        override suspend fun signInWithGoogle(idToken: String): Result<CloudUser> =
            Result.success(CloudUser("1", "google@test.com", "Google User"))

        override suspend fun signOut(): Result<Unit> {
            return if (shouldSignOutFail) {
                Result.failure(Exception("Sign out network error"))
            } else {
                _userFlow.value = null
                Result.success(Unit)
            }
        }

        override suspend fun getAccessToken(forceRefresh: Boolean): Result<String> = Result.success("token")

        override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = Result.success(Unit)
    }
}
