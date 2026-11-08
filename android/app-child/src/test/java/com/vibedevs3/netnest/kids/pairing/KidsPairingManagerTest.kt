package com.vibedevs3.netnest.kids.pairing

import android.content.Context
import android.content.SharedPreferences
import com.vibedevs3.netnest.kids.security.PinSessionManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class KidsPairingManagerTest {

    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private lateinit var pinSessionManager: PinSessionManager
    private val memoryStorage = mutableMapOf<String, Any>()

    @BeforeEach
    fun setUp() {
        context = mockk()
        prefs = mockk()
        editor = mockk()
        pinSessionManager = mockk(relaxed = true)

        every { context.getSharedPreferences("netnest_kids_pairing", Context.MODE_PRIVATE) } returns prefs
        every { pinSessionManager.getStoredPin() } returns "1234"

        every { prefs.getBoolean(any(), any()) } answers {
            memoryStorage[firstArg()] as? Boolean ?: secondArg()
        }
        every { prefs.getString("box_ip", any()) } answers {
            memoryStorage["box_ip"] as? String ?: secondArg()
        }
        every { prefs.getInt("profile_id", any()) } answers {
            memoryStorage["profile_id"] as? Int ?: secondArg()
        }
        every { prefs.getString("child_name", any()) } answers {
            memoryStorage["child_name"] as? String ?: secondArg()
        }

        every { prefs.edit() } returns editor
        every { editor.putBoolean(any(), any()) } answers {
            memoryStorage[firstArg()] = secondArg()
            editor
        }
        every { editor.putString(any(), any()) } answers {
            memoryStorage[firstArg()] = secondArg()
            editor
        }
        every { editor.putInt(any(), any()) } answers {
            memoryStorage[firstArg()] = secondArg()
            editor
        }
        every { editor.remove(any()) } answers {
            memoryStorage.remove(firstArg())
            editor
        }
        every { editor.apply() } returns Unit
    }

    @Test
    fun `default state is unpaired and setup not complete`() {
        val manager = KidsPairingManager(context, pinSessionManager)
        val info = manager.getPairingInfo()
        assertFalse(info.isPaired)
        assertFalse(info.isSetupComplete)
        assertEquals(KidsPairingManager.DEFAULT_BOX_IP, info.boxIp)
    }

    @Test
    fun `savePairing saves all fields and updates pin with setup incomplete`() {
        val manager = KidsPairingManager(context, pinSessionManager)
        manager.savePairing(
            boxIp = "192.168.0.171",
            profileId = 3,
            childName = "Brother",
            parentPin = "5678"
        )

        val info = manager.getPairingInfo()
        assertTrue(info.isPaired)
        assertFalse(info.isSetupComplete)
        assertEquals("192.168.0.171", info.boxIp)
        assertEquals(3, info.profileId)
        assertEquals("Brother", info.childName)

        verify { pinSessionManager.setPin("5678") }
    }

    @Test
    fun `setSetupComplete updates setup complete flag and clearPairing resets it`() {
        val manager = KidsPairingManager(context, pinSessionManager)
        manager.savePairing("192.168.0.171", 1, "Maya", "1234")
        assertFalse(manager.getPairingInfo().isSetupComplete)

        manager.setSetupComplete(true)
        assertTrue(manager.getPairingInfo().isSetupComplete)

        manager.clearPairing()
        val afterClear = manager.getPairingInfo()
        assertFalse(afterClear.isPaired)
        assertFalse(afterClear.isSetupComplete)
    }

    @Test
    fun `parsePairingPayload correctly parses URI format`() {
        val manager = KidsPairingManager(context, pinSessionManager)
        val payload = "netnest://pair?box=192.168.0.171&profile=2&name=Sister&pin=9999"
        val parsed = manager.parsePairingPayload(payload)

        assertNotNull(parsed)
        assertEquals("192.168.0.171", parsed!!.boxIp)
        assertEquals(2, parsed.profileId)
        assertEquals("Sister", parsed.childName)
        assertEquals("9999", parsed.parentPin)
    }

    @Test
    fun `parsePairingPayload correctly parses colon delimited format`() {
        val manager = KidsPairingManager(context, pinSessionManager)
        val payload = "192.168.0.171:5:Junior:4321"
        val parsed = manager.parsePairingPayload(payload)

        assertNotNull(parsed)
        assertEquals("192.168.0.171", parsed!!.boxIp)
        assertEquals(5, parsed.profileId)
        assertEquals("Junior", parsed.childName)
        assertEquals("4321", parsed.parentPin)
    }

    @Test
    fun `parsePairingPayload correctly parses 4-digit numeric code`() {
        val manager = KidsPairingManager(context, pinSessionManager)
        val parsed = manager.parsePairingPayload("1234")

        assertNotNull(parsed)
        assertEquals(KidsPairingManager.DEFAULT_BOX_IP, parsed!!.boxIp)
        assertEquals(1, parsed.profileId)
        assertEquals(KidsPairingManager.DEFAULT_CHILD_NAME, parsed.childName)
        assertEquals("1234", parsed.parentPin)
    }

    @Test
    fun `parsePairingPayload returns null for invalid payload`() {
        val manager = KidsPairingManager(context, pinSessionManager)
        assertNull(manager.parsePairingPayload(""))
        assertNull(manager.parsePairingPayload("not a valid pairing string"))
    }
}
