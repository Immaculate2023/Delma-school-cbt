package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "schola_cbt_prefs")

data class UserPreferencesState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val highContrast: Boolean = false,
    val fontScaleMode: FontScaleMode = FontScaleMode.NORMAL,
    val simulatedOffline: Boolean = false,
    val activeUserId: Long? = null,
    val activeSessionToken: String? = null
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val SIMULATED_OFFLINE = booleanPreferencesKey("simulated_offline")
        val ACTIVE_USER_ID = longPreferencesKey("active_user_id")
        val ACTIVE_SESSION_TOKEN = stringPreferencesKey("active_session_token")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.dataStore.data.map { prefs ->
        UserPreferencesState(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            fontScaleMode = prefs[Keys.FONT_SCALE]?.let { runCatching { FontScaleMode.valueOf(it) }.getOrNull() }
                ?: FontScaleMode.NORMAL,
            simulatedOffline = prefs[Keys.SIMULATED_OFFLINE] ?: false,
            activeUserId = prefs[Keys.ACTIVE_USER_ID],
            activeSessionToken = prefs[Keys.ACTIVE_SESSION_TOKEN]
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setFontScale(mode: FontScaleMode) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = mode.name }
    }

    suspend fun setSimulatedOffline(offline: Boolean) {
        context.dataStore.edit { it[Keys.SIMULATED_OFFLINE] = offline }
    }

    suspend fun saveSession(userId: Long, sessionToken: String) {
        context.dataStore.edit {
            it[Keys.ACTIVE_USER_ID] = userId
            it[Keys.ACTIVE_SESSION_TOKEN] = sessionToken
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit {
            it.remove(Keys.ACTIVE_USER_ID)
            it.remove(Keys.ACTIVE_SESSION_TOKEN)
        }
    }
}
