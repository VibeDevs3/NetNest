package com.vibedevs3.netnest.data.profile.repository

import android.content.Context
import android.content.SharedPreferences
import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class PreferencesCompanionPairingRepositoryTest {

    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private lateinit var repository: PreferencesCompanionPairingRepository
    private val prefValues = mutableMapOf<String, Any?>()
    private val listeners = mutableListOf<SharedPreferences.OnSharedPreferenceChangeListener>()

    @BeforeEach
    fun setup() {
        context = mockk(relaxed = true)
        prefs = mockk(relaxed = true)
        editor = mockk(relaxed = true)

        prefValues.clear()
        listeners.clear()

        every { context.getSharedPreferences(any(), any()) } returns prefs
        every { prefs.edit() } returns editor

        every { prefs.getBoolean(any(), any()) } answers {
            val key = firstArg<String>()
            val def = secondArg<Boolean>()
            (prefValues[key] as? Boolean) ?: def
        }

        every { prefs.getString(any(), any()) } answers {
            val key = firstArg<String>()
            val def = secondArg<String?>()
            (prefValues[key] as? String) ?: def
        }

        every { editor.putBoolean(any(), any()) } answers {
            val key = firstArg<String>()
            val value = secondArg<Boolean>()
            prefValues[key] = value
            editor
        }

        every { editor.putString(any(), any()) } answers {
            val key = firstArg<String>()
            val value = secondArg<String?>()
            prefValues[key] = value
            editor
        }

        every { editor.remove(any()) } answers {
            val key = firstArg<String>()
            prefValues.remove(key)
            editor
        }

        every { editor.apply() } answers {
            listeners.forEach { it.onSharedPreferenceChanged(prefs, null) }
        }

        every { prefs.registerOnSharedPreferenceChangeListener(any()) } answers {
            listeners.add(firstArg())
        }

        every { prefs.unregisterOnSharedPreferenceChangeListener(any()) } answers {
            listeners.remove(firstArg())
        }

        repository = PreferencesCompanionPairingRepository(context)
    }

    @Test
    fun `isCompanionPaired returns default false when empty`() {
        assertFalse(repository.isCompanionPaired(1))
    }

    @Test
    fun `setCompanionPaired persists value and clearPairing removes it`() {
        repository.setCompanionPaired(1, true)
        assertTrue(repository.isCompanionPaired(1))

        repository.clearPairing(1)
        assertFalse(repository.isCompanionPaired(1))
    }

    @Test
    fun `setCompanionPin persists and retrieves pin`() {
        repository.setCompanionPin(1, "4321")
        assertEquals("4321", repository.getCompanionPin(1))
    }

    @Test
    fun `observeCompanionPaired emits updates when pairing status changes`() = runTest {
        repository.observeCompanionPaired(1).test {
            assertEquals(false, awaitItem())

            repository.setCompanionPaired(1, true)
            assertEquals(true, awaitItem())

            repository.clearPairing(1)
            assertEquals(false, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeCompanionPin emits updates when pin changes`() = runTest {
        repository.observeCompanionPin(1).test {
            assertEquals("", awaitItem())

            repository.setCompanionPin(1, "8888")
            assertEquals("8888", awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }
}
