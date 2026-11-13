package com.vibedevs3.netnest.core.network.interceptor

import com.vibedevs3.netnest.core.network.BoxHostProvider
import com.vibedevs3.netnest.core.security.storage.TokenDataStore
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val tokenDataStore: TokenDataStore,
    private val boxHostProvider: BoxHostProvider,
    private val boxSessionNotifier: com.vibedevs3.netnest.core.network.BoxSessionNotifier? = null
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

        // Token Host-Scoping Security:
        // Ensure request target host matches the configured Box host.
        // Never send credentials to different, foreign, or unverified hosts.
        val configuredUrlString = boxHostProvider.getBaseUrl()
        val configuredHost = configuredUrlString?.toHttpUrlOrNull()?.host

        val isTargetingConfiguredBox = configuredHost != null &&
            request.url.host.equals(configuredHost, ignoreCase = true)

        if (!isTargetingConfiguredBox) {
            // Do not attach token if request is not directed to the configured Box host
            return chain.proceed(request)
        }

        // Fetch token synchronously for the OkHttp thread
        val token = runBlocking { tokenDataStore.getToken() }

        val finalRequest = if (!token.isNullOrBlank() && request.header("Authorization") == null) {
            request.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            // Missing token or header already present
            request
        }

        val response = chain.proceed(finalRequest)

        // A 401 only kills the session that was actually sent. A passcode login can
        // store a newer token while an older call is still in flight.
        val sentToken = finalRequest.header("Authorization")
            ?.removePrefix("Bearer ")
            ?.takeIf { it.isNotBlank() }
        if (response.code == 401 && sentToken != null) {
            val current = runBlocking { tokenDataStore.getToken() }
            if (current == sentToken) {
                runBlocking { tokenDataStore.clearToken() }
                boxSessionNotifier?.notifySessionExpired()
            }
        }

        return response
    }
}

