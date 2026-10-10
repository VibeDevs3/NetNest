package com.vibedevs3.netnest.data.auth.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DataStoreAppSettingsRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @TempDir
    lateinit var tempDir: File

    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: DataStoreAppSettingsRepository
    private lateinit var mockContext: Context

    @BeforeEach
    fun setup() {
        val testFile = File(tempDir, "app_settings.preferences_pb")
        dataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { testFile }
        )
        repository = DataStoreAppSettingsRepository(dataStore)
    }

    @Test
    fun `isOnboardingCompleted emits false by default`() = testScope.runTest {
        val isCompleted = repository.isOnboardingCompleted.first()
        assertEquals(false, isCompleted)
    }

    @Test
    fun `setOnboardingCompleted updates value to true`() = testScope.runTest {
        repository.setOnboardingCompleted(true)
        val isCompleted = repository.isOnboardingCompleted.first()
        assertEquals(true, isCompleted)
    }
}
