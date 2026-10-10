package com.vibedevs3.netnest.domain.auth.repository

import kotlinx.coroutines.flow.Flow

interface AppSettingsRepository {
    val isOnboardingCompleted: Flow<Boolean>
    suspend fun setOnboardingCompleted(completed: Boolean)
}
