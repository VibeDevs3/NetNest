package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import javax.inject.Inject

class LogoutLocalAdminUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return runCatching {
            authRepository.logout()
        }
    }
}
