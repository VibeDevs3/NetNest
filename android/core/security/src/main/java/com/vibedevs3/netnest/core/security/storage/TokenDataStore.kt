package com.vibedevs3.netnest.core.security.storage

import kotlinx.coroutines.flow.Flow

interface TokenDataStore {
    val tokenFlow: Flow<String?>
    suspend fun saveToken(token: String)
    suspend fun getToken(): String?
    suspend fun clearToken()
}
