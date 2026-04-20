package com.emergent.stryker.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.emergent.stryker.BuildConfig
import com.emergent.stryker.tools.LocalTools
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "stryker_prefs")

class SettingsStore(private val context: Context) {

    private val KEY_BACKEND_URL = stringPreferencesKey("backend_url")
    private val KEY_BIOMETRIC_HISTORY = booleanPreferencesKey("biometric_history")
    private val KEY_SHELL_HISTORY = stringPreferencesKey("shell_history")

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val backendUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_BACKEND_URL] ?: BuildConfig.BACKEND_URL
    }

    val biometricHistoryFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_BIOMETRIC_HISTORY] ?: false
    }

    val shellHistoryFlow: Flow<List<LocalTools.ExecResult>> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_SHELL_HISTORY] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<LocalTools.ExecResult>>(raw) }
            .getOrDefault(emptyList())
    }

    suspend fun setBackendUrl(url: String) {
        context.dataStore.edit { it[KEY_BACKEND_URL] = url.trim() }
    }

    suspend fun setBiometricHistory(enabled: Boolean) {
        context.dataStore.edit { it[KEY_BIOMETRIC_HISTORY] = enabled }
    }

    suspend fun isBiometricHistoryEnabled(): Boolean = biometricHistoryFlow.first()

    /** Keep last 20 entries to bound preferences size. */
    suspend fun setShellHistory(items: List<LocalTools.ExecResult>) {
        val capped = items.take(20)
        context.dataStore.edit { it[KEY_SHELL_HISTORY] = json.encodeToString(capped) }
    }

    suspend fun clearShellHistory() {
        context.dataStore.edit { it.remove(KEY_SHELL_HISTORY) }
    }
}
