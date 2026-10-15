package com.vibedevs3.netnest.domain.auth.repository

import com.vibedevs3.netnest.domain.auth.model.CloudUser
import kotlinx.coroutines.flow.Flow

interface CloudAuthRepository {
    val currentUser: Flow<CloudUser?>
    
    suspend fun signInWithEmail(email: String, password: String): Result<CloudUser>
    suspend fun signUpWithEmail(email: String, password: String, displayName: String? = null): Result<CloudUser>
    suspend fun signInWithGoogle(idToken: String): Result<CloudUser>
    suspend fun signOut(): Result<Unit>
    
    suspend fun getAccessToken(forceRefresh: Boolean = false): Result<String>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    
    suspend fun sendEmailVerification(): Result<Unit>
    suspend fun reloadUser(): Result<CloudUser>
    suspend fun updateProfile(displayName: String?, photoUrl: String? = null): Result<CloudUser>
}
