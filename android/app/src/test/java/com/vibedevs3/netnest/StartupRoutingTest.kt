package com.vibedevs3.netnest

import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.domain.auth.model.FamilyRole
import com.vibedevs3.netnest.domain.auth.model.UserProfile
import com.vibedevs3.netnest.feature.auth.navigation.AuthRoute
import com.vibedevs3.netnest.feature.auth.navigation.OnboardingRoute
import com.vibedevs3.netnest.feature.auth.navigation.ProfileSetupRoute
import com.vibedevs3.netnest.feature.dashboard.navigation.DashboardRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.io.IOException

class StartupRoutingTest {

    private val verifiedUser = CloudUser(
        uid = "test-uid-123",
        email = "parent@example.com",
        displayName = "Parent User",
        isEmailVerified = true,
        provider = "password"
    )

    private val verifiedUserNoName = CloudUser(
        uid = "test-uid-noname",
        email = "noname@example.com",
        displayName = null,
        isEmailVerified = true,
        provider = "password"
    )

    private val verifiedUserBlankName = CloudUser(
        uid = "test-uid-blankname",
        email = "blankname@example.com",
        displayName = "   ",
        isEmailVerified = true,
        provider = "password"
    )

    private val unverifiedUser = CloudUser(
        uid = "test-uid-unverified",
        email = "unverified@example.com",
        displayName = "Unverified User",
        isEmailVerified = false,
        provider = "password"
    )

    private val googleUser = CloudUser(
        uid = "test-uid-google",
        email = "google@example.com",
        displayName = "Google User",
        isEmailVerified = true,
        provider = "google"
    )

    private val completeProfile = UserProfile(
        id = "test-uid-123",
        email = "parent@example.com",
        displayName = "Parent User",
        avatarUrl = null,
        role = FamilyRole.FATHER.storageKey,
        provider = "password"
    )

    private val incompleteProfileNoRole = UserProfile(
        id = "test-uid-norole",
        email = "parent@example.com",
        displayName = "Parent User",
        avatarUrl = null,
        role = null,
        provider = "password"
    )

    private val incompleteProfileNoName = UserProfile(
        id = "test-uid-noname",
        email = "noname@example.com",
        displayName = null,
        avatarUrl = null,
        role = FamilyRole.MOTHER.storageKey,
        provider = "password"
    )

    private val incompleteProfileBlankName = UserProfile(
        id = "test-uid-blankname",
        email = "blankname@example.com",
        displayName = "   ",
        avatarUrl = null,
        role = FamilyRole.MOTHER.storageKey,
        provider = "password"
    )

    private val completeGoogleProfile = UserProfile(
        id = "test-uid-google",
        email = "google@example.com",
        displayName = "Google User",
        avatarUrl = null,
        role = FamilyRole.MOTHER.storageKey,
        provider = "google"
    )

    private val incompleteGoogleProfileNoRole = UserProfile(
        id = "test-uid-google-norole",
        email = "googlenorole@example.com",
        displayName = "Google User",
        avatarUrl = null,
        role = null,
        provider = "google"
    )

    @Test
    fun `determineStartDestination returns null when both onboarding and auth are loading`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = null,
            authState = StartupAuthState.Loading
        )
        assertNull(destination)
    }

    @Test
    fun `determineStartDestination returns null when onboarding is loading even if auth is resolved`() {
        assertNull(
            StartupRouting.determineStartDestination(
                onboardingResult = null,
                authState = StartupAuthState.Unauthenticated
            )
        )
        assertNull(
            StartupRouting.determineStartDestination(
                onboardingResult = null,
                authState = StartupAuthState.Authenticated(verifiedUser)
            )
        )
    }

    @Test
    fun `determineStartDestination returns null when onboarding read fails with disk error`() {
        val failureResult = Result.failure<Boolean>(IOException("Disk read error"))

        assertNull(
            StartupRouting.determineStartDestination(
                onboardingResult = failureResult,
                authState = StartupAuthState.Loading
            )
        )
        assertNull(
            StartupRouting.determineStartDestination(
                onboardingResult = failureResult,
                authState = StartupAuthState.Unauthenticated
            )
        )
        assertNull(
            StartupRouting.determineStartDestination(
                onboardingResult = failureResult,
                authState = StartupAuthState.Authenticated(verifiedUser)
            )
        )
    }

    @Test
    fun `determineStartDestination returns null when onboarding is completed but auth is still loading (delayed emission)`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Loading
        )
        assertNull(destination)
    }

    @Test
    fun `determineStartDestination returns null when onboarding is false but auth is still loading`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(false),
            authState = StartupAuthState.Loading
        )
        assertNull(destination)
    }

    @Test
    fun `determineStartDestination returns OnboardingRoute for fresh install regardless of auth state`() {
        val unauthDest = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(false),
            authState = StartupAuthState.Unauthenticated
        )
        assertEquals(OnboardingRoute, unauthDest)

        val authDest = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(false),
            authState = StartupAuthState.Authenticated(verifiedUser)
        )
        assertEquals(OnboardingRoute, authDest)
    }

    @Test
    fun `determineStartDestination returns AuthRoute for returning unauthenticated user`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Unauthenticated
        )
        assertEquals(AuthRoute, destination)
    }

    @Test
    fun `determineStartDestination returns DashboardRoute for returning verified user with complete profile`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Authenticated(verifiedUser, completeProfile)
        )
        assertEquals(DashboardRoute, destination)
    }

    @Test
    fun `determineStartDestination returns ProfileSetupRoute for returning verified password user with null profile`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Authenticated(verifiedUser, profile = null)
        )
        assertEquals(ProfileSetupRoute, destination)
    }

    @Test
    fun `determineStartDestination returns ProfileSetupRoute for returning verified password user with null displayName`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Authenticated(verifiedUserNoName, incompleteProfileNoName)
        )
        assertEquals(ProfileSetupRoute, destination)
    }

    @Test
    fun `determineStartDestination returns ProfileSetupRoute for returning verified password user with blank displayName`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Authenticated(verifiedUserBlankName, incompleteProfileBlankName)
        )
        assertEquals(ProfileSetupRoute, destination)
    }

    @Test
    fun `determineStartDestination returns ProfileSetupRoute for returning verified password user with null familyRole`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Authenticated(verifiedUser, incompleteProfileNoRole)
        )
        assertEquals(ProfileSetupRoute, destination)
    }

    @Test
    fun `determineStartDestination returns AuthRoute for returning unverified password user regardless of profile`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Authenticated(unverifiedUser, completeProfile)
        )
        assertEquals(AuthRoute, destination)
    }

    @Test
    fun `determineStartDestination returns DashboardRoute for returning Google user with complete profile`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Authenticated(googleUser, completeGoogleProfile)
        )
        assertEquals(DashboardRoute, destination)
    }

    @Test
    fun `determineStartDestination returns ProfileSetupRoute for returning Google user with null profile`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Authenticated(googleUser, profile = null)
        )
        assertEquals(ProfileSetupRoute, destination)
    }

    @Test
    fun `determineStartDestination returns ProfileSetupRoute for returning Google user with incomplete profile`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Authenticated(googleUser, incompleteGoogleProfileNoRole)
        )
        assertEquals(ProfileSetupRoute, destination)
    }

    @Test
    fun `determineStartDestination returns null when authState is Error`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Error("Supabase connection timeout")
        )
        assertNull(destination)
    }
}
