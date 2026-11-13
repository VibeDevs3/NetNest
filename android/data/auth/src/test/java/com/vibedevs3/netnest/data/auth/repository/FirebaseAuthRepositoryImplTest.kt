package com.vibedevs3.netnest.data.auth.repository

import app.cash.turbine.test
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.GetTokenResult
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserInfo
import com.vibedevs3.netnest.domain.auth.exception.EmailVerificationDispatchException
import com.vibedevs3.netnest.domain.auth.exception.UnprovisionedRoleException
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class FirebaseAuthRepositoryImplTest {

    private lateinit var firebaseAuth: FirebaseAuth
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FirebaseAuthRepositoryImpl

    @BeforeEach
    fun setUp() {
        firebaseAuth = mockk(relaxed = true)
        every { firebaseAuth.currentUser } returns null
        repository = FirebaseAuthRepositoryImpl(firebaseAuth, testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `currentUser flow emits null when auth user is null`() = runTest(testDispatcher) {
        val listenerSlot = slot<FirebaseAuth.AuthStateListener>()
        every { firebaseAuth.addAuthStateListener(capture(listenerSlot)) } answers {
            every { firebaseAuth.currentUser } returns null
            listenerSlot.captured.onAuthStateChanged(firebaseAuth)
        }

        repository.currentUser.test {
            val user = awaitItem()
            assertNull(user)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `currentUser flow emits CloudUser when auth user is signed in`() = runTest(testDispatcher) {
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "test-uid-123"
            every { email } returns "parent@netnest.local"
            every { displayName } returns "NetNest Parent"
            every { photoUrl } returns null
            every { isEmailVerified } returns true
            every { providerData } returns emptyList()
        }
        val listenerSlot = slot<FirebaseAuth.AuthStateListener>()
        every { firebaseAuth.addAuthStateListener(capture(listenerSlot)) } answers {
            every { firebaseAuth.currentUser } returns mockFirebaseUser
            listenerSlot.captured.onAuthStateChanged(firebaseAuth)
        }

        repository.currentUser.test {
            assertNull(awaitItem())
            val user = awaitItem()
            assertEquals("test-uid-123", user?.uid)
            assertEquals("parent@netnest.local", user?.email)
            assertEquals("NetNest Parent", user?.displayName)
            assertNull(user?.avatarUrl)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signInWithEmail success returns CloudUser`() = runTest(testDispatcher) {
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "user-456"
            every { email } returns "user@test.com"
            every { displayName } returns "User Test"
            every { photoUrl } returns null
            every { isEmailVerified } returns false
            every { providerData } returns emptyList()
        }
        val mockAuthResult = mockk<AuthResult> {
            every { user } returns mockFirebaseUser
        }
        every {
            firebaseAuth.signInWithEmailAndPassword("user@test.com", "securePassword123")
        } returns Tasks.forResult(mockAuthResult)

        val result = repository.signInWithEmail("user@test.com", "securePassword123")

        assertTrue(result.isSuccess)
        val cloudUser = result.getOrNull()
        assertEquals("user-456", cloudUser?.uid)
        assertEquals("user@test.com", cloudUser?.email)
        assertEquals(false, cloudUser?.isEmailVerified)
        assertEquals("password", cloudUser?.provider)
    }

    @Test
    fun `signInWithEmail failure maps invalid credentials exception`() = runTest(testDispatcher) {
        val exception = FirebaseAuthInvalidCredentialsException("ERR", "Wrong password")
        every {
            firebaseAuth.signInWithEmailAndPassword("user@test.com", "wrongPass")
        } returns Tasks.forException(exception)

        val result = repository.signInWithEmail("user@test.com", "wrongPass")

        assertTrue(result.isFailure)
        assertEquals("Incorrect email or password.", result.exceptionOrNull()?.message)
    }

    @Test
    fun `signUpWithEmail success returns CloudUser and dispatches email verification`() = runTest(testDispatcher) {
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "new-user-789"
            every { email } returns "new@test.com"
            every { displayName } returns null
            every { photoUrl } returns null
            every { isEmailVerified } returns false
            every { providerData } returns emptyList()
            every { sendEmailVerification() } returns Tasks.forResult(null)
        }
        val mockAuthResult = mockk<AuthResult> {
            every { user } returns mockFirebaseUser
        }
        every {
            firebaseAuth.createUserWithEmailAndPassword("new@test.com", "newPassword123")
        } returns Tasks.forResult(mockAuthResult)

        val result = repository.signUpWithEmail("new@test.com", "newPassword123")

        assertTrue(result.isSuccess)
        val cloudUser = result.getOrNull()
        assertEquals("new-user-789", cloudUser?.uid)
        assertEquals("new@test.com", cloudUser?.email)
        assertNull(cloudUser?.displayName)
        assertEquals(false, cloudUser?.isEmailVerified)
        assertEquals("password", cloudUser?.provider)
        verify { mockFirebaseUser.sendEmailVerification() }
    }

    @Test
    fun `signUpWithEmail with displayName updates user profile before verification dispatch`() = runTest(testDispatcher) {
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "new-user-789"
            every { email } returns "new@test.com"
            every { displayName } returns "John Doe"
            every { photoUrl } returns null
            every { isEmailVerified } returns false
            every { providerData } returns emptyList()
            every { updateProfile(any()) } returns Tasks.forResult(null)
            every { sendEmailVerification() } returns Tasks.forResult(null)
        }
        val mockAuthResult = mockk<AuthResult> {
            every { user } returns mockFirebaseUser
        }
        every {
            firebaseAuth.createUserWithEmailAndPassword("new@test.com", "newPassword123")
        } returns Tasks.forResult(mockAuthResult)

        val result = repository.signUpWithEmail("new@test.com", "newPassword123", "John Doe")

        assertTrue(result.isSuccess)
        val cloudUser = result.getOrNull()
        assertEquals("John Doe", cloudUser?.displayName)
        verify { mockFirebaseUser.updateProfile(any()) }
        verify { mockFirebaseUser.sendEmailVerification() }
    }

    @Test
    fun `signUpWithEmail verification dispatch failure returns EmailVerificationDispatchException with user`() = runTest(testDispatcher) {
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "new-user-789"
            every { email } returns "new@test.com"
            every { displayName } returns null
            every { photoUrl } returns null
            every { isEmailVerified } returns false
            every { providerData } returns emptyList()
            every { sendEmailVerification() } returns Tasks.forException(RuntimeException("Network failure"))
        }
        val mockAuthResult = mockk<AuthResult> {
            every { user } returns mockFirebaseUser
        }
        every {
            firebaseAuth.createUserWithEmailAndPassword("new@test.com", "newPassword123")
        } returns Tasks.forResult(mockAuthResult)

        val result = repository.signUpWithEmail("new@test.com", "newPassword123")

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is EmailVerificationDispatchException)
        val dispatchException = exception as EmailVerificationDispatchException
        assertEquals("new-user-789", dispatchException.user.uid)
        assertEquals("new@test.com", dispatchException.user.email)
    }

    @Test
    fun `signUpWithEmail failure maps user collision exception`() = runTest(testDispatcher) {
        val exception = FirebaseAuthUserCollisionException("ERR", "Email already in use")
        every {
            firebaseAuth.createUserWithEmailAndPassword("existing@test.com", "password123")
        } returns Tasks.forException(exception)

        val result = repository.signUpWithEmail("existing@test.com", "password123")

        assertTrue(result.isFailure)
        assertEquals("An account with this email address already exists.", result.exceptionOrNull()?.message)
    }

    @Test
    fun `signInWithGoogle success returns CloudUser`() = runTest(testDispatcher) {
        mockkStatic(GoogleAuthProvider::class)
        val mockCredential = mockk<AuthCredential>()
        every { GoogleAuthProvider.getCredential("google_id_token_xyz", null) } returns mockCredential

        val mockGoogleUserInfo = mockk<UserInfo> {
            every { providerId } returns GoogleAuthProvider.PROVIDER_ID
        }
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "google-uid-101"
            every { email } returns "google@user.com"
            every { displayName } returns "Google User"
            every { photoUrl } returns null
            every { isEmailVerified } returns true
            every { providerData } returns listOf(mockGoogleUserInfo)
        }
        val mockAuthResult = mockk<AuthResult> {
            every { user } returns mockFirebaseUser
        }
        every {
            firebaseAuth.signInWithCredential(mockCredential)
        } returns Tasks.forResult(mockAuthResult)

        val result = repository.signInWithGoogle("google_id_token_xyz")

        assertTrue(result.isSuccess)
        val cloudUser = result.getOrNull()
        assertEquals("google-uid-101", cloudUser?.uid)
        assertEquals("google@user.com", cloudUser?.email)
        assertEquals(true, cloudUser?.isEmailVerified)
        assertEquals("google", cloudUser?.provider)
    }

    @Test
    fun `signInWithGoogle maps photoUrl to avatarUrl in CloudUser`() = runTest(testDispatcher) {
        mockkStatic(GoogleAuthProvider::class)
        val mockCredential = mockk<AuthCredential>()
        every { GoogleAuthProvider.getCredential("google_token", null) } returns mockCredential

        val mockUri = mockk<android.net.Uri>()
        val mockGoogleUserInfo = mockk<UserInfo> {
            every { providerId } returns GoogleAuthProvider.PROVIDER_ID
        }
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "google-123"
            every { email } returns "google@test.com"
            every { displayName } returns "Google User"
            every { photoUrl } returns mockUri
            every { isEmailVerified } returns true
            every { providerData } returns listOf(mockGoogleUserInfo)
        }
        val mockAuthResult = mockk<AuthResult> {
            every { user } returns mockFirebaseUser
        }
        every { firebaseAuth.signInWithCredential(mockCredential) } returns Tasks.forResult(mockAuthResult)

        val result = repository.signInWithGoogle("google_token")

        assertTrue(result.isSuccess)
        assertEquals(mockUri.toString(), result.getOrNull()?.avatarUrl)
        assertEquals(true, result.getOrNull()?.isEmailVerified)
        assertEquals("google", result.getOrNull()?.provider)
    }

    @Test
    fun `signInWithGoogle failure maps network exception`() = runTest(testDispatcher) {
        mockkStatic(GoogleAuthProvider::class)
        val mockCredential = mockk<AuthCredential>()
        every { GoogleAuthProvider.getCredential("token", null) } returns mockCredential

        val exception = FirebaseNetworkException("Network unreachable")
        every {
            firebaseAuth.signInWithCredential(mockCredential)
        } returns Tasks.forException(exception)

        val result = repository.signInWithGoogle("token")

        assertTrue(result.isFailure)
        assertEquals("Network error. Please check your internet connection.", result.exceptionOrNull()?.message)
    }

    @Test
    fun `signOut calls firebaseAuth signOut and returns success`() = runTest(testDispatcher) {
        val result = repository.signOut()

        assertTrue(result.isSuccess)
        verify(exactly = 1) { firebaseAuth.signOut() }
    }

    @Test
    fun `getAccessToken success returns valid JWT token when role claim is present`() = runTest(testDispatcher) {
        val mockGetTokenResult = mockk<GetTokenResult> {
            every { token } returns "firebase_id_token_abc123"
            every { claims } returns mapOf("role" to "authenticated")
        }
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { getIdToken(false) } returns Tasks.forResult(mockGetTokenResult)
        }
        every { firebaseAuth.currentUser } returns mockFirebaseUser

        val result = repository.getAccessToken()

        assertTrue(result.isSuccess)
        assertEquals("firebase_id_token_abc123", result.getOrNull())
    }

    @Test
    fun `getAccessToken force-refreshes when initial role claim is missing and succeeds if fresh token has role`() = runTest(testDispatcher) {
        val mockInitialTokenResult = mockk<GetTokenResult> {
            every { token } returns "initial_token"
            every { claims } returns emptyMap()
        }
        val mockFreshTokenResult = mockk<GetTokenResult> {
            every { token } returns "fresh_token_with_role"
            every { claims } returns mapOf("role" to "authenticated")
        }
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { getIdToken(false) } returns Tasks.forResult(mockInitialTokenResult)
            every { getIdToken(true) } returns Tasks.forResult(mockFreshTokenResult)
        }
        every { firebaseAuth.currentUser } returns mockFirebaseUser

        val result = repository.getAccessToken(forceRefresh = false)

        assertTrue(result.isSuccess)
        assertEquals("fresh_token_with_role", result.getOrNull())
        verify(exactly = 1) { mockFirebaseUser.getIdToken(false) }
        verify(exactly = 1) { mockFirebaseUser.getIdToken(true) }
    }

    @Test
    fun `getAccessToken fails with UnprovisionedRoleException when role claim is missing even after force refresh`() = runTest(testDispatcher) {
        val mockTokenResult = mockk<GetTokenResult> {
            every { token } returns "token_without_role"
            every { claims } returns emptyMap()
        }
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { getIdToken(false) } returns Tasks.forResult(mockTokenResult)
            every { getIdToken(true) } returns Tasks.forResult(mockTokenResult)
        }
        every { firebaseAuth.currentUser } returns mockFirebaseUser

        val result = repository.getAccessToken(forceRefresh = false)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnprovisionedRoleException)
    }

    @Test
    fun `getAccessToken failure when no user logged in`() = runTest(testDispatcher) {
        every { firebaseAuth.currentUser } returns null

        val result = repository.getAccessToken()

        assertTrue(result.isFailure)
        assertEquals("No authenticated cloud user found.", result.exceptionOrNull()?.message)
    }

    @Test
    fun `getAccessToken calls localAuth logout on FirebaseAuthInvalidUserException`() = runTest(testDispatcher) {
        val mockLocalAuth = mockk<com.vibedevs3.netnest.domain.auth.repository.AuthRepository>(relaxed = true)
        val repoWithLocalAuth = FirebaseAuthRepositoryImpl(firebaseAuth, testDispatcher, mockLocalAuth)

        val invalidUserException = com.google.firebase.auth.FirebaseAuthInvalidUserException("ERROR_USER_DISABLED", "User account disabled")
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { getIdToken(any()) } returns Tasks.forException(invalidUserException)
        }
        every { firebaseAuth.currentUser } returns mockFirebaseUser

        val result = repoWithLocalAuth.getAccessToken()

        assertTrue(result.isFailure)
        io.mockk.coVerify(exactly = 1) { mockLocalAuth.logout() }
    }

    @Test
    fun `sendPasswordResetEmail success returns success`() = runTest(testDispatcher) {
        every {
            firebaseAuth.sendPasswordResetEmail("user@test.com")
        } returns Tasks.forResult(null)

        val result = repository.sendPasswordResetEmail("user@test.com")

        assertTrue(result.isSuccess)
    }

    @Test
    fun `sendPasswordResetEmail failure maps user not found exception`() = runTest(testDispatcher) {
        val exception = com.google.firebase.auth.FirebaseAuthInvalidUserException("ERR", "User not found")
        every {
            firebaseAuth.sendPasswordResetEmail("nonexistent@test.com")
        } returns Tasks.forException(exception)

        val result = repository.sendPasswordResetEmail("nonexistent@test.com")

        assertTrue(result.isFailure)
        assertEquals("No account found for this email address.", result.exceptionOrNull()?.message)
    }

    @Test
    fun `sendEmailVerification success calls currentUser sendEmailVerification`() = runTest(testDispatcher) {
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { sendEmailVerification() } returns Tasks.forResult(null)
        }
        every { firebaseAuth.currentUser } returns mockFirebaseUser

        val result = repository.sendEmailVerification()

        assertTrue(result.isSuccess)
        verify { mockFirebaseUser.sendEmailVerification() }
    }

    @Test
    fun `sendEmailVerification failure maps too many requests exception`() = runTest(testDispatcher) {
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { sendEmailVerification() } returns Tasks.forException(
                FirebaseTooManyRequestsException("Too many requests")
            )
        }
        every { firebaseAuth.currentUser } returns mockFirebaseUser

        val result = repository.sendEmailVerification()

        assertTrue(result.isFailure)
        assertEquals("Too many attempts. Please try again later.", result.exceptionOrNull()?.message)
    }

    @Test
    fun `reloadUser success updates and emits refreshed user`() = runTest(testDispatcher) {
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "reloaded-uid"
            every { email } returns "reloaded@test.com"
            every { displayName } returns "Reloaded User"
            every { photoUrl } returns null
            every { isEmailVerified } returns true
            every { providerData } returns emptyList()
            every { reload() } returns Tasks.forResult(null)
        }
        every { firebaseAuth.currentUser } returns mockFirebaseUser

        val result = repository.reloadUser()

        assertTrue(result.isSuccess)
        val cloudUser = result.getOrNull()
        assertEquals("reloaded-uid", cloudUser?.uid)
        assertEquals(true, cloudUser?.isEmailVerified)
        assertEquals("password", cloudUser?.provider)
        verify { mockFirebaseUser.reload() }
    }

    @Test
    fun `toDomain detects Google provider when providerData contains GoogleAuthProvider PROVIDER_ID`() = runTest(testDispatcher) {
        val googleUserInfo = mockk<UserInfo> {
            every { providerId } returns GoogleAuthProvider.PROVIDER_ID
        }
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "google-uid"
            every { email } returns "google@test.com"
            every { displayName } returns "Google User"
            every { photoUrl } returns null
            every { isEmailVerified } returns true
            every { providerData } returns listOf(googleUserInfo)
            every { reload() } returns Tasks.forResult(null)
        }
        every { firebaseAuth.currentUser } returns mockFirebaseUser

        val result = repository.reloadUser()

        assertTrue(result.isSuccess)
        val cloudUser = result.getOrNull()
        assertEquals("google", cloudUser?.provider)
        assertEquals(true, cloudUser?.isEmailVerified)
    }

    @Test
    fun `updateProfile updates displayName and photoUrl and returns updated CloudUser`() = runTest(testDispatcher) {
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "profile-uid"
            every { email } returns "profile@test.com"
            every { displayName } returns "Jane Doe"
            every { photoUrl } returns null
            every { isEmailVerified } returns true
            every { providerData } returns emptyList()
            every { updateProfile(any()) } returns Tasks.forResult(null)
        }
        every { firebaseAuth.currentUser } returns mockFirebaseUser

        val result = repository.updateProfile("Jane Doe", null)

        assertTrue(result.isSuccess)
        val user = result.getOrThrow()
        assertEquals("Jane Doe", user.displayName)
        verify { mockFirebaseUser.updateProfile(any()) }
    }

    @Test
    fun `updateProfile fails when no authenticated user is present`() = runTest(testDispatcher) {
        every { firebaseAuth.currentUser } returns null

        val result = repository.updateProfile("Jane Doe", null)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
    }
}
