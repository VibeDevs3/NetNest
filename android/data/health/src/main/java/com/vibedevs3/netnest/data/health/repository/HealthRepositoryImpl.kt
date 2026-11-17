package com.vibedevs3.netnest.data.health.repository

import com.vibedevs3.netnest.core.network.BoxUrlValidator
import com.vibedevs3.netnest.data.health.remote.FilteringPauseRequestDto
import com.vibedevs3.netnest.data.health.remote.FilteringUpdateDto
import com.vibedevs3.netnest.data.health.remote.SystemApi
import com.vibedevs3.netnest.data.health.remote.WifiConfigRequestDto
import com.vibedevs3.netnest.data.health.remote.WifiNetworkDto
import com.vibedevs3.netnest.data.health.remote.dto.HealthResponseDto
import com.vibedevs3.netnest.domain.health.model.AvailableWifiNetwork
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.model.BoxSystemInfo
import com.vibedevs3.netnest.domain.health.model.FilteringState
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import dagger.Lazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthRepositoryImpl internal constructor(
    private val json: Json,
    client: OkHttpClient?,
    private val systemApiLazy: Lazy<SystemApi>?
) : HealthRepository {

    @Inject
    constructor(
        json: Json,
        systemApiLazy: Lazy<SystemApi>
    ) : this(json, null, systemApiLazy)

    internal constructor(
        json: Json,
        client: OkHttpClient?
    ) : this(json, client, null)

    private val httpClient: OkHttpClient = client ?: OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    /** Short-timeout clients used by LAN sweeps, keyed by timeout so sweeps stay fast. */
    private val fastClients = java.util.concurrent.ConcurrentHashMap<Long, OkHttpClient>()

    private fun fastClient(timeoutMs: Long): OkHttpClient =
        fastClients.getOrPut(timeoutMs) {
            OkHttpClient.Builder()
                .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                .retryOnConnectionFailure(false)
                .build()
        }

    override suspend fun probeHealth(candidateBaseUrl: String): Result<BoxHealth> =
        probeWith(candidateBaseUrl, httpClient)

    override suspend fun probeHealthFast(
        candidateBaseUrl: String,
        timeoutMs: Long
    ): Result<BoxHealth> = probeWith(candidateBaseUrl, fastClient(timeoutMs))

    private suspend fun probeWith(
        candidateBaseUrl: String,
        client: OkHttpClient
    ): Result<BoxHealth> = withContext(Dispatchers.IO) {
        val validation = BoxUrlValidator.normalizeAndValidate(candidateBaseUrl)
        val normalizedBaseUrl = validation.getOrElse { return@withContext Result.failure(it) }

        val healthUrl = "${normalizedBaseUrl}health"
        val request = Request.Builder()
            .url(healthUrl)
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("Health probe failed with HTTP status ${response.code}")
                    )
                }

                val body = response.body?.string()
                    ?: return@withContext Result.failure(IOException("Empty response body from health probe"))

                val dto = json.decodeFromString<HealthResponseDto>(body)
                Result.success(dto.toDomain())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getFilteringStatus(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val api = systemApiLazy?.get()
                ?: return@withContext Result.failure(IllegalStateException("SystemApi not available"))
            val response = api.getFilteringStatus()
            Result.success(response.filteringEnabled)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setFilteringStatus(enabled: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val api = systemApiLazy?.get()
                ?: return@withContext Result.failure(IllegalStateException("SystemApi not available"))
            val response = api.setFilteringStatus(FilteringUpdateDto(enabled = enabled))
            Result.success(response.filteringEnabled)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getFilteringState(): Result<FilteringState> = withContext(Dispatchers.IO) {
        try {
            val api = systemApiLazy?.get()
                ?: return@withContext Result.failure(IllegalStateException("SystemApi not available"))
            Result.success(api.getFilteringStatus().toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun pauseFiltering(durationMinutes: Int): Result<FilteringState> =
        withContext(Dispatchers.IO) {
            try {
                val api = systemApiLazy?.get()
                    ?: return@withContext Result.failure(IllegalStateException("SystemApi not available"))
                val response = api.pauseFiltering(
                    FilteringPauseRequestDto(durationMinutes = durationMinutes)
                )
                Result.success(response.toDomain())
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun resumeFiltering(): Result<FilteringState> = withContext(Dispatchers.IO) {
        try {
            val api = systemApiLazy?.get()
                ?: return@withContext Result.failure(IllegalStateException("SystemApi not available"))
            Result.success(api.resumeFiltering().toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getSystemInfo(): Result<BoxSystemInfo> = withContext(Dispatchers.IO) {
        try {
            val api = systemApiLazy?.get()
                ?: return@withContext Result.failure(IllegalStateException("SystemApi not available"))
            Result.success(api.getSystemInfo().toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun factoryReset(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val api = systemApiLazy?.get()
                ?: return@withContext Result.failure(IllegalStateException("SystemApi not available"))
            api.factoryReset()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun scanWifi(): Result<List<AvailableWifiNetwork>> = withContext(Dispatchers.IO) {
        try {
            val api = systemApiLazy?.get()
                ?: return@withContext Result.failure(IllegalStateException("SystemApi not available"))

            var attempts = 0
            while (attempts < 3) {
                attempts++
                val response = api.scanWifi()
                if (response.code() == 200) {
                    val bodyString = response.body()?.string().orEmpty()
                    val dtoList = json.decodeFromString<List<WifiNetworkDto>>(bodyString)
                    return@withContext Result.success(dtoList.map { it.toDomain() })
                } else if (response.code() == 202) {
                    if (attempts < 3) {
                        delay(1500)
                    }
                } else {
                    return@withContext Result.failure(IOException("Wi-Fi scan failed with status ${response.code()}"))
                }
            }
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun configureWifi(ssid: String, password: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val api = systemApiLazy?.get()
                ?: return@withContext Result.failure(IllegalStateException("SystemApi not available"))
            val response = api.configureWifi(WifiConfigRequestDto(ssid = ssid, password = password))
            if (response.status == "saved") {
                Result.success(Unit)
            } else {
                Result.failure(IOException("Failed to configure Wi-Fi: ${response.message}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
