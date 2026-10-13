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
import com.google.firebase.auth.GetTokenResult
import com.google.firebase.auth.GoogleAuthProvider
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
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signInWithEmail success returns CloudUser`() = runTest(testDispatcher) {
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "user-456"
            every { email } returns "user@test.com"
            every { displayName } returns "User Test"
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
    fun `signUpWithEmail success returns CloudUser`() = runTest(testDispatcher) {
        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "new-user-789"
            every { email } returns "new@test.com"
            every { displayName } returns null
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

        val mockFirebaseUser = mockk<FirebaseUser> {
            every { uid } returns "google-uid-101"
            every { email } returns "google@user.com"
            every { displayName } returns "Google User"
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
    fun `getAccessToken success returns valid JWT token`() = runTest(testDispatcher) {
        val mockGetTokenResult = mockk<GetTokenResult> {
            every { token } returns "firebase_id_token_abc123"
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
    fun `getAccessToken failure when no user logged in`() = runTest(testDispatcher) {
        every { firebaseAuth.currentUser } returns null

        val result = repository.getAccessToken()

        assertTrue(result.isFailure)
        assertEquals("No authenticated cloud user found.", result.exceptionOrNull()?.message)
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
}
