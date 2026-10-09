package com.vibedevs3.netnest.core.network.interceptor

import com.vibedevs3.netnest.core.security.storage.TokenDataStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val tokenDataStore: TokenDataStore
) : Interceptor {

    private val unauthenticatedEndpoints = listOf(
        "/auth/login",
        "/auth/setup",
        "/health"
    )

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath

        // Check if endpoint is strictly unauthenticated
        val isUnauthenticated = unauthenticatedEndpoints.any { path.endsWith(it) }

        if (isUnauthenticated) {
            return chain.proceed(request)
        }

        // Fetch token synchronously for the OkHttp thread
        val token = runBlocking { tokenDataStore.getToken() }

        val finalRequest = if (!token.isNullOrBlank()) {
            request.newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        } else {
            // Missing token but required by endpoint: proceed without it
            // API will return 401
            request
        }

        val response = chain.proceed(finalRequest)

        // Clear token on 401 Unauthorized
        if (response.code == 401) {
            runBlocking { tokenDataStore.clearToken() }
        }

        return response
    }
}
