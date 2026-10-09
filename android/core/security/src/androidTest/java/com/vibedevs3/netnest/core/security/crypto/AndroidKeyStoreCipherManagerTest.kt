package com.vibedevs3.netnest.core.security.crypto

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import javax.crypto.AEADBadTagException

@RunWith(AndroidJUnit4::class)
class AndroidKeyStoreCipherManagerTest {

    private val cipherManager = AndroidKeyStoreCipherManager()

    @Test
    fun testEncryptionAndDecryptionRoundtrip() {
        val originalToken = "mock_jwt_token_12345"
        val ciphertext = cipherManager.encrypt(originalToken)
        val decryptedToken = cipherManager.decrypt(ciphertext)
        
        assertEquals(originalToken, decryptedToken)
    }

    @Test
    fun testEncryptionProducesUniqueIVs() {
        val originalToken = "mock_jwt_token_12345"
        val ciphertext1 = cipherManager.encrypt(originalToken)
        val ciphertext2 = cipherManager.encrypt(originalToken)
        
        // Ensure that the output arrays are different due to unique IV generation
        assertNotEquals(ciphertext1.toList(), ciphertext2.toList())
    }

    @Test
    fun testTamperingTriggersAEADBadTagException() {
        val originalToken = "mock_jwt_token_12345"
        val ciphertext = cipherManager.encrypt(originalToken)
        
        // Tamper with the last byte (authentication tag or ciphertext)
        ciphertext[ciphertext.size - 1] = (ciphertext[ciphertext.size - 1].toInt() xor 0xFF).toByte()
        
        assertThrows(AEADBadTagException::class.java) {
            cipherManager.decrypt(ciphertext)
        }
    }
}
