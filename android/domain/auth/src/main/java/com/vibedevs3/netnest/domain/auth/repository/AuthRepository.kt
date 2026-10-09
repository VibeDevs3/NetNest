package com.vibedevs3.netnest.domain.auth.repository

interface AuthRepository {
    suspend fun login(password: String): Result<Unit>
    suspend fun logout()
}
