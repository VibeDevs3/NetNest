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
        val request = chain.request().newBuilder()
            .header("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .build()
        return chain.proceed(request)
    }
}
