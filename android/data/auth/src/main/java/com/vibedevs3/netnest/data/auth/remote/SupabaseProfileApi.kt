package com.vibedevs3.netnest.data.auth.remote

import com.vibedevs3.netnest.data.auth.model.SupabaseProfileDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Retrofit contract for Supabase PostgREST `/rest/v1/profiles` endpoints.
 * Explicitly projects columns to adhere to the non-leaking API boundary.
 */
interface SupabaseProfileApi {
    @GET("rest/v1/profiles")
    suspend fun getProfile(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String, // e.g. "eq.UID"
        @Query("select") select: String = "id,email,display_name,avatar_url,role,provider,created_at,updated_at"
    ): Response<List<SupabaseProfileDto>>

    @POST("rest/v1/profiles")
    suspend fun upsertProfile(
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Query("on_conflict") onConflict: String = "id",
        @Query("select") select: String = "id,email,display_name,avatar_url,role,provider,created_at,updated_at",
        @Body profile: SupabaseProfileDto
    ): Response<List<SupabaseProfileDto>>
}
