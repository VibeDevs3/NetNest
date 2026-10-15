package com.vibedevs3.netnest.feature.auth.viewmodel

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.vibedevs3.netnest.core.ui.text.UiText
import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.domain.auth.repository.AvatarStorageRepository
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import com.vibedevs3.netnest.domain.auth.usecase.SyncUserProfileUseCase
import com.vibedevs3.netnest.feature.auth.R
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileSetupViewModelTest {

    private lateinit var viewModel: ProfileSetupViewModel
    private val cloudAuthRepository: CloudAuthRepository = mockk(relaxed = true)
    private val syncUserProfileUseCase: SyncUserProfileUseCase = mockk(relaxed = true)
    private val avatarStorageRepository: AvatarStorageRepository = mockk(relaxed = true)
    private val context: Context = mockk(relaxed = true)
    private lateinit var savedStateHandle: SavedStateHandle
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var tempCacheDir: File

    private val currentUserFlow = MutableStateFlow<CloudUser?>(null)

    private val testUser = CloudUser(
        uid = "uid-setup-123",
        email = "parent@example.com",
        displayName = null,
        isEmailVerified = true,
        provider = "password"
    )

    private val testProfile = UserProfile(
        id = "uid-setup-123",
        email = "parent@example.com",
        displayName = "Parent User",
        avatarUrl = null,
        provider = "password",
        createdAt = "2026-10-15T00:00:00Z",
        updatedAt = "2026-10-15T00:00:00Z"
    )

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        tempCacheDir = Files.createTempDirectory("profile_setup_vm_test_cache").toFile()
        every { context.cacheDir } returns tempCacheDir

        savedStateHandle = SavedStateHandle()
        currentUserFlow.value = testUser
        coEvery { cloudAuthRepository.currentUser } returns currentUserFlow
        coEvery { syncUserProfileUseCase(any(), any(), any()) } returns Result.success(testProfile)

        viewModel = ProfileSetupViewModel(
            cloudAuthRepository = cloudAuthRepository,
            syncUserProfileUseCase = syncUserProfileUseCase,
            avatarStorageRepository = avatarStorageRepository,
            savedStateHandle = savedStateHandle,
            context = context
        )
    }

    @AfterEach
    fun teardown() {
        Dispatchers.resetMain()
        tempCacheDir.deleteRecursively()
    }

    @Test
    fun `initial state restores full name from SavedStateHandle if present`() {
        val initialHandle = SavedStateHandle(mapOf(ProfileSetupViewModel.KEY_FULL_NAME to "Restored Name"))
        val vm = ProfileSetupViewModel(
            cloudAuthRepository = cloudAuthRepository,
            syncUserProfileUseCase = syncUserProfileUseCase,
            avatarStorageRepository = avatarStorageRepository,
            savedStateHandle = initialHandle,
            context = context
        )
        assertEquals("Restored Name", vm.uiState.value.fullName)
    }

    @Test
    fun `initial state restores avatar bytes from disk cache when pending avatar exists`() = runTest {
        val avatarBytes = byteArrayOf(1, 2, 3, 4)
        val diskFile = File(tempCacheDir, "pending_avatar_${testUser.uid}.webp")
        diskFile.writeBytes(avatarBytes)

        val vm = ProfileSetupViewModel(
            cloudAuthRepository = cloudAuthRepository,
            syncUserProfileUseCase = syncUserProfileUseCase,
            avatarStorageRepository = avatarStorageRepository,
            savedStateHandle = SavedStateHandle(),
            context = context
        )
        testScheduler.advanceUntilIdle()

        assertArrayEquals(avatarBytes, vm.uiState.value.selectedAvatarBytes)
    }

    @Test
    fun `setFullName updates state and savedStateHandle and clears error`() {
        viewModel.completeProfileSetup() // triggers empty name error
        assertEquals(
            UiText.StringResource(R.string.auth_validation_empty_full_name),
            viewModel.uiState.value.error
        )

        viewModel.setFullName("John Doe")
        assertEquals("John Doe", viewModel.uiState.value.fullName)
        assertEquals("John Doe", savedStateHandle.get<String>(ProfileSetupViewModel.KEY_FULL_NAME))
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `setAvatarBytes updates state and saves to disk cache for current user`() = runTest {
        testScheduler.advanceUntilIdle() // let currentUser collection run

        val bytes = byteArrayOf(5, 6, 7)
        viewModel.setAvatarBytes(bytes)

        assertArrayEquals(bytes, viewModel.uiState.value.selectedAvatarBytes)
        val diskFile = File(tempCacheDir, "pending_avatar_${testUser.uid}.webp")
        assertTrue(diskFile.exists())
        assertArrayEquals(bytes, diskFile.readBytes())
    }

    @Test
    fun `removeAvatar clears state and deletes disk cache for current user`() = runTest {
        testScheduler.advanceUntilIdle()

        val bytes = byteArrayOf(5, 6, 7)
        viewModel.setAvatarBytes(bytes)
        val diskFile = File(tempCacheDir, "pending_avatar_${testUser.uid}.webp")
        assertTrue(diskFile.exists())

        viewModel.removeAvatar()
        assertNull(viewModel.uiState.value.selectedAvatarBytes)
        assertFalse(diskFile.exists())
    }

    @Test
    fun `setCompressing updates isCompressingImage`() {
        viewModel.setCompressing(true)
        assertTrue(viewModel.uiState.value.isCompressingImage)
        viewModel.setCompressing(false)
        assertFalse(viewModel.uiState.value.isCompressingImage)
    }

    @Test
    fun `completeProfileSetup validation rejects empty and invalid length full name`() {
        viewModel.setFullName("")
        viewModel.completeProfileSetup()
        assertEquals(
            UiText.StringResource(R.string.auth_validation_empty_full_name),
            viewModel.uiState.value.error
        )

        viewModel.setFullName("A")
        viewModel.completeProfileSetup()
        assertEquals(
            UiText.StringResource(R.string.auth_validation_invalid_full_name),
            viewModel.uiState.value.error
        )

        viewModel.setFullName("A".repeat(71))
        viewModel.completeProfileSetup()
        assertEquals(
            UiText.StringResource(R.string.auth_validation_invalid_full_name),
            viewModel.uiState.value.error
        )

        coVerify(exactly = 0) { cloudAuthRepository.updateProfile(any(), any()) }
    }

    @Test
    fun `completeProfileSetup without avatar updates profile, syncs supabase, and sets isSuccess`() = runTest {
        testScheduler.advanceUntilIdle()

        val updatedUser = testUser.copy(displayName = "Jane Doe")
        coEvery { cloudAuthRepository.updateProfile("Jane Doe", null) } returns Result.success(updatedUser)
        coEvery { syncUserProfileUseCase(updatedUser, "password", null) } returns Result.success(testProfile.copy(displayName = "Jane Doe"))

        viewModel.setFullName("Jane Doe")
        viewModel.completeProfileSetup()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isSuccess)
        assertNull(state.error)

        coVerify(exactly = 1) { cloudAuthRepository.updateProfile("Jane Doe", null) }
        coVerify(exactly = 1) { syncUserProfileUseCase(updatedUser, "password", null) }
        coVerify(exactly = 0) { avatarStorageRepository.uploadAvatar(any(), any()) }
    }

    @Test
    fun `completeProfileSetup with avatar uploads avatar, updates profile with photoUrl, syncs, and sets isSuccess`() = runTest {
        testScheduler.advanceUntilIdle()

        val avatarBytes = byteArrayOf(10, 20, 30)
        val uploadedUrl = "https://supabase.example.com/storage/v1/object/public/avatars/${testUser.uid}/avatar.webp"
        val updatedUser = testUser.copy(displayName = "Jane Doe", avatarUrl = uploadedUrl)

        coEvery { avatarStorageRepository.uploadAvatar(testUser.uid, avatarBytes) } returns Result.success(uploadedUrl)
        coEvery { cloudAuthRepository.updateProfile("Jane Doe", uploadedUrl) } returns Result.success(updatedUser)
        coEvery { syncUserProfileUseCase(updatedUser, "password", uploadedUrl) } returns Result.success(
            testProfile.copy(displayName = "Jane Doe", avatarUrl = uploadedUrl)
        )

        viewModel.setFullName("Jane Doe")
        viewModel.setAvatarBytes(avatarBytes)
        viewModel.completeProfileSetup()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isAvatarUploading)
        assertTrue(state.isSuccess)
        assertNull(state.error)

        coVerify(exactly = 1) { avatarStorageRepository.uploadAvatar(testUser.uid, avatarBytes) }
        coVerify(exactly = 1) { cloudAuthRepository.updateProfile("Jane Doe", uploadedUrl) }
        coVerify(exactly = 1) { syncUserProfileUseCase(updatedUser, "password", uploadedUrl) }
    }

    @Test
    fun `completeProfileSetup when avatar upload fails sets avatarUploadError and canSkipAvatar, allowing retry or skip`() = runTest {
        testScheduler.advanceUntilIdle()

        val avatarBytes = byteArrayOf(10, 20, 30)
        coEvery { avatarStorageRepository.uploadAvatar(testUser.uid, avatarBytes) } returns Result.failure(Exception("Upload timeout"))

        viewModel.setFullName("Jane Doe")
        viewModel.setAvatarBytes(avatarBytes)
        viewModel.completeProfileSetup()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isAvatarUploading)
        assertFalse(state.isSuccess)
        assertTrue(state.avatarUploadError)
        assertTrue(state.canSkipAvatar)
        assertEquals(
            UiText.StringResource(R.string.profile_setup_avatar_upload_failed),
            state.error
        )

        coVerify(exactly = 0) { cloudAuthRepository.updateProfile(any(), any()) }
        coVerify(exactly = 0) { syncUserProfileUseCase(any(), any(), any()) }
    }

    @Test
    fun `completeProfileSetup with skipFailedAvatar=true skips avatar upload and proceeds with null avatarUrl`() = runTest {
        testScheduler.advanceUntilIdle()

        val avatarBytes = byteArrayOf(10, 20, 30)
        val updatedUser = testUser.copy(displayName = "Jane Doe")

        coEvery { cloudAuthRepository.updateProfile("Jane Doe", null) } returns Result.success(updatedUser)
        coEvery { syncUserProfileUseCase(updatedUser, "password", null) } returns Result.success(testProfile.copy(displayName = "Jane Doe"))

        viewModel.setFullName("Jane Doe")
        viewModel.setAvatarBytes(avatarBytes)
        viewModel.completeProfileSetup(skipFailedAvatar = true)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isSuccess)
        assertNull(state.error)

        coVerify(exactly = 0) { avatarStorageRepository.uploadAvatar(any(), any()) }
        coVerify(exactly = 1) { cloudAuthRepository.updateProfile("Jane Doe", null) }
        coVerify(exactly = 1) { syncUserProfileUseCase(updatedUser, "password", null) }
    }

    @Test
    fun `completeProfileSetup when updateProfile fails sets error and does not sync`() = runTest {
        testScheduler.advanceUntilIdle()

        coEvery { cloudAuthRepository.updateProfile("Jane Doe", null) } returns Result.failure(Exception("Auth error"))

        viewModel.setFullName("Jane Doe")
        viewModel.completeProfileSetup()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isSuccess)
        assertEquals(UiText.DynamicString("Auth error"), state.error)

        coVerify(exactly = 0) { syncUserProfileUseCase(any(), any(), any()) }
    }

    @Test
    fun `completeProfileSetup when sync fails sets error`() = runTest {
        testScheduler.advanceUntilIdle()

        val updatedUser = testUser.copy(displayName = "Jane Doe")
        coEvery { cloudAuthRepository.updateProfile("Jane Doe", null) } returns Result.success(updatedUser)
        coEvery { syncUserProfileUseCase(updatedUser, "password", null) } returns Result.failure(Exception("Supabase sync failed"))

        viewModel.setFullName("Jane Doe")
        viewModel.completeProfileSetup()
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isSuccess)
        assertEquals(UiText.DynamicString("Supabase sync failed"), state.error)
    }

    @Test
    fun `signOut cleans up pending avatar disk cache and signs out`() = runTest {
        testScheduler.advanceUntilIdle()

        val file = File(tempCacheDir, "pending_avatar_user.webp")
        file.writeBytes(byteArrayOf(1, 2))
        coEvery { cloudAuthRepository.signOut() } returns Result.success(Unit)

        viewModel.signOut()
        testScheduler.advanceUntilIdle()

        assertFalse(file.exists())
        coVerify(exactly = 1) { cloudAuthRepository.signOut() }
    }

    @Test
    fun `dismissError clears error`() {
        viewModel.completeProfileSetup() // sets validation error
        assertEquals(
            UiText.StringResource(R.string.auth_validation_empty_full_name),
            viewModel.uiState.value.error
        )

        viewModel.dismissError()
        assertNull(viewModel.uiState.value.error)
    }
}
