package com.vibedevs3.netnest.data.auth.repository

import com.vibedevs3.netnest.core.security.storage.TokenDataStore
import com.vibedevs3.netnest.data.auth.remote.AuthApi
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val tokenDataStore: TokenDataStore
) : AuthRepository {
    
    override suspend fun login(password: String): Result<Unit> {
        return try {
            val response = authApi.login(username = "admin", password = password)
            tokenDataStore.saveToken(response.accessToken)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        tokenDataStore.clearToken()
    }
}
