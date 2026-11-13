package com.vibedevs3.netnest.domain.auth.usecase

import com.vibedevs3.netnest.domain.auth.model.LocalAdminCredentials
import com.vibedevs3.netnest.domain.auth.repository.AuthRepository
import javax.inject.Inject

class LoginLocalAdminUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(credentials: LocalAdminCredentials): Result<Unit> {
        val trimmedUsername = credentials.username.trim()
        val password = credentials.password

        if (trimmedUsername.isBlank()) {
            return Result.failure(IllegalArgumentException("Username cannot be blank"))
        }

        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Password cannot be blank"))
        }

        return authRepository.login(credentials.copy(username = trimmedUsername))
    }

    suspend operator fun invoke(password: String): Result<Unit> =
        invoke(LocalAdminCredentials(username = "admin", password = password))
}
