package com.vibedevs3.netnest.core.security.storage

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vibedevs3.netnest.core.security.crypto.CipherManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import javax.crypto.AEADBadTagException
import java.security.GeneralSecurityException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_prefs")

class EncryptedTokenDataStore(
    private val context: Context,
    private val cipherManager: CipherManager
) : TokenDataStore {

    private val tokenKey = stringPreferencesKey("encrypted_token")

    override val tokenFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        val encryptedTokenBase64 = preferences[tokenKey] ?: return@map null
        try {
            val ciphertext = Base64.decode(encryptedTokenBase64, Base64.NO_WRAP)
            cipherManager.decrypt(ciphertext)
        } catch (e: AEADBadTagException) {
            // Triggers explicit wipe-and-logout sequence
            clearToken()
            null
        } catch (e: GeneralSecurityException) {
            clearToken()
            null
        } catch (e: IllegalArgumentException) {
            clearToken()
            null
        }
    }

    override suspend fun saveToken(token: String) {
        val ciphertext = cipherManager.encrypt(token)
        val encryptedTokenBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        context.dataStore.edit { preferences ->
            preferences[tokenKey] = encryptedTokenBase64
        }
    }

    override suspend fun getToken(): String? {
        return tokenFlow.firstOrNull()
    }

    override suspend fun clearToken() {
        context.dataStore.edit { preferences ->
            preferences.remove(tokenKey)
        }
    }
}
