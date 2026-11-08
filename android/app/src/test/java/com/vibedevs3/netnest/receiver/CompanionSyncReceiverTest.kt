package com.vibedevs3.netnest.receiver

import com.vibedevs3.netnest.domain.profile.repository.CompanionPairingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class CompanionSyncReceiverTest {

    private class FakeCompanionPairingRepository : CompanionPairingRepository {
        val paired = mutableMapOf<Int, Boolean>()
        val pin = mutableMapOf<Int, String>()
        val device = mutableMapOf<Int, String?>()

        override fun isCompanionPaired(profileId: Int): Boolean = paired[profileId] ?: false
        override fun setCompanionPaired(profileId: Int, isPaired: Boolean) { paired[profileId] = isPaired }
        override fun observeCompanionPaired(profileId: Int): Flow<Boolean> = flowOf(isCompanionPaired(profileId))
        override fun getCompanionPin(profileId: Int): String = pin[profileId] ?: ""
        override fun setCompanionPin(profileId: Int, pin: String) { this.pin[profileId] = pin }
        override fun observeCompanionPin(profileId: Int): Flow<String> = flowOf(getCompanionPin(profileId))
        override fun getCompanionDeviceName(profileId: Int): String? = device[profileId]
        override fun setCompanionDeviceName(profileId: Int, deviceName: String?) { device[profileId] = deviceName }
        override fun clearPairing(profileId: Int) {
            paired.remove(profileId)
            pin.remove(profileId)
            device.remove(profileId)
        }
    }

    private lateinit var receiver: CompanionSyncReceiver
    private lateinit var repository: FakeCompanionPairingRepository

    @BeforeEach
    fun setup() {
        receiver = CompanionSyncReceiver()
        repository = FakeCompanionPairingRepository()
        receiver.companionPairingRepository = repository
    }

    @Test
    fun `ACTION_COMPANION_PAIRED marks profile paired and persists pin`() {
        receiver.handleAction(
            action = CompanionSyncReceiver.ACTION_COMPANION_PAIRED,
            profileId = 2,
            pin = "7890",
            deviceName = "Pixel 9"
        )

        assertTrue(repository.isCompanionPaired(2))
        assertEquals("7890", repository.getCompanionPin(2))
        assertEquals("Pixel 9", repository.getCompanionDeviceName(2))
    }

    @Test
    fun `ACTION_COMPANION_PIN_CHANGED updates companion pin and marks paired`() {
        receiver.handleAction(
            action = CompanionSyncReceiver.ACTION_COMPANION_PIN_CHANGED,
            profileId = 3,
            pin = "1357",
            deviceName = null
        )

        assertTrue(repository.isCompanionPaired(3))
        assertEquals("1357", repository.getCompanionPin(3))
    }

    @Test
    fun `ACTION_COMPANION_UNPAIRED clears pairing in repository`() {
        repository.setCompanionPaired(4, true)
        repository.setCompanionPin(4, "9999")

        receiver.handleAction(
            action = CompanionSyncReceiver.ACTION_COMPANION_UNPAIRED,
            profileId = 4,
            pin = null,
            deviceName = null
        )

        assertFalse(repository.isCompanionPaired(4))
        assertEquals("", repository.getCompanionPin(4))
    }
}
