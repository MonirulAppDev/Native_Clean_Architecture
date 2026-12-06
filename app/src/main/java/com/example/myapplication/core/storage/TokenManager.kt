// [Phase 2 - Step 1] Added TokenManager interface and Jetpack DataStore implementation for encrypted access & refresh tokens
package com.example.myapplication.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface TokenManager {
    val accessToken: Flow<String?>
    val refreshToken: Flow<String?>
    suspend fun getAccessToken(): String?
    suspend fun getRefreshToken(): String?
    suspend fun saveTokens(accessToken: String, refreshToken: String)
    suspend fun saveAccessToken(accessToken: String)
    suspend fun clearTokens()
}

class DataStoreTokenManager(
    private val dataStore: DataStore<Preferences>,
    private val tokenCipher: TokenCipher
) : TokenManager {

    private val safePreferences: Flow<Preferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    override val accessToken: Flow<String?> = safePreferences.map { preferences ->
        preferences[KEY_ACCESS_TOKEN]?.let(tokenCipher::decrypt)
    }

    override val refreshToken: Flow<String?> = safePreferences.map { preferences ->
        preferences[KEY_REFRESH_TOKEN]?.let(tokenCipher::decrypt)
    }

    override suspend fun getAccessToken(): String? = accessToken.first()

    override suspend fun getRefreshToken(): String? = refreshToken.first()

    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        val encryptedAccess = tokenCipher.encrypt(accessToken)
        val encryptedRefresh = tokenCipher.encrypt(refreshToken)
        dataStore.edit { preferences ->
            preferences[KEY_ACCESS_TOKEN] = encryptedAccess
            preferences[KEY_REFRESH_TOKEN] = encryptedRefresh
        }
    }

    override suspend fun saveAccessToken(accessToken: String) {
        val encryptedAccess = tokenCipher.encrypt(accessToken)
        dataStore.edit { preferences ->
            preferences[KEY_ACCESS_TOKEN] = encryptedAccess
        }
    }

    override suspend fun clearTokens() {
        dataStore.edit { preferences ->
            preferences.remove(KEY_ACCESS_TOKEN)
            preferences.remove(KEY_REFRESH_TOKEN)
        }
    }

    private companion object {
        val KEY_ACCESS_TOKEN = stringPreferencesKey("encrypted_access_token")
        val KEY_REFRESH_TOKEN = stringPreferencesKey("encrypted_refresh_token")
    }
}
