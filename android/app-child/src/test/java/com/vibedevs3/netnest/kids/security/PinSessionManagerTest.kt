package com.vibedevs3.netnest.kids.security

import android.content.Context
import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class PinSessionManagerTest {

    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private val memoryStorage = mutableMapOf<String, String>()

    @BeforeEach
    fun setUp() {
        context = mockk()
        prefs = mockk()
        editor = mockk()

        every { context.getSharedPreferences("netnest_kids_security", Context.MODE_PRIVATE) } returns prefs

        every { prefs.getString("parent_pin", any()) } answers {
            memoryStorage["parent_pin"] ?: secondArg()
        }

        every { prefs.edit() } returns editor
        every { editor.putString(any(), any()) } answers {
            memoryStorage[firstArg()] = secondArg()
            editor
        }
        every { editor.apply() } returns Unit
    }

    @Test
    fun `default pin is 1234`() {
        val manager = PinSessionManager(context)
        assertEquals("1234", manager.getStoredPin())
    }

    @Test
    fun `verifyPin with correct pin unlocks session`() {
        val manager = PinSessionManager(context)
        assertFalse(manager.isSessionUnlocked())

        val isCorrect = manager.verifyPin("1234")
        assertTrue(isCorrect)
        assertTrue(manager.isSessionUnlocked())
    }

    @Test
    fun `verifyPin with wrong pin fails and keeps session locked`() {
        val manager = PinSessionManager(context)
        assertFalse(manager.isSessionUnlocked())

        val isCorrect = manager.verifyPin("9999")
        assertFalse(isCorrect)
        assertFalse(manager.isSessionUnlocked())
    }

    @Test
    fun `setPin updates stored pin and subsequent verification uses new pin`() {
        val manager = PinSessionManager(context)
        manager.setPin("4321")

        assertEquals("4321", manager.getStoredPin())
        assertFalse(manager.verifyPin("1234"))
        assertTrue(manager.verifyPin("4321"))
    }

    @Test
    fun `lockSession immediately relocks session`() {
        val manager = PinSessionManager(context)
        manager.unlockSession()
        assertTrue(manager.isSessionUnlocked())

        manager.lockSession()
        assertFalse(manager.isSessionUnlocked())
    }

    @Test
    fun `changePin with correct current pin and valid 4-digit new pin succeeds and updates pin`() {
        val manager = PinSessionManager(context)
        val result = manager.changePin("1234", "5678")

        assertTrue(result.isSuccess)
        assertEquals("5678", manager.getStoredPin())
        assertTrue(manager.isSessionUnlocked())
    }

    @Test
    fun `changePin with incorrect current pin returns failure`() {
        val manager = PinSessionManager(context)
        val result = manager.changePin("0000", "5678")

        assertTrue(result.isFailure)
        assertEquals("1234", manager.getStoredPin())
    }

    @Test
    fun `changePin with invalid length returns failure`() {
        val manager = PinSessionManager(context)
        val resultShort = manager.changePin("1234", "12")
        val resultLong = manager.changePin("1234", "12345")

        assertTrue(resultShort.isFailure)
        assertTrue(resultLong.isFailure)
        assertEquals("1234", manager.getStoredPin())
    }

    @Test
    fun `changePin with non-digit characters returns failure`() {
        val manager = PinSessionManager(context)
        val result = manager.changePin("1234", "12a4")

        assertTrue(result.isFailure)
        assertEquals("1234", manager.getStoredPin())
    }
}
