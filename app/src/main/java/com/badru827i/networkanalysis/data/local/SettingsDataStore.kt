package com.badru827i.networkanalysis.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.badru827i.networkanalysis.data.model.AppSettings
import com.badru827i.networkanalysis.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "network_analysis_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_PING_HOST = stringPreferencesKey("default_ping_host")
        val DEFAULT_HTTPS_URL = stringPreferencesKey("default_https_url")
        val TIMEOUT_SECONDS = intPreferencesKey("timeout_seconds")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
            val theme = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK)
            AppSettings(
                themeMode = theme,
                defaultPingHost = prefs[Keys.DEFAULT_PING_HOST] ?: "1.1.1.1",
                defaultHttpsUrl = prefs[Keys.DEFAULT_HTTPS_URL] ?: "https://www.google.com/generate_204",
                timeoutSeconds = (prefs[Keys.TIMEOUT_SECONDS] ?: 8).coerceIn(3, 20),
                saveHistory = prefs[Keys.SAVE_HISTORY] ?: true
            )
        }

    val onboardingCompletedFlow: Flow<Boolean> = context.dataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs -> prefs[Keys.ONBOARDING_COMPLETED] ?: false }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateDefaultPingHost(host: String) {
        context.dataStore.edit { it[Keys.DEFAULT_PING_HOST] = host.trim().ifEmpty { "1.1.1.1" } }
    }

    suspend fun updateDefaultHttpsUrl(url: String) {
        context.dataStore.edit {
            it[Keys.DEFAULT_HTTPS_URL] = url.trim().ifEmpty { "https://www.google.com/generate_204" }
        }
    }

    suspend fun updateTimeoutSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.TIMEOUT_SECONDS] = seconds.coerceIn(3, 20) }
    }

    suspend fun updateSaveHistory(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SAVE_HISTORY] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}
