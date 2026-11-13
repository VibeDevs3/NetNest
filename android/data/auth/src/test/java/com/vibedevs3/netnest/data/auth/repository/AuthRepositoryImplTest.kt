package com.vibedevs3.netnest.data.auth.repository

import app.cash.turbine.test
import com.vibedevs3.netnest.core.security.storage.TokenDataStore
import com.vibedevs3.netnest.data.auth.remote.AdminCreateRequest
import com.vibedevs3.netnest.data.auth.remote.AdminResponseDto
import com.vibedevs3.netnest.data.auth.remote.AuthApi
import com.vibedevs3.netnest.data.auth.remote.LoginResponse
import com.vibedevs3.netnest.domain.auth.exception.AdminAlreadyExistsException
import com.vibedevs3.netnest.domain.auth.exception.BoxUnreachableException
import com.vibedevs3.netnest.domain.auth.exception.InvalidCredentialsException
import com.vibedevs3.netnest.domain.auth.exception.RateLimitedException
import com.vibedevs3.netnest.domain.auth.exception.UnauthorizedException
import com.vibedevs3.netnest.domain.auth.model.LocalAdminCredentials
import com.vibedevs3.netnest.domain.auth.model.LocalAdminSessionStatus
import com.vibedevs3.netnest.domain.auth.model.LocalAdminUser
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class AuthRepositoryImplTest {

    private lateinit var authApi: AuthApi
    private lateinit var tokenDataStore: TokenDataStore
    private lateinit var database: com.vibedevs3.netnest.core.database.NetNestDatabase
    private lateinit var tokenFlow: MutableStateFlow<String?>
    private lateinit var authRepository: AuthRepositoryImpl

    @BeforeEach
    fun setUp() {
        authApi = mockk()
        database = mockk(relaxed = true)
        tokenFlow = MutableStateFlow(null)
        tokenDataStore = mockk(relaxed = true) {
            every { this@mockk.tokenFlow } returns this@AuthRepositoryImplTest.tokenFlow
        }
        authRepository = AuthRepositoryImpl(authApi, tokenDataStore, database)
    }

    private fun createHttpException(code: Int, message: String = "Error"): HttpException {
        val errorBody = "{\"detail\":\"$message\"}".toResponseBody("application/json".toMediaTypeOrNull())
        return HttpException(Response.error<Any>(code, errorBody))
    }

    @Test
    fun `sessionStatus emits Unauthenticated when token is null or blank`() = runTest {
        authRepository.sessionStatus.test {
            assertEquals(LocalAdminSessionStatus.Unauthenticated, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `sessionStatus emits Authenticated when token is available`() = runTest {
        tokenFlow.value = "valid_jwt_token"

        authRepository.sessionStatus.test {
            val item = awaitItem()
            assertTrue(item is LocalAdminSessionStatus.Authenticated)
            assertEquals("admin", (item as LocalAdminSessionStatus.Authenticated).admin.username)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setup success returns LocalAdminUser`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "password123")
        coEvery {
            authApi.setup(AdminCreateRequest(username = "admin", password = "password123"))
        } returns AdminResponseDto(id = 1, username = "admin")

        val result = authRepository.setup(credentials)

        assertTrue(result.isSuccess)
        val admin = result.getOrNull()
        assertEquals(1, admin?.id)
        assertEquals("admin", admin?.username)
    }

    @Test
    fun `setup 400 maps to AdminAlreadyExistsException`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "password123")
        coEvery { authApi.setup(any()) } throws createHttpException(400, "Admin account already exists")

        val result = authRepository.setup(credentials)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AdminAlreadyExistsException)
    }

    @Test
    fun `setup IOException maps to BoxUnreachableException`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "password123")
        coEvery { authApi.setup(any()) } throws IOException("Connection refused")

        val result = authRepository.setup(credentials)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is BoxUnreachableException)
    }

    @Test
    fun `login success saves token and returns success`() = runTest {
        val testToken = "test_access_token"
        coEvery { authApi.login("admin", "password123") } returns LoginResponse(
            accessToken = testToken,
            tokenType = "bearer"
        )

        val result = authRepository.login("password123")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { tokenDataStore.saveToken(testToken) }
    }

    @Test
    fun `login with credentials saves token and returns success`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "password123")
        val testToken = "test_access_token_2"
        coEvery { authApi.login("admin", "password123") } returns LoginResponse(
            accessToken = testToken,
            tokenType = "bearer"
        )

        val result = authRepository.login(credentials)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { tokenDataStore.saveToken(testToken) }
    }

    @Test
    fun `login 400 maps to InvalidCredentialsException`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "wrong_password")
        coEvery { authApi.login("admin", "wrong_password") } throws createHttpException(400, "Incorrect username or password")

        val result = authRepository.login(credentials)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is InvalidCredentialsException)
        coVerify(exactly = 0) { tokenDataStore.saveToken(any()) }
    }

    @Test
    fun `login 429 maps to RateLimitedException`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "password123")
        coEvery { authApi.login("admin", "password123") } throws createHttpException(429, "Too many login attempts")

        val result = authRepository.login(credentials)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is RateLimitedException)
        coVerify(exactly = 0) { tokenDataStore.saveToken(any()) }
    }

    @Test
    fun `login IOException maps to BoxUnreachableException`() = runTest {
        val credentials = LocalAdminCredentials(username = "admin", password = "password123")
        coEvery { authApi.login("admin", "password123") } throws IOException("Timeout")

        val result = authRepository.login(credentials)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is BoxUnreachableException)
    }

    @Test
    fun `getCurrentAdmin success returns LocalAdminUser`() = runTest {
        coEvery { authApi.getMe() } returns AdminResponseDto(id = 1, username = "admin")

        val result = authRepository.getCurrentAdmin()

        assertTrue(result.isSuccess)
        assertEquals(LocalAdminUser(id = 1, username = "admin"), result.getOrNull())
    }

    @Test
    fun `getCurrentAdmin 401 clears token and maps to UnauthorizedException`() = runTest {
        coEvery { authApi.getMe() } throws createHttpException(401, "Could not validate credentials")

        val result = authRepository.getCurrentAdmin()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnauthorizedException)
        coVerify(exactly = 1) { tokenDataStore.clearToken() }
    }

    @Test
    fun `logout clears token and clears database tables`() = runTest {
        coEvery { authApi.logout() } returns retrofit2.Response.success(Unit)

        authRepository.logout()

        coVerify(exactly = 1) { authApi.logout() }
        coVerify(exactly = 1) { tokenDataStore.clearToken() }
        io.mockk.verify(exactly = 1) { database.clearAllTables() }
    }

    @Test
    fun `isInitialized returns true when box status is initialized`() = runTest {
        coEvery { authApi.getStatus() } returns com.vibedevs3.netnest.data.auth.remote.AuthStatusDto(isInitialized = true)

        val result = authRepository.isInitialized()

        assertTrue(result.isSuccess)
        assertEquals(true, result.getOrNull())
    }

    @Test
    fun `isInitialized returns false when box status is not initialized`() = runTest {
        coEvery { authApi.getStatus() } returns com.vibedevs3.netnest.data.auth.remote.AuthStatusDto(isInitialized = false)

        val result = authRepository.isInitialized()

        assertTrue(result.isSuccess)
        assertEquals(false, result.getOrNull())
    }

    @Test
    fun `isInitialized IOException maps to BoxUnreachableException`() = runTest {
        coEvery { authApi.getStatus() } throws IOException("No route to host")

        val result = authRepository.isInitialized()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is BoxUnreachableException)
    }

    @Test
    fun `changePassword success saves new token and returns success`() = runTest {
        val newJwt = "new_refreshed_jwt"
        coEvery {
            authApi.changePassword(
                com.vibedevs3.netnest.data.auth.remote.PasswordChangeRequest(
                    currentPassword = "old_pass_123",
                    newPassword = "new_pass_456"
                )
            )
        } returns LoginResponse(accessToken = newJwt, tokenType = "bearer")

        val result = authRepository.changePassword("old_pass_123", "new_pass_456")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { tokenDataStore.saveToken(newJwt) }
    }

    @Test
    fun `changePassword 400 maps to InvalidCredentialsException`() = runTest {
        coEvery { authApi.changePassword(any()) } throws createHttpException(400, "Incorrect current password")

        val result = authRepository.changePassword("wrong_pass", "new_pass_456")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is InvalidCredentialsException)
        coVerify(exactly = 0) { tokenDataStore.saveToken(any()) }
    }

    @Test
    fun `changePassword 401 maps to UnauthorizedException`() = runTest {
        coEvery { authApi.changePassword(any()) } throws createHttpException(401, "Token expired")

        val result = authRepository.changePassword("old_pass_123", "new_pass_456")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnauthorizedException)
        coVerify(exactly = 0) { tokenDataStore.saveToken(any()) }
    }

    @Test
    fun `sessionExpiredEvents emits when boxSessionNotifier triggers`() = runTest {
        val notifierFlow = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val notifier = mockk<com.vibedevs3.netnest.core.network.BoxSessionNotifier> {
            every { sessionExpiredEvents } returns notifierFlow
        }
        val customRepo = AuthRepositoryImpl(authApi, tokenDataStore, database, notifier)

        customRepo.sessionExpiredEvents.test {
            notifierFlow.tryEmit(Unit)
            assertEquals(Unit, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
