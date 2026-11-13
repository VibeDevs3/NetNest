package com.vibedevs3.netnest.data.auth.repository

import com.vibedevs3.netnest.core.database.NetNestDatabase
import com.vibedevs3.netnest.core.network.BoxSessionNotifier
import com.vibedevs3.netnest.core.security.storage.TokenDataStore
import com.vibedevs3.netnest.data.auth.remote.AdminCreateRequest
import com.vibedevs3.netnest.data.auth.remote.AuthApi
import com.vibedevs3.netnest.domain.auth.exception.AdminAlreadyExistsException
import com.vibedevs3.netnest.domain.auth.exception.BoxUnreachableException
import com.vibedevs3.netnest.domain.auth.exception.InvalidCredentialsException
import com.vibedevs3.netnest.domain.auth.exception.RateLimitedException
import com.vibedevs3.netnest.domain.auth.exception.UnauthorizedException
import com.vibedevs3.netnest.domain.auth.model.LocalAdminCredentials
import com.vibedevs3.netnest.domain.auth.model.LocalAdminSessionStatus
import com.vibedevs3.netnest.domain.auth.model.LocalAdminUser
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val tokenDataStore: TokenDataStore,
    private val database: NetNestDatabase,
    private val boxSessionNotifier: BoxSessionNotifier? = null
) : AuthRepository {

    @Volatile
    private var cachedAdmin: LocalAdminUser? = null

    override val sessionExpiredEvents: Flow<Unit> = boxSessionNotifier?.sessionExpiredEvents ?: kotlinx.coroutines.flow.emptyFlow()

    override val sessionStatus: Flow<LocalAdminSessionStatus> = tokenDataStore.tokenFlow.map { token ->
        if (token.isNullOrBlank()) {
            cachedAdmin = null
            LocalAdminSessionStatus.Unauthenticated
        } else {
            LocalAdminSessionStatus.Authenticated(
                cachedAdmin ?: LocalAdminUser(id = 1, username = "admin")
            )
        }
    }

    override suspend fun setup(credentials: LocalAdminCredentials): Result<LocalAdminUser> {
        return try {
            val response = authApi.setup(
                AdminCreateRequest(
                    username = credentials.username,
                    password = credentials.password
                )
            )
            val adminUser = LocalAdminUser(id = response.id, username = response.username)
            cachedAdmin = adminUser
            Result.success(adminUser)
        } catch (e: HttpException) {
            when (e.code()) {
                400 -> Result.failure(AdminAlreadyExistsException())
                else -> Result.failure(e)
            }
        } catch (e: IOException) {
            Result.failure(BoxUnreachableException(cause = e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun login(credentials: LocalAdminCredentials): Result<Unit> {
        return try {
            val response = authApi.login(
                username = credentials.username,
                password = credentials.password
            )
            tokenDataStore.saveToken(response.accessToken)
            cachedAdmin = LocalAdminUser(id = 1, username = credentials.username)
            Result.success(Unit)
        } catch (e: HttpException) {
            when (e.code()) {
                400 -> Result.failure(InvalidCredentialsException())
                429 -> Result.failure(RateLimitedException())
                else -> Result.failure(e)
            }
        } catch (e: IOException) {
            Result.failure(BoxUnreachableException(cause = e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCurrentAdmin(): Result<LocalAdminUser> {
        return try {
            val response = authApi.getMe()
            val adminUser = LocalAdminUser(id = response.id, username = response.username)
            cachedAdmin = adminUser
            Result.success(adminUser)
        } catch (e: HttpException) {
            when (e.code()) {
                401 -> {
                    tokenDataStore.clearToken()
                    cachedAdmin = null
                    Result.failure(UnauthorizedException())
                }
                else -> Result.failure(e)
            }
        } catch (e: IOException) {
            Result.failure(BoxUnreachableException(cause = e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun isInitialized(): Result<Boolean> {
        return try {
            val response = authApi.getStatus()
            Result.success(response.isInitialized)
        } catch (e: IOException) {
            Result.failure(BoxUnreachableException(cause = e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        return try {
            val response = authApi.changePassword(
                com.vibedevs3.netnest.data.auth.remote.PasswordChangeRequest(
                    currentPassword = currentPassword,
                    newPassword = newPassword
                )
            )
            tokenDataStore.saveToken(response.accessToken)
            Result.success(Unit)
        } catch (e: HttpException) {
            when (e.code()) {
                400 -> Result.failure(InvalidCredentialsException())
                401 -> Result.failure(UnauthorizedException())
                else -> Result.failure(e)
            }
        } catch (e: IOException) {
            Result.failure(BoxUnreachableException(cause = e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        try {
            authApi.logout()
        } catch (_: Exception) {
            // Box already unreachable or the token is already dead. Still drop the local session.
        }
        cachedAdmin = null
        tokenDataStore.clearToken()
        withContext(Dispatchers.IO) {
            database.clearAllTables()
        }
    }
}
