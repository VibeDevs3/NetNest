package com.vibedevs3.netnest.data.health.repository

import com.vibedevs3.netnest.core.network.BoxUrlValidator
import com.vibedevs3.netnest.data.health.remote.dto.HealthResponseDto
import com.vibedevs3.netnest.domain.health.model.BoxHealth
import com.vibedevs3.netnest.domain.health.repository.HealthRepository
import kotlinx.coroutines.Dispatchers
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
    client: OkHttpClient?
) : HealthRepository {

    @Inject
    constructor(json: Json) : this(json, null)

    private val httpClient: OkHttpClient = client ?: OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    override suspend fun probeHealth(candidateBaseUrl: String): Result<BoxHealth> = withContext(Dispatchers.IO) {
        val validation = BoxUrlValidator.normalizeAndValidate(candidateBaseUrl)
        val normalizedBaseUrl = validation.getOrElse { return@withContext Result.failure(it) }

        val healthUrl = "${normalizedBaseUrl}health"
        val request = Request.Builder()
            .url(healthUrl)
            .get()
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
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
}
