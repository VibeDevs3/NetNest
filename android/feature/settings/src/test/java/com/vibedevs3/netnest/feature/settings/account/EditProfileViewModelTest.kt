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
class EditProfileViewModelTest {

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

    private fun createViewModel(): EditProfileViewModel {
        return EditProfileViewModel(
            cloudAuthRepository = cloudAuthRepository,
            getUserProfileUseCase = getUserProfileUseCase,
            syncUserProfileUseCase = syncUserProfileUseCase,
            avatarStorageRepository = avatarStorageRepository,
            savedStateHandle = savedStateHandle
        )
    }

    @Test
    fun `initial state loads profile and populates initial values`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Jane Doe", state.fullName)
        assertEquals("parent@netnest.com", state.email)
        assertEquals(FamilyRole.MOTHER, state.selectedRole)
        assertEquals("https://storage.supabase.com/avatars/jane.webp", state.remoteAvatarUrl)
        assertFalse(state.isDirty)
        assertTrue(state.isValid)
        assertFalse(state.isLoading)
    }

    @Test
    fun `editing full name updates state and marks dirty`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.setFullName("Jane Smith")

        val state = viewModel.uiState.value
        assertEquals("Jane Smith", state.fullName)
        assertTrue(state.isDirty)
        assertTrue(state.isValid)
    }

    @Test
    fun `selecting new role marks dirty and retains validity`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.setRole(FamilyRole.FATHER)

        val state = viewModel.uiState.value
        assertEquals(FamilyRole.FATHER, state.selectedRole)
        assertTrue(state.isDirty)
        assertTrue(state.isValid)
    }

    @Test
    fun `picking new avatar bytes marks dirty`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val dummyBytes = byteArrayOf(1, 2, 3, 4)
        viewModel.setAvatarBytes(dummyBytes)

        val state = viewModel.uiState.value
        assertNotNull(state.selectedAvatarBytes)
        assertTrue(state.isDirty)
    }

    @Test
    fun `saveChanges with invalid empty name sets error`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.setFullName("   ")
        viewModel.saveChanges()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(UiText.StringResource(R.string.account_error_name_empty), state.error)
        assertFalse(state.isSaving)
    }

    @Test
    fun `saveChanges with name shorter than 2 chars sets error`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.setFullName("A")
        viewModel.saveChanges()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(UiText.StringResource(R.string.account_error_name_invalid), state.error)
        assertFalse(state.isSaving)
    }

    @Test
    fun `saveChanges with valid changes uploads avatar and syncs profile`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val updatedUser = testUser.copy(displayName = "Jane Jackson", avatarUrl = testUser.avatarUrl)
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

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.setFullName("Jane Jackson")
        viewModel.saveChanges()
        advanceUntilIdle()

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

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertTrue(state.isSuccess)
        assertNull(state.error)
    }

    @Test
    fun `saveChanges with new avatar uploads bytes to Supabase Storage`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val avatarBytes = byteArrayOf(9, 8, 7)
        val newAvatarUrl = "https://storage.supabase.com/avatars/new_jane.webp"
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

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.setAvatarBytes(avatarBytes)
        viewModel.saveChanges()
        advanceUntilIdle()

        coVerify(exactly = 1) { avatarStorageRepository.uploadAvatar("user_42", avatarBytes) }
        coVerify(exactly = 1) { cloudAuthRepository.updateProfile("Jane Doe", newAvatarUrl) }

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertTrue(state.isSuccess)
    }

    @Test
    fun `saveChanges handles avatar upload failure gracefully`() = runTest(testDispatcher) {
        currentUserFlow.value = testUser
        coEvery { getUserProfileUseCase("user_42") } returns Result.success(testProfile)

        val avatarBytes = byteArrayOf(9, 8, 7)
        coEvery { avatarStorageRepository.uploadAvatar("user_42", avatarBytes) } returns Result.failure(RuntimeException("Upload limit"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.setAvatarBytes(avatarBytes)
        viewModel.saveChanges()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertFalse(state.isSuccess)
        assertEquals(UiText.StringResource(R.string.account_error_avatar_failed), state.error)
    }
}
