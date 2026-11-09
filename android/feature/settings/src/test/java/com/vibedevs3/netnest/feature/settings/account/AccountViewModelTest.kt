package com.vibedevs3.netnest.feature.settings.account

import androidx.lifecycle.SavedStateHandle
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.FamilyRole
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.AvatarStorageRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.GetUserProfileUseCase
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
import com.vibedevs3.netnest.feature.settings.R
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var cloudAuthRepository: CloudAuthRepository
    private lateinit var getUserProfileUseCase: GetUserProfileUseCase
    private lateinit var syncUserProfileUseCase: SyncUserProfileUseCase
    private lateinit var avatarStorageRepository: AvatarStorageRepository
    private lateinit var savedStateHandle: SavedStateHandle

    private val currentUserFlow = MutableStateFlow<CloudUser?>(null)

    private val testUser = CloudUser(
        uid = "user_42",
        email = "parent@netnest.com",
        displayName = "Jane Doe",
        avatarUrl = "https://storage.supabase.com/avatars/jane.webp",
        isEmailVerified = true,
        provider = "password"
    )

    private val testProfile = UserProfile(
        id = "user_42",
        email = "parent@netnest.com",
        displayName = "Jane Doe",
        avatarUrl = "https://storage.supabase.com/avatars/jane.webp",
        role = "mother",
        provider = "password"
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        cloudAuthRepository = mockk(relaxed = true) {
            every { currentUser } returns currentUserFlow
        }
        getUserProfileUseCase = mockk()
        syncUserProfileUseCase = mockk()
        avatarStorageRepository = mockk()
        savedStateHandle = SavedStateHandle()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads and pre-populates parent profile data on init`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val viewModel = AccountViewModel(
            cloudAuthRepository,
            getUserProfileUseCase,
            syncUserProfileUseCase,
            avatarStorageRepository,
            savedStateHandle
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Jane Doe", state.fullName)
        assertEquals("parent@netnest.com", state.email)
        assertEquals(FamilyRole.MOTHER, state.selectedRole)
        assertEquals("https://storage.supabase.com/avatars/jane.webp", state.remoteAvatarUrl)
        assertFalse(state.isDirty)
        assertTrue(state.isValid)
    }

    @Test
    fun `changing full name marks state as dirty and checks validity`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val viewModel = AccountViewModel(
            cloudAuthRepository,
            getUserProfileUseCase,
            syncUserProfileUseCase,
            avatarStorageRepository,
            savedStateHandle
        )
        advanceUntilIdle()

        viewModel.setFullName("J")
        assertTrue(viewModel.uiState.value.isDirty)
        assertFalse(viewModel.uiState.value.isValid) // Less than 2 chars

        viewModel.setFullName("Jane Smith")
        assertTrue(viewModel.uiState.value.isDirty)
        assertTrue(viewModel.uiState.value.isValid)
    }

    @Test
    fun `changing role marks state as dirty`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val viewModel = AccountViewModel(
            cloudAuthRepository,
            getUserProfileUseCase,
            syncUserProfileUseCase,
            avatarStorageRepository,
            savedStateHandle
        )
        advanceUntilIdle()

        viewModel.setRole(FamilyRole.GUARDIAN)
        assertTrue(viewModel.uiState.value.isDirty)
        assertEquals(FamilyRole.GUARDIAN, viewModel.uiState.value.selectedRole)
    }

    @Test
    fun `updateProfile rejects invalid name without calling repositories`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val viewModel = AccountViewModel(
            cloudAuthRepository,
            getUserProfileUseCase,
            syncUserProfileUseCase,
            avatarStorageRepository,
            savedStateHandle
        )
        advanceUntilIdle()

        viewModel.setFullName("   ")
        viewModel.updateProfile()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.error)
        assertEquals(UiText.StringResource(R.string.account_error_name_empty), state.error)
        coVerify(exactly = 0) { cloudAuthRepository.updateProfile(any(), any()) }
    }

    @Test
    fun `updateProfile successfully updates profile and syncs Supabase`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val updatedUser = testUser.copy(displayName = "Jane Jackson")
        coEvery { cloudAuthRepository.updateProfile("Jane Jackson", testUser.avatarUrl) } returns Result.success(updatedUser)
        coEvery {
            syncUserProfileUseCase(
                user = updatedUser,
                provider = "password",
                avatarUrl = testUser.avatarUrl,
                role = "mother",
                clearAvatar = false
            )
        } returns Result.success(testProfile.copy(displayName = "Jane Jackson"))

        val viewModel = AccountViewModel(
            cloudAuthRepository,
            getUserProfileUseCase,
            syncUserProfileUseCase,
            avatarStorageRepository,
            savedStateHandle
        )
        advanceUntilIdle()

        viewModel.setFullName("Jane Jackson")
        viewModel.updateProfile()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertFalse(state.isDirty)
        assertEquals("Jane Jackson", state.fullName)
        assertEquals(UiText.StringResource(R.string.account_update_success), state.userMessage)
        assertNull(state.error)

        coVerify(exactly = 1) { cloudAuthRepository.updateProfile("Jane Jackson", testUser.avatarUrl) }
        coVerify(exactly = 1) {
            syncUserProfileUseCase(
                user = updatedUser,
                provider = "password",
                avatarUrl = testUser.avatarUrl,
                role = "mother",
                clearAvatar = false
            )
        }
    }

    @Test
    fun `updateProfile uploads custom avatar bytes to Supabase Storage`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val avatarBytes = byteArrayOf(10, 20, 30, 40)
        val newAvatarUrl = "https://storage.supabase.com/avatars/new_photo.webp"

        coEvery { avatarStorageRepository.uploadAvatar("user_42", avatarBytes) } returns Result.success(newAvatarUrl)
        val updatedUser = testUser.copy(displayName = "Jane Doe", avatarUrl = newAvatarUrl)
        coEvery { cloudAuthRepository.updateProfile("Jane Doe", newAvatarUrl) } returns Result.success(updatedUser)
        coEvery {
            syncUserProfileUseCase(
                user = updatedUser,
                provider = "password",
                avatarUrl = newAvatarUrl,
                role = "mother",
                clearAvatar = false
            )
        } returns Result.success(testProfile.copy(avatarUrl = newAvatarUrl))

        val viewModel = AccountViewModel(
            cloudAuthRepository,
            getUserProfileUseCase,
            syncUserProfileUseCase,
            avatarStorageRepository,
            savedStateHandle
        )
        advanceUntilIdle()

        viewModel.setAvatarBytes(avatarBytes)
        assertTrue(viewModel.uiState.value.isDirty)

        viewModel.updateProfile()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertFalse(state.isDirty)
        assertEquals(newAvatarUrl, state.remoteAvatarUrl)
        assertNull(state.selectedAvatarBytes)
        coVerify(exactly = 1) { avatarStorageRepository.uploadAvatar("user_42", avatarBytes) }
    }

    @Test
    fun `signOut executes and triggers isSignedOut`() = runTest {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)
        coEvery { cloudAuthRepository.signOut() } returns Result.success(Unit)

        val viewModel = AccountViewModel(
            cloudAuthRepository,
            getUserProfileUseCase,
            syncUserProfileUseCase,
            avatarStorageRepository,
            savedStateHandle
        )
        advanceUntilIdle()

        viewModel.showSignOutSheet(true)
        assertTrue(viewModel.uiState.value.showSignOutSheet)

        viewModel.signOut()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isSignedOut)
        assertFalse(state.showSignOutSheet)
        coVerify(exactly = 1) { cloudAuthRepository.signOut() }
    }
}
