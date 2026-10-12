package com.vibedevs3.netnest.domain.auth.repository

import kotlinx.coroutines.flow.Flow

interface AppSettingsRepository {
    val isOnboardingCompleted: Flow<Result<Boolean>>
    suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit>
}
