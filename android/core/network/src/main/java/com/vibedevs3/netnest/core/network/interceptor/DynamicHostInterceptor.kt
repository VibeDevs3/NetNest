package com.vibedevs3.netnest.core.network.interceptor

import com.vibedevs3.netnest.core.network.BoxHostProvider
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Interceptor that dynamically routes requests targeting the NetNest Box API
 * to the currently configured Base URL from [BoxHostProvider].
 */
class DynamicHostInterceptor @Inject constructor(
    private val boxHostProvider: BoxHostProvider
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val candidateUrlString = boxHostProvider.getCandidateBaseUrl()
        val configuredUrlString = if (!candidateUrlString.isNullOrBlank()) candidateUrlString else boxHostProvider.getBaseUrl()

        if (configuredUrlString.isNullOrBlank()) {
            return chain.proceed(originalRequest)
        }

        val targetUrl = configuredUrlString.toHttpUrlOrNull()
            ?: return chain.proceed(originalRequest)

        val newUrl = originalRequest.url.newBuilder()
            .scheme(targetUrl.scheme)
            .host(targetUrl.host)
            .port(targetUrl.port)
            .build()

        val newRequest = originalRequest.newBuilder()
            .url(newUrl)
            .build()

        return chain.proceed(newRequest)
    }
}
