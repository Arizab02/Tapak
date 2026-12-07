package com.tapak.app.data.preferences

import kotlinx.serialization.Serializable

@Serializable
enum class AppLanguage {
  SYSTEM,
  INDONESIAN,
  ENGLISH,
}

@Serializable
enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

@Serializable
enum class CornerStyle {
  CRISP,
  STANDARD_M3,
  EXPRESSIVE,
}

@Serializable
enum class UiDensity {
  COMFORTABLE,
  COMPACT,
}

@Serializable
data class AppSettings(
  val language: AppLanguage = AppLanguage.SYSTEM,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val useDynamicColor: Boolean = false,
  val amoledDark: Boolean = false,
  val customPrimaryHex: String = "#0B57D0",
  val customSecondaryHex: String = "#4A6278",
  val customTertiaryHex: String = "#006B5E",
  val cornerStyle: CornerStyle = CornerStyle.STANDARD_M3,
  val uiDensity: UiDensity = UiDensity.COMFORTABLE,
  val pinnedWidgetHabitId: Long = -1L,
  val lastBackupEpochMillis: Long = 0L,
)
