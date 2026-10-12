package com.vibedevs3.netnest

import com.vibedevs3.netnest.feature.auth.navigation.AuthRoute
import com.vibedevs3.netnest.feature.auth.navigation.OnboardingRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.io.IOException

class StartupRoutingTest {

    @Test
    fun `determineStartDestination returns null when initial result is null (loading)`() {
        val destination = StartupRouting.determineStartDestination(null)
        assertNull(destination)
    }

    @Test
    fun `determineStartDestination returns null when result is failure (disk error)`() {
        val destination = StartupRouting.determineStartDestination(Result.failure(IOException("Disk error")))
        assertNull(destination)
    }

    @Test
    fun `determineStartDestination returns OnboardingRoute for fresh install (false)`() {
        val destination = StartupRouting.determineStartDestination(Result.success(false))
        assertEquals(OnboardingRoute, destination)
    }

    @Test
    fun `determineStartDestination returns AuthRoute for returning user (true)`() {
        val destination = StartupRouting.determineStartDestination(Result.success(true))
        assertEquals(AuthRoute, destination)
    }
}
