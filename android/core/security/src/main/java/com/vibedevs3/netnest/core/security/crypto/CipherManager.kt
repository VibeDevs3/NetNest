package com.vibedevs3.netnest.core.security.crypto

interface CipherManager {
    fun encrypt(plaintext: String): ByteArray
    fun decrypt(ciphertext: ByteArray): String
}
