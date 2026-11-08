package com.vibedevs3.netnest.kids.pairing

import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class PairingVerificationServiceTest {

    private lateinit var kidsPairingManager: KidsPairingManager
    private lateinit var service: PairingVerificationService

    @BeforeEach
    fun setUp() {
        kidsPairingManager = mockk(relaxed = true)
        service = PairingVerificationService(kidsPairingManager)
    }

    @Test
    fun `verifyAndPair rejects invalid host format`() = runTest {
        val result = service.verifyAndPair(
            boxIp = "not-an-ip-address@@@",
            profileId = 1,
            childName = "Maya",
            parentPin = "1234"
        )
        assertTrue(result is PairingVerificationResult.InvalidCode)
        verify(exactly = 0) { kidsPairingManager.savePairing(any(), any(), any(), any()) }
    }

    @Test
    fun `verifyAndPair rejects invalid profile ID`() = runTest {
        val result = service.verifyAndPair(
            boxIp = "192.168.0.171",
            profileId = 0,
            childName = "Maya",
            parentPin = "1234"
        )
        assertTrue(result is PairingVerificationResult.InvalidCode)
        verify(exactly = 0) { kidsPairingManager.savePairing(any(), any(), any(), any()) }
    }

    @Test
    fun `verifyAndPair rejects non-4-digit PIN`() = runTest {
        val result = service.verifyAndPair(
            boxIp = "192.168.0.171",
            profileId = 1,
            childName = "Maya",
            parentPin = "12"
        )
        assertTrue(result is PairingVerificationResult.InvalidCode)
        verify(exactly = 0) { kidsPairingManager.savePairing(any(), any(), any(), any()) }
    }

    @Test
    fun `verifyAndPair returns BoxUnreachable when host cannot be reached`() = runTest {
        // Use non-routable test address
        val result = service.verifyAndPair(
            boxIp = "192.0.2.1",
            profileId = 1,
            childName = "Maya",
            parentPin = "1234"
        )
        assertTrue(result is PairingVerificationResult.BoxUnreachable)
        verify(exactly = 0) { kidsPairingManager.savePairing(any(), any(), any(), any()) }
    }

    @Test
    fun `verifyAndPair enforces rate limiting after 3 consecutive failures`() = runTest {
        service.verifyAndPair("invalid", 1, "Maya", "1234")
        service.verifyAndPair("invalid", 1, "Maya", "1234")
        service.verifyAndPair("invalid", 1, "Maya", "1234")

        val result = service.verifyAndPair("192.168.0.171", 1, "Maya", "1234")
        assertTrue(result is PairingVerificationResult.RateLimited)
        val rateLimited = result as PairingVerificationResult.RateLimited
        assertTrue(rateLimited.remainingSeconds > 0)
        verify(exactly = 0) { kidsPairingManager.savePairing(any(), any(), any(), any()) }
    }
}
