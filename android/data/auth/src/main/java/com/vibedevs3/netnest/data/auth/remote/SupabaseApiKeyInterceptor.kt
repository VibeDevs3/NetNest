package com.vibedevs3.netnest.data.auth.remote

import com.vibedevs3.netnest.data.auth.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Synchronous OkHttp interceptor that injects standard Supabase PostgREST headers:
 * - `apikey`: Public anonymous key
 * - `Content-Type`: application/json
 * - `Accept`: application/json
 */
class SupabaseApiKeyInterceptor @Inject constructor() : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val requestBuilder = originalRequest.newBuilder()
            .header("apikey", BuildConfig.SUPABASE_ANON_KEY)

        if (originalRequest.header("Content-Type") == null) {
            val bodyType = originalRequest.body?.contentType()?.toString()
            requestBuilder.header("Content-Type", bodyType ?: "application/json")
        }
        if (originalRequest.header("Accept") == null) {
            requestBuilder.header("Accept", "application/json")
        }

        return chain.proceed(requestBuilder.build())
    }
}
