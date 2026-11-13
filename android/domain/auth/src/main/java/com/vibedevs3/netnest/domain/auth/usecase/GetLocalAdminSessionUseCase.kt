package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.model.LocalAdminSessionStatus
import com.vibedevs3.netnest.domain.auth.model.LocalAdminUser
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetLocalAdminSessionUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Flow<LocalAdminSessionStatus> = authRepository.sessionStatus

    val sessionExpiredEvents: Flow<Unit> get() = authRepository.sessionExpiredEvents

    suspend fun validateSession(): Result<LocalAdminUser> = authRepository.getCurrentAdmin()
}
