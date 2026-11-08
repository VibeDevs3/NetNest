package com.vibedevs3.netnest.kids.pairing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

sealed class PairingVerificationResult {
    data class Success(val info: PairingInfo) : PairingVerificationResult()
    data class BoxUnreachable(val host: String, val message: String) : PairingVerificationResult()
    data class InvalidCode(val message: String) : PairingVerificationResult()
    data class RateLimited(val remainingSeconds: Int) : PairingVerificationResult()
}

@Singleton
class PairingVerificationService @Inject constructor(
    private val kidsPairingManager: KidsPairingManager
) {
    private var failedAttempts = 0
    private var lastFailedTimestamp = 0L

    companion object {
        private const val MAX_FAILED_ATTEMPTS = 3
        private const val LOCKOUT_DURATION_MS = 30_000L // 30 seconds
        private const val CONNECT_TIMEOUT_MS = 3_500
        private const val READ_TIMEOUT_MS = 3_500
    }

    suspend fun verifyAndPair(
        boxIp: String,
        profileId: Int,
        childName: String,
        parentPin: String
    ): PairingVerificationResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()

        // 1. Anti-Brute-Force Rate Limiting Check
        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            val elapsed = now - lastFailedTimestamp
            if (elapsed < LOCKOUT_DURATION_MS) {
                val remainingSec = ((LOCKOUT_DURATION_MS - elapsed) / 1000).toInt() + 1
                return@withContext PairingVerificationResult.RateLimited(remainingSec)
            } else {
                failedAttempts = 0
            }
        }

        // 2. Syntax / Format Validation
        val cleanHost = boxIp.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore(":")
            .trimEnd('/', '\\')

        if (cleanHost.isBlank() || !isValidHostOrIp(cleanHost)) {
            recordFailure()
            return@withContext PairingVerificationResult.InvalidCode(
                "Invalid Box address '$boxIp'. Please provide a valid IP address."
            )
        }

        if (profileId <= 0) {
            recordFailure()
            return@withContext PairingVerificationResult.InvalidCode(
                "Invalid profile ID ($profileId). Profile ID must be a positive number."
            )
        }

        val cleanPin = parentPin.trim()
        if (cleanPin.length != 4 || !cleanPin.all { it.isDigit() }) {
            recordFailure()
            return@withContext PairingVerificationResult.InvalidCode(
                "Parent PIN must be exactly 4 digits."
            )
        }

        // 3. Network Pre-Flight Handshake (Probe http://<host>:8000/api/v1/health)
        val targetPort = if (boxIp.contains(":")) {
            boxIp.substringAfter(":").toIntOrNull() ?: 8000
        } else {
            8000
        }

        val healthUrlString = "http://$cleanHost:$targetPort/api/v1/health"
        try {
            val url = URL(healthUrlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()

                // Verify Box identity
                if (!responseBody.contains("status") && !responseBody.contains("api")) {
                    recordFailure()
                    return@withContext PairingVerificationResult.InvalidCode(
                        "The device at $cleanHost:$targetPort is not a recognized NetNest Box."
                    )
                }

                // SUCCESS: Reset failure counter & commit pairing
                failedAttempts = 0
                val cleanName = childName.trim().ifBlank { "Child Device" }
                kidsPairingManager.savePairing(
                    boxIp = cleanHost,
                    profileId = profileId,
                    childName = cleanName,
                    parentPin = cleanPin
                )

                val savedInfo = kidsPairingManager.getPairingInfo()
                return@withContext PairingVerificationResult.Success(savedInfo)

            } else {
                connection.disconnect()
                recordFailure()
                return@withContext PairingVerificationResult.BoxUnreachable(
                    cleanHost,
                    "NetNest Box returned error HTTP $responseCode. Please check your setup."
                )
            }
        } catch (_: Exception) {
            recordFailure()
            return@withContext PairingVerificationResult.BoxUnreachable(
                cleanHost,
                "Cannot reach NetNest Box at $cleanHost:$targetPort. Make sure this phone is connected to your Home Wi-Fi."
            )
        }
    }

    fun resetRateLimit() {
        failedAttempts = 0
        lastFailedTimestamp = 0L
    }

    private fun recordFailure() {
        failedAttempts++
        lastFailedTimestamp = System.currentTimeMillis()
    }

    private fun isValidHostOrIp(host: String): Boolean {
        if (host.equals("localhost", ignoreCase = true) || host.endsWith(".local", ignoreCase = true)) {
            return true
        }
        val parts = host.split(".")
        if (parts.size != 4) return false
        return parts.all { part ->
            part.toIntOrNull()?.let { it in 0..255 } == true
        }
    }
}
