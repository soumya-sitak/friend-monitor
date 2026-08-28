package com.friendmonitor.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "session")

class SessionManager(private val context: Context) {
    private val tokenKey = stringPreferencesKey("token")
    private val encryptionKeyKey = stringPreferencesKey("encryption_key")
    private val userIdKey = stringPreferencesKey("user_id")
    private val displayNameKey = stringPreferencesKey("display_name")
    private val emailKey = stringPreferencesKey("email")
    private val phoneKey = stringPreferencesKey("phone_number")
    private val apiBaseUrlKey = stringPreferencesKey("api_base_url")
    private val consentKey = stringPreferencesKey("consent_given")

    val tokenFlow: Flow<String?> = context.dataStore.data.map { it[tokenKey] }

    val consentFlow: Flow<Boolean> = context.dataStore.data.map { it[consentKey] == "true" }

    suspend fun setConsentGiven() {
        context.dataStore.edit { prefs ->
            prefs[consentKey] = "true"
        }
    }

    suspend fun saveSession(
        token: String,
        user: User,
        encryptionKey: String? = null,
    ) {
        context.dataStore.edit { prefs ->
            prefs[tokenKey] = token
            prefs[userIdKey] = user.id
            prefs[displayNameKey] = user.displayName
            prefs[emailKey] = user.email
            prefs[phoneKey] = user.phoneNumber ?: ""
            if (encryptionKey != null) {
                prefs[encryptionKeyKey] = encryptionKey
            }
        }
    }

    suspend fun saveEncryptionKey(key: String) {
        context.dataStore.edit { prefs ->
            prefs[encryptionKeyKey] = key
        }
    }

    suspend fun getEncryptionKey(): String? {
        return context.dataStore.data.first()[encryptionKeyKey]
    }

    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }

    suspend fun getToken(): String? {
        return context.dataStore.data.first()[tokenKey]
    }
}
