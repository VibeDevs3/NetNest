package com.vibedevs3.netnest.core.security.storage

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vibedevs3.netnest.core.security.crypto.AndroidKeyStoreCipherManager
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EncryptedTokenDataStoreTest {

    private lateinit var context: Context
    private lateinit var cipherManager: AndroidKeyStoreCipherManager
    private lateinit var tokenDataStore: EncryptedTokenDataStore

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        cipherManager = AndroidKeyStoreCipherManager()
        tokenDataStore = EncryptedTokenDataStore(context, cipherManager)
    }

    @After
    fun teardown() = runBlocking {
        tokenDataStore.clearToken()
    }

    @Test
    fun testSaveAndRetrieveToken() = runBlocking {
        val originalToken = "mock_token_abc123"
        tokenDataStore.saveToken(originalToken)

        val retrievedToken = tokenDataStore.getToken()
        assertEquals(originalToken, retrievedToken)
    }

    @Test
    fun testClearToken() = runBlocking {
        tokenDataStore.saveToken("to_be_deleted")
        tokenDataStore.clearToken()

        val retrievedToken = tokenDataStore.getToken()
        assertNull(retrievedToken)
    }

    @Test
    fun testFlowEmitsNullOnClear() = runBlocking {
        tokenDataStore.saveToken("some_token")
        val firstRead = tokenDataStore.tokenFlow.firstOrNull()
        assertEquals("some_token", firstRead)

        tokenDataStore.clearToken()
        val secondRead = tokenDataStore.tokenFlow.firstOrNull()
        assertNull(secondRead)
    }

    @Test
    fun testAEADBadTagTriggersWipeSequence() = runBlocking {
        // Save a valid token first using the real cipher manager
        tokenDataStore.saveToken("valid_token_123")
        
        // Create a fake cipher manager that always throws AEADBadTagException
        val fakeCipherManager = object : com.vibedevs3.netnest.core.security.crypto.CipherManager {
            override fun encrypt(plaintext: String): ByteArray = byteArrayOf()
            override fun decrypt(ciphertext: ByteArray): String {
                throw javax.crypto.AEADBadTagException("Simulated bad tag")
            }
        }
        
        // Wrap the existing dataStore with the fake cipher manager
        val fakeDataStore = EncryptedTokenDataStore(context, fakeCipherManager)
        
        // When we try to read, it will decode the base64, pass to fakeCipherManager,
        // throw AEADBadTagException, catch it, call clearToken(), and return null.
        val result = fakeDataStore.getToken()
        
        assertNull(result)
        
        // Verify that the actual dataStore was wiped by reading with the real cipher manager again
        assertNull(tokenDataStore.getToken())
    }
}
