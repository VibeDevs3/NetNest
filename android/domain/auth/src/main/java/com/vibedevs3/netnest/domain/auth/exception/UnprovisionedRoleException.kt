package com.vibedevs3.netnest.domain.auth.exception

/**
 * Thrown when an authenticated Firebase user lacks the top-level `role: "authenticated"` claim
 * required for Supabase PostgREST Row Level Security (RLS) operations.
 */
class UnprovisionedRoleException(
    message: String = "Account missing Supabase authenticated claim. Please re-authenticate."
) : Exception(message)
