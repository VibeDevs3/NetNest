package com.vibedevs3.netnest.data.auth.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.vibedevs3.netnest.core.network.BoxHostProvider
import com.vibedevs3.netnest.core.network.BoxUrlValidator
import com.vibedevs3.netnest.core.security.storage.TokenDataStore
import com.vibedevs3.netnest.domain.auth.repository.AppSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataStoreAppSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val tokenDataStore: TokenDataStore
) : AppSettingsRepository, BoxHostProvider {

    private object PreferencesKeys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val BOX_BASE_URL = stringPreferencesKey("box_base_url")
        val BOX_FLAVOR = stringPreferencesKey("box_flavor")
    }

    override val isOnboardingCompleted: Flow<Result<Boolean>> = dataStore.data
        .map { preferences ->
            Result.success(preferences[PreferencesKeys.ONBOARDING_COMPLETED] ?: false)
        }
        .catch { exception ->
            emit(Result.failure(exception))
        }

    override suspend fun setOnboardingCompleted(completed: Boolean): Result<Unit> {
        return try {
            dataStore.edit { preferences ->
                preferences[PreferencesKeys.ONBOARDING_COMPLETED] = completed
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override val boxBaseUrl: Flow<Result<String?>> = dataStore.data
        .map { preferences ->
            val stored = preferences[PreferencesKeys.BOX_BASE_URL]
            if (stored?.contains("192.168.4.1") == true) {
                // Purge temporary setup hotspot gateway from permanent store
                Result.success(null)
            } else {
                Result.success(stored)
            }
        }
        .catch { exception ->
            emit(Result.failure(exception))
        }

    override suspend fun getBoxBaseUrl(): Result<String?> {
        return try {
            val prefs = dataStore.data.firstOrNull()
            val stored = prefs?.get(PreferencesKeys.BOX_BASE_URL)
            if (stored?.contains("192.168.4.1") == true) {
                clearBoxBaseUrl()
                Result.success(null)
            } else {
                Result.success(stored)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setBoxBaseUrl(url: String): Result<Unit> {
        val validationResult = BoxUrlValidator.normalizeAndValidate(url)
        val normalizedUrl = validationResult.getOrElse { return Result.failure(it) }

        if (normalizedUrl.contains("192.168.4.1")) {
            return Result.failure(
                IllegalArgumentException("192.168.4.1 is a temporary setup hotspot gateway and cannot be set as a permanent Box address")
            )
        }

        return try {
            val currentPrefs = dataStore.data.firstOrNull()
            val currentUrl = currentPrefs?.get(PreferencesKeys.BOX_BASE_URL)
            val currentHost = currentUrl?.toHttpUrlOrNull()?.host
            val newHost = normalizedUrl.toHttpUrlOrNull()?.host

            dataStore.edit { preferences ->
                preferences[PreferencesKeys.BOX_BASE_URL] = normalizedUrl
            }

            // Credential/token scoping: If the host changes, clear stored local token
            // to prevent token leakage across distinct hosts.
            if (currentHost != null && newHost != null && !currentHost.equals(newHost, ignoreCase = true)) {
                tokenDataStore.clearToken()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun clearBoxBaseUrl(): Result<Unit> {
        return try {
            dataStore.edit { preferences ->
                preferences.remove(PreferencesKeys.BOX_BASE_URL)
                preferences.remove(PreferencesKeys.BOX_FLAVOR)
            }
            tokenDataStore.clearToken()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override val boxFlavor: Flow<Result<String?>> = dataStore.data
        .map { preferences ->
            Result.success(preferences[PreferencesKeys.BOX_FLAVOR])
        }
        .catch { exception ->
            emit(Result.failure(exception))
        }

    override val isLiteMode: Flow<Result<Boolean>> = dataStore.data
        .map { preferences ->
            val flavor = preferences[PreferencesKeys.BOX_FLAVOR]
            val isLite = flavor?.equals("esp32", ignoreCase = true) == true ||
                flavor?.contains("Lite", ignoreCase = true) == true
            Result.success(isLite)
        }
        .catch { exception ->
            emit(Result.failure(exception))
        }

    override suspend fun getBoxFlavor(): Result<String?> {
        return try {
            val prefs = dataStore.data.firstOrNull()
            Result.success(prefs?.get(PreferencesKeys.BOX_FLAVOR))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setBoxFlavor(flavor: String): Result<Unit> {
        return try {
            dataStore.edit { preferences ->
                preferences[PreferencesKeys.BOX_FLAVOR] = flavor
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun clearBoxFlavor(): Result<Unit> {
        return try {
            dataStore.edit { preferences ->
                preferences.remove(PreferencesKeys.BOX_FLAVOR)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @Volatile
    private var candidateBaseUrl: String? = null

    override fun setCandidateBaseUrl(url: String?) {
        candidateBaseUrl = url?.let { BoxUrlValidator.normalizeAndValidate(it).getOrNull() }
    }

    override fun getCandidateBaseUrl(): String? = candidateBaseUrl

    override fun getBaseUrl(): String? {
        return runBlocking {
            try {
                dataStore.data.firstOrNull()?.get(PreferencesKeys.BOX_BASE_URL)
            } catch (e: Exception) {
                null
            }
        }
    }
}

