package com.vibedevs3.netnest.domain.auth.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface AppSettingsRepository {
    val isOnboardingCompleted: Flow<Result<Boolean>>
    suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit>

    val boxBaseUrl: Flow<Result<String?>>
    suspend fun getBoxBaseUrl(): Result<String?>
    suspend fun setBoxBaseUrl(url: String): Result<Unit>
    suspend fun clearBoxBaseUrl(): Result<Unit>

    val boxFlavor: Flow<Result<String?>> get() = flowOf(Result.success(null))
    val isLiteMode: Flow<Result<Boolean>> get() = flowOf(Result.success(false))
    suspend fun getBoxFlavor(): Result<String?> = Result.success(null)
    suspend fun setBoxFlavor(flavor: String): Result<Unit> = Result.success(Unit)
    suspend fun clearBoxFlavor(): Result<Unit> = Result.success(Unit)

    fun setCandidateBaseUrl(url: String?) {}
    fun getCandidateBaseUrl(): String? = null
}

