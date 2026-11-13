package com.vibedevs3.netnest.domain.auth.repository

import com.vibedevs3.netnest.domain.auth.model.LocalAdminCredentials
import com.vibedevs3.netnest.domain.auth.model.LocalAdminSessionStatus
import com.vibedevs3.netnest.domain.auth.model.LocalAdminUser
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val sessionStatus: Flow<LocalAdminSessionStatus>
    val sessionExpiredEvents: Flow<Unit> get() = kotlinx.coroutines.flow.emptyFlow()
    suspend fun setup(credentials: LocalAdminCredentials): Result<LocalAdminUser>
    suspend fun login(credentials: LocalAdminCredentials): Result<Unit>
    suspend fun login(password: String): Result<Unit> = login(LocalAdminCredentials(username = "admin", password = password))
    suspend fun isInitialized(): Result<Boolean>
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit>
    suspend fun getCurrentAdmin(): Result<LocalAdminUser>
    suspend fun logout()
}
