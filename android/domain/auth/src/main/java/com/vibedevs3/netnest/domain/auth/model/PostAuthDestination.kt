package com.vibedevs3.netnest.domain.auth.model

/**
 * Domain representation of post-authentication navigation destinations.
 */
sealed interface PostAuthDestination {
    /** User's email is unverified (for password provider); requires email verification. */
    data object VerifyEmail : PostAuthDestination

    /** User's Supabase profile is missing or incomplete (missing name or family role). */
    data object ProfileSetup : PostAuthDestination

    /** User's profile is complete and verified; proceed to main dashboard. */
    data object Dashboard : PostAuthDestination
}
