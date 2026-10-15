package com.vibedevs3.netnest.domain.auth.repository

import kotlinx.coroutines.flow.Flow

interface AppSettingsRepository {
    val isOnboardingCompleted: Flow<Result<Boolean>>
    suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit>

    val boxBaseUrl: Flow<Result<String?>>
    suspend fun getBoxBaseUrl(): Result<String?>
    suspend fun setBoxBaseUrl(url: String): Result<Unit>
    suspend fun clearBoxBaseUrl(): Result<Unit>
}

