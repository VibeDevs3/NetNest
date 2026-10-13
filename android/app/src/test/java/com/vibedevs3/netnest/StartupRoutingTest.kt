package com.vibedevs3.netnest

import com.vibedevs3.netnest.domain.auth.model.CloudUser
import com.vibedevs3.netnest.feature.auth.navigation.AuthRoute
import com.vibedevs3.netnest.feature.auth.navigation.OnboardingRoute
import com.vibedevs3.netnest.feature.dashboard.navigation.DashboardRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.io.IOException

class StartupRoutingTest {

    private val testUser = CloudUser(
        uid = "test-uid-123",
        email = "parent@example.com",
        displayName = "Parent User"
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
                authState = StartupAuthState.Authenticated(testUser)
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
                authState = StartupAuthState.Authenticated(testUser)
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
            authState = StartupAuthState.Authenticated(testUser)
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
    fun `determineStartDestination returns DashboardRoute for returning authenticated user restoring session`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            authState = StartupAuthState.Authenticated(testUser)
        )
        assertEquals(DashboardRoute, destination)
    }
}
