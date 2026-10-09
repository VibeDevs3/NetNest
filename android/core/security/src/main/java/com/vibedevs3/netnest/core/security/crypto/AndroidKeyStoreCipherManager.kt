package com.vibedevs3.netnest.core.security.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidKeyStoreCipherManager : CipherManager {

    private val keyAlias = "netnest_auth_key"
    private val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun getSecretKey(): SecretKey {
        return try {
            (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey ?: createSecretKey()
        } catch (e: Exception) {
            // If the Keystore is corrupted, delete the alias and create a new key.
            // This will cause old encrypted data to fail decryption (safe wipe).
            keyStore.deleteEntry(keyAlias)
            createSecretKey()
        }
    }

    private fun createSecretKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            // No lockscreen constraints as per Task 4 explicitly requested
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    override fun encrypt(plaintext: String): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())
        
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        
        // Payload format: [IV_LENGTH: 1 byte] + [IV] + [Ciphertext]
        val payload = ByteArray(1 + iv.size + ciphertext.size)
        payload[0] = iv.size.toByte()
        System.arraycopy(iv, 0, payload, 1, iv.size)
        System.arraycopy(ciphertext, 0, payload, 1 + iv.size, ciphertext.size)
        
        return payload
    }

    override fun decrypt(ciphertext: ByteArray): String {
        if (ciphertext.isEmpty()) {
            throw IllegalArgumentException("Ciphertext is empty")
        }
        
        val ivLength = ciphertext[0].toInt()
        if (ivLength <= 0 || ciphertext.size < 1 + ivLength) {
            throw IllegalArgumentException("Ciphertext too short to contain a valid IV")
        }
        
        val iv = ciphertext.copyOfRange(1, 1 + ivLength)
        val actualCiphertext = ciphertext.copyOfRange(1 + ivLength, ciphertext.size)
        
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), spec)
        
        val plaintextBytes = cipher.doFinal(actualCiphertext)
        return String(plaintextBytes, Charsets.UTF_8)
    }
}
