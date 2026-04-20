package com.emergent.stryker.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.emergent.stryker.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "stryker_prefs")

class SettingsStore(private val context: Context) {

    private val KEY_BACKEND_URL = stringPreferencesKey("backend_url")
    private val KEY_BIOMETRIC_HISTORY = booleanPreferencesKey("biometric_history")

    val backendUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_BACKEND_URL] ?: BuildConfig.BACKEND_URL
    }

    val biometricHistoryFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_BIOMETRIC_HISTORY] ?: false
    }

    suspend fun setBackendUrl(url: String) {
        context.dataStore.edit { it[KEY_BACKEND_URL] = url.trim() }
    }

    suspend fun setBiometricHistory(enabled: Boolean) {
        context.dataStore.edit { it[KEY_BIOMETRIC_HISTORY] = enabled }
    }

    suspend fun isBiometricHistoryEnabled(): Boolean = biometricHistoryFlow.first()
}
