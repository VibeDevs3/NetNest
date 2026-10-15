package com.vibedevs3.netnest.data.auth.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.vibedevs3.netnest.core.security.storage.TokenDataStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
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
    private lateinit var tokenDataStore: TokenDataStore
    private lateinit var repository: DataStoreAppSettingsRepository

    @BeforeEach
    fun setup() {
        val testFile = File(tempDir, "app_settings.preferences_pb")
        dataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { testFile }
        )
        tokenDataStore = mockk(relaxed = true)
        repository = DataStoreAppSettingsRepository(dataStore, tokenDataStore)
    }

    @Test
    fun `isOnboardingCompleted emits false by default`() = testScope.runTest {
        val result = repository.isOnboardingCompleted.first()
        assertTrue(result.isSuccess)
        assertEquals(false, result.getOrNull())
    }

    @Test
    fun `setOnboardingCompleted updates value to true`() = testScope.runTest {
        val writeResult = repository.setOnboardingCompleted(true)
        assertTrue(writeResult.isSuccess)

        val result = repository.isOnboardingCompleted.first()
        assertTrue(result.isSuccess)
        assertEquals(true, result.getOrNull())
    }

    @Test
    fun `isOnboardingCompleted emits failure when dataStore emits exception`() = testScope.runTest {
        val failingDataStore = mockk<DataStore<Preferences>>()
        every { failingDataStore.data } returns kotlinx.coroutines.flow.flow {
            throw java.io.IOException("Disk read error")
        }
        val failingRepo = DataStoreAppSettingsRepository(failingDataStore, tokenDataStore)
        val result = failingRepo.isOnboardingCompleted.first()
        assertTrue(result.isFailure)
        assertEquals("Disk read error", result.exceptionOrNull()?.message)
    }

    @Test
    fun `setOnboardingCompleted returns failure when edit throws exception`() = testScope.runTest {
        val failingDataStore = mockk<DataStore<Preferences>>()
        every { failingDataStore.data } returns kotlinx.coroutines.flow.emptyFlow()
        io.mockk.coEvery { failingDataStore.updateData(any()) } throws java.io.IOException("Disk write error")
        val failingRepo = DataStoreAppSettingsRepository(failingDataStore, tokenDataStore)
        val writeResult = failingRepo.setOnboardingCompleted(true)
        assertTrue(writeResult.isFailure)
    }

    @Test
    fun `boxBaseUrl emits null by default`() = testScope.runTest {
        val result = repository.boxBaseUrl.first()
        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
    }

    @Test
    fun `setBoxBaseUrl normalizes and persists valid LAN URL`() = testScope.runTest {
        val result = repository.setBoxBaseUrl("192.168.0.171:8000")
        assertTrue(result.isSuccess)

        val persisted = repository.boxBaseUrl.first()
        assertTrue(persisted.isSuccess)
        assertEquals("http://192.168.0.171:8000/api/v1/", persisted.getOrNull())

        val getResult = repository.getBoxBaseUrl()
        assertTrue(getResult.isSuccess)
        assertEquals("http://192.168.0.171:8000/api/v1/", getResult.getOrNull())

        assertEquals("http://192.168.0.171:8000/api/v1/", repository.getBaseUrl())
    }

    @Test
    fun `setBoxBaseUrl rejects invalid host and does not persist`() = testScope.runTest {
        val result = repository.setBoxBaseUrl("http://google.com")
        assertTrue(result.isFailure)

        val persisted = repository.boxBaseUrl.first()
        assertTrue(persisted.isSuccess)
        assertNull(persisted.getOrNull())
    }

    @Test
    fun `setBoxBaseUrl clears token when host changes`() = testScope.runTest {
        // Set first host
        repository.setBoxBaseUrl("192.168.0.171:8000")

        // Switch host to another LAN IP
        repository.setBoxBaseUrl("192.168.1.50:8000")

        // Token must be cleared to prevent token leakage across hosts
        coVerify(atLeast = 1) { tokenDataStore.clearToken() }
    }

    @Test
    fun `clearBoxBaseUrl removes persisted URL and clears token`() = testScope.runTest {
        repository.setBoxBaseUrl("192.168.0.171:8000")
        val clearResult = repository.clearBoxBaseUrl()
        assertTrue(clearResult.isSuccess)

        val persisted = repository.boxBaseUrl.first()
        assertTrue(persisted.isSuccess)
        assertNull(persisted.getOrNull())

        assertNull(repository.getBaseUrl())
        coVerify(atLeast = 1) { tokenDataStore.clearToken() }
    }
}
