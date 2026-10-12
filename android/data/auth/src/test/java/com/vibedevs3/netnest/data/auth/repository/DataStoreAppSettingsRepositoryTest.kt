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

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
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
        val result = repository.isOnboardingCompleted.first()
        assertEquals(true, result.isSuccess)
        assertEquals(false, result.getOrNull())
    }

    @Test
    fun `setOnboardingCompleted updates value to true`() = testScope.runTest {
        val writeResult = repository.setOnboardingCompleted(true)
        assertEquals(true, writeResult.isSuccess)

        val result = repository.isOnboardingCompleted.first()
        assertEquals(true, result.isSuccess)
        assertEquals(true, result.getOrNull())
    }

    @Test
    fun `isOnboardingCompleted emits failure when dataStore emits exception`() = testScope.runTest {
        val failingDataStore = mockk<DataStore<Preferences>>()
        every { failingDataStore.data } returns kotlinx.coroutines.flow.flow {
            throw java.io.IOException("Disk read error")
        }
        val failingRepo = DataStoreAppSettingsRepository(failingDataStore)
        val result = failingRepo.isOnboardingCompleted.first()
        assertEquals(true, result.isFailure)
        assertEquals("Disk read error", result.exceptionOrNull()?.message)
    }

    @Test
    fun `setOnboardingCompleted returns failure when edit throws exception`() = testScope.runTest {
        val failingDataStore = mockk<DataStore<Preferences>>()
        every { failingDataStore.data } returns kotlinx.coroutines.flow.emptyFlow()
        io.mockk.coEvery { failingDataStore.updateData(any()) } throws java.io.IOException("Disk write error")
        val failingRepo = DataStoreAppSettingsRepository(failingDataStore)
        val writeResult = failingRepo.setOnboardingCompleted(true)
        assertEquals(true, writeResult.isFailure)
    }
}
