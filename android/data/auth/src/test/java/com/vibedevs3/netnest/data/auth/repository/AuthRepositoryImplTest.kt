package com.vibedevs3.netnest.data.auth.repository

import com.vibedevs3.netnest.core.security.storage.TokenDataStore
import com.vibedevs3.netnest.data.auth.remote.AuthApi
import com.vibedevs3.netnest.data.auth.remote.LoginResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class AuthRepositoryImplTest {

    private lateinit var authApi: AuthApi
    private lateinit var tokenDataStore: TokenDataStore
    private lateinit var authRepository: AuthRepositoryImpl

    @BeforeEach
    fun setUp() {
        authApi = mockk()
        tokenDataStore = mockk(relaxed = true)
        authRepository = AuthRepositoryImpl(authApi, tokenDataStore)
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
    fun `login failure returns failure and does not save token`() = runTest {
        coEvery { authApi.login("admin", "wrong_password") } throws RuntimeException("Unauthorized")

        val result = authRepository.login("wrong_password")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { tokenDataStore.saveToken(any()) }
    }

    @Test
    fun `logout clears token`() = runTest {
        authRepository.logout()

        coVerify(exactly = 1) { tokenDataStore.clearToken() }
    }
}
