package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.giftyPrefs: DataStore<Preferences> by preferencesDataStore(name = "gifty_preferences")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class LocalPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val preferredCurrency: String = "USD",
    val notificationsEnabled: Boolean = true,
    val onboardingSeen: Boolean = false,
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY = stringPreferencesKey("preferred_currency")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
    }

    val preferences: Flow<LocalPrefs> = context.giftyPrefs.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM
        LocalPrefs(
            themeMode = theme,
            preferredCurrency = prefs[Keys.CURRENCY] ?: "USD",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            onboardingSeen = prefs[Keys.ONBOARDING_SEEN] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.giftyPrefs.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setCurrency(currency: String) {
        context.giftyPrefs.edit { it[Keys.CURRENCY] = currency }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.giftyPrefs.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun markOnboardingSeen() {
        context.giftyPrefs.edit { it[Keys.ONBOARDING_SEEN] = true }
    }
}
