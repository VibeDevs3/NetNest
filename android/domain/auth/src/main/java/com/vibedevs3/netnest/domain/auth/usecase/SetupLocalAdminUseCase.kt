package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.model.LocalAdminCredentials
import com.vibedevs3.netnest.domain.auth.model.LocalAdminUser
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import javax.inject.Inject

class SetupLocalAdminUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(credentials: LocalAdminCredentials): Result<LocalAdminUser> {
        val trimmedUsername = credentials.username.trim()
        val password = credentials.password

        if (trimmedUsername.isBlank()) {
            return Result.failure(IllegalArgumentException("Username cannot be blank"))
        }

        if (password.length < 8) {
            return Result.failure(IllegalArgumentException("Password must be at least 8 characters long"))
        }

        val setupResult = authRepository.setup(credentials.copy(username = trimmedUsername))
        if (setupResult.isSuccess) {
            // Automatically log in with the new credentials to establish session
            authRepository.login(credentials.copy(username = trimmedUsername))
        }
        return setupResult
    }
}
