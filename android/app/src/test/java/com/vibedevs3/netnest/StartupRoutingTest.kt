package com.vibedevs3.netnest

import com.vibedevs3.netnest.feature.auth.navigation.AuthRoute
import com.vibedevs3.netnest.feature.auth.navigation.OnboardingRoute
import com.vibedevs3.netnest.feature.dashboard.navigation.DashboardRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.io.IOException

class StartupRoutingTest {

    @Test
    fun `determineStartDestination returns null when initial result is null (loading)`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = null,
            isAuthenticated = false
        )
        assertNull(destination)
    }

    @Test
    fun `determineStartDestination returns null when result is failure (disk error)`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.failure(IOException("Disk error")),
            isAuthenticated = false
        )
        assertNull(destination)
    }

    @Test
    fun `determineStartDestination returns OnboardingRoute for fresh install (false)`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(false),
            isAuthenticated = false
        )
        assertEquals(OnboardingRoute, destination)
    }

    @Test
    fun `determineStartDestination returns AuthRoute for returning unauthenticated user`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            isAuthenticated = false
        )
        assertEquals(AuthRoute, destination)
    }

    @Test
    fun `determineStartDestination returns DashboardRoute for returning authenticated user`() {
        val destination = StartupRouting.determineStartDestination(
            onboardingResult = Result.success(true),
            isAuthenticated = true
        )
        assertEquals(DashboardRoute, destination)
    }
}
