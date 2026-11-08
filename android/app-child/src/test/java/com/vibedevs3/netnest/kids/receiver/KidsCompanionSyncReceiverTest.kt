package com.vibedevs3.netnest.kids.receiver

import android.content.Context
import android.content.Intent
import com.vibedevs3.netnest.kids.pairing.KidsPairingManager
import com.vibedevs3.netnest.kids.pairing.PairingInfo
import com.vibedevs3.netnest.kids.security.PinSessionManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class KidsCompanionSyncReceiverTest {

    private lateinit var receiver: KidsCompanionSyncReceiver
    private lateinit var pinSessionManager: PinSessionManager
    private lateinit var kidsPairingManager: KidsPairingManager
    private lateinit var context: Context

    @BeforeEach
    fun setup() {
        receiver = KidsCompanionSyncReceiver()
        pinSessionManager = mockk(relaxed = true)
        kidsPairingManager = mockk(relaxed = true)
        context = mockk(relaxed = true)

        receiver.pinSessionManager = pinSessionManager
        receiver.kidsPairingManager = kidsPairingManager
    }

    @Test
    fun `ACTION_COMPANION_PIN_CHANGED updates pin in pinSessionManager`() {
        val intent = mockk<Intent>()
        every { intent.action } returns KidsCompanionSyncReceiver.ACTION_COMPANION_PIN_CHANGED
        every { intent.getStringExtra("newPin") } returns "5566"

        receiver.handleIntent(context, intent)
        verify { pinSessionManager.setPin("5566") }
    }

    @Test
    fun `ACTION_PARENT_UNPAIRED clears pairing in kidsPairingManager`() {
        val intent = mockk<Intent>()
        every { intent.action } returns KidsCompanionSyncReceiver.ACTION_PARENT_UNPAIRED

        receiver.handleIntent(context, intent)
        verify { kidsPairingManager.clearPairing() }
    }

    @Test
    fun `ACTION_QUERY_KIDS_STATUS queries status when device is paired`() {
        val pairingInfo = PairingInfo(
            isPaired = true,
            isSetupComplete = true,
            boxIp = "192.168.0.171",
            profileId = 1,
            childName = "Child Device",
            parentPin = "1234"
        )
        every { kidsPairingManager.getPairingInfo() } returns pairingInfo
        every { pinSessionManager.getStoredPin() } returns "1234"

        val intent = mockk<Intent>()
        every { intent.action } returns KidsCompanionSyncReceiver.ACTION_QUERY_KIDS_STATUS

        receiver.handleIntent(context, intent)
        verify { kidsPairingManager.getPairingInfo() }
        verify { pinSessionManager.getStoredPin() }
    }
}
