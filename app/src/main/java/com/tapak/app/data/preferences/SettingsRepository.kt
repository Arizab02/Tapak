package com.tapak.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.tapakDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "tapak_settings")

class SettingsRepository(private val context: Context) {

  private object Keys {
    val LANGUAGE = stringPreferencesKey("language")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
    val AMOLED_DARK = booleanPreferencesKey("amoled_dark")
    val CUSTOM_PRIMARY_HEX = stringPreferencesKey("custom_primary_hex")
    val CUSTOM_SECONDARY_HEX = stringPreferencesKey("custom_secondary_hex")
    val CUSTOM_TERTIARY_HEX = stringPreferencesKey("custom_tertiary_hex")
    val CORNER_STYLE = stringPreferencesKey("corner_style")
    val UI_DENSITY = stringPreferencesKey("ui_density")
    val PINNED_WIDGET_HABIT_ID = longPreferencesKey("pinned_widget_habit_id")
    val LAST_BACKUP_EPOCH_MILLIS = longPreferencesKey("last_backup_epoch_millis")
  }

  val settingsFlow: Flow<AppSettings> =
    context.tapakDataStore.data.map { prefs -> prefs.toAppSettings() }

  suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()

  suspend fun setLanguage(language: AppLanguage) {
    context.tapakDataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  suspend fun setThemeMode(themeMode: ThemeMode) {
    context.tapakDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
  }

  suspend fun setUseDynamicColor(enabled: Boolean) {
    context.tapakDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
  }

  suspend fun setAmoledDark(enabled: Boolean) {
    context.tapakDataStore.edit { it[Keys.AMOLED_DARK] = enabled }
  }

  suspend fun setCustomColors(primaryHex: String, secondaryHex: String, tertiaryHex: String) {
    context.tapakDataStore.edit { prefs ->
      prefs[Keys.CUSTOM_PRIMARY_HEX] = normalizeHex(primaryHex, "#0B57D0")
      prefs[Keys.CUSTOM_SECONDARY_HEX] = normalizeHex(secondaryHex, "#4A6278")
      prefs[Keys.CUSTOM_TERTIARY_HEX] = normalizeHex(tertiaryHex, "#006B5E")
      prefs[Keys.USE_DYNAMIC_COLOR] = false
    }
  }

  suspend fun setCornerStyle(cornerStyle: CornerStyle) {
    context.tapakDataStore.edit { it[Keys.CORNER_STYLE] = cornerStyle.name }
  }

  suspend fun setUiDensity(uiDensity: UiDensity) {
    context.tapakDataStore.edit { it[Keys.UI_DENSITY] = uiDensity.name }
  }

  suspend fun setPinnedWidgetHabitId(habitId: Long) {
    context.tapakDataStore.edit { it[Keys.PINNED_WIDGET_HABIT_ID] = habitId }
  }

  suspend fun setLastBackupEpochMillis(epochMillis: Long) {
    context.tapakDataStore.edit { it[Keys.LAST_BACKUP_EPOCH_MILLIS] = epochMillis }
  }

  suspend fun applyFullSettings(settings: AppSettings) {
    context.tapakDataStore.edit { prefs ->
      prefs[Keys.LANGUAGE] = settings.language.name
      prefs[Keys.THEME_MODE] = settings.themeMode.name
      prefs[Keys.USE_DYNAMIC_COLOR] = settings.useDynamicColor
      prefs[Keys.AMOLED_DARK] = settings.amoledDark
      prefs[Keys.CUSTOM_PRIMARY_HEX] = normalizeHex(settings.customPrimaryHex, "#0B57D0")
      prefs[Keys.CUSTOM_SECONDARY_HEX] = normalizeHex(settings.customSecondaryHex, "#4A6278")
      prefs[Keys.CUSTOM_TERTIARY_HEX] = normalizeHex(settings.customTertiaryHex, "#006B5E")
      prefs[Keys.CORNER_STYLE] = settings.cornerStyle.name
      prefs[Keys.UI_DENSITY] = settings.uiDensity.name
      prefs[Keys.PINNED_WIDGET_HABIT_ID] = settings.pinnedWidgetHabitId
      prefs[Keys.LAST_BACKUP_EPOCH_MILLIS] = settings.lastBackupEpochMillis
    }
  }

  private fun Preferences.toAppSettings(): AppSettings {
    return AppSettings(
      language =
        runCatching { AppLanguage.valueOf(this[Keys.LANGUAGE] ?: "") }
          .getOrDefault(AppLanguage.SYSTEM),
      themeMode =
        runCatching { ThemeMode.valueOf(this[Keys.THEME_MODE] ?: "") }
          .getOrDefault(ThemeMode.SYSTEM),
      useDynamicColor = this[Keys.USE_DYNAMIC_COLOR] ?: false,
      amoledDark = this[Keys.AMOLED_DARK] ?: false,
      customPrimaryHex = this[Keys.CUSTOM_PRIMARY_HEX] ?: "#0B57D0",
      customSecondaryHex = this[Keys.CUSTOM_SECONDARY_HEX] ?: "#4A6278",
      customTertiaryHex = this[Keys.CUSTOM_TERTIARY_HEX] ?: "#006B5E",
      cornerStyle =
        runCatching { CornerStyle.valueOf(this[Keys.CORNER_STYLE] ?: "") }
          .getOrDefault(CornerStyle.STANDARD_M3),
      uiDensity =
        runCatching { UiDensity.valueOf(this[Keys.UI_DENSITY] ?: "") }
          .getOrDefault(UiDensity.COMFORTABLE),
      pinnedWidgetHabitId = this[Keys.PINNED_WIDGET_HABIT_ID] ?: -1L,
      lastBackupEpochMillis = this[Keys.LAST_BACKUP_EPOCH_MILLIS] ?: 0L,
    )
  }

  private fun normalizeHex(raw: String, fallback: String): String {
    val cleaned = raw.trim().removePrefix("#").uppercase()
    return if (cleaned.length == 6 && cleaned.all { it in '0'..'9' || it in 'A'..'F' }) {
      "#$cleaned"
    } else {
      fallback
    }
  }
}
