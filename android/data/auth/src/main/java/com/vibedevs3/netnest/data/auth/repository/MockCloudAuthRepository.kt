package com.vibedevs3.netnest.data.auth.repository

import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.repository.CloudAuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

/**
 * Mock implementation of CloudAuthRepository for Phase 8 Sprint 01 development.
 * Provides a functional cloud identity abstraction while Firebase project configuration is pending.
 */
class MockCloudAuthRepository @Inject constructor() : CloudAuthRepository {

    private val _currentUser = MutableStateFlow<CloudUser?>(null)
    override val currentUser: Flow<CloudUser?> = _currentUser

    override suspend fun signInWithEmail(email: String, password: String): Result<CloudUser> {
        delay(1000) // Simulate network delay
        return if (email.isNotBlank() && password.length >= 6) {
            val user = CloudUser("mock-uid-123", email, "Mock User")
            _currentUser.value = user
            Result.success(user)
        } else {
            Result.failure(Exception("Invalid email or password."))
        }
    }

    override suspend fun signUpWithEmail(email: String, password: String, displayName: String?): Result<CloudUser> {
        delay(1000)
        return if (email.isNotBlank() && password.length >= 6) {
            val user = CloudUser("mock-uid-456", email, displayName ?: "New Mock User")
            _currentUser.value = user
            Result.success(user)
        } else {
            Result.failure(Exception("Invalid email or password."))
        }
    }

    override suspend fun signInWithGoogle(idToken: String): Result<CloudUser> {
        delay(1000)
        val user = CloudUser("mock-google-uid", "mock@google.com", "Google User")
        _currentUser.value = user
        return Result.success(user)
    }

    override suspend fun signOut(): Result<Unit> {
        delay(500)
        _currentUser.value = null
        return Result.success(Unit)
    }

    override suspend fun getAccessToken(forceRefresh: Boolean): Result<String> {
        return if (_currentUser.value != null) {
            Result.success("mock.jwt.token")
        } else {
            Result.failure(Exception("Not authenticated"))
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        delay(500)
        return if (email.isNotBlank() && email.contains("@")) {
            Result.success(Unit)
        } else {
            Result.failure(Exception("Invalid email address."))
        }
    }

    override suspend fun sendEmailVerification(): Result<Unit> {
        delay(500)
        return Result.success(Unit)
    }

    override suspend fun reloadUser(): Result<CloudUser> {
        delay(500)
        val user = _currentUser.value?.copy(isEmailVerified = true)
        _currentUser.value = user
        return if (user != null) {
            Result.success(user)
        } else {
            Result.failure(Exception("No user logged in"))
        }
    }

    override suspend fun updateProfile(displayName: String?, photoUrl: String?): Result<CloudUser> {
        delay(500)
        val current = _currentUser.value ?: return Result.failure(Exception("No user logged in"))
        val updated = current.copy(
            displayName = displayName ?: current.displayName,
            avatarUrl = photoUrl ?: current.avatarUrl
        )
        _currentUser.value = updated
        return Result.success(updated)
    }
}
