package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dialer_prefs")

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

data class UserPreferences(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val keypadTonesEnabled: Boolean = true,
  val hapticFeedbackEnabled: Boolean = true,
  val wifiCallingEnabled: Boolean = true,
)

class UserPreferencesRepository(private val context: Context) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val KEYPAD_TONES = booleanPreferencesKey("keypad_tones")
    val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    val WIFI_CALLING_ENABLED = booleanPreferencesKey("wifi_calling_enabled")
  }

  val userPreferences: Flow<UserPreferences> =
    context.dataStore.data.map { prefs ->
      val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
      val themeMode =
        ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.SYSTEM
      UserPreferences(
        themeMode = themeMode,
        keypadTonesEnabled = prefs[Keys.KEYPAD_TONES] ?: true,
        hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
        wifiCallingEnabled = prefs[Keys.WIFI_CALLING_ENABLED] ?: true,
      )
    }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setKeypadTones(enabled: Boolean) {
    context.dataStore.edit { it[Keys.KEYPAD_TONES] = enabled }
  }

  suspend fun setHapticFeedback(enabled: Boolean) {
    context.dataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
  }

  suspend fun setWifiCallingEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.WIFI_CALLING_ENABLED] = enabled }
  }
}
