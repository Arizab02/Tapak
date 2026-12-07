package com.tapak.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tapak.app.data.preferences.AppSettings
import com.tapak.app.data.preferences.CornerStyle
import com.tapak.app.data.preferences.ThemeMode
import com.tapak.app.data.preferences.UiDensity

@Immutable
data class TapakSpacing(
  val cardPadding: Dp = 16.dp,
  val itemSpacing: Dp = 12.dp,
  val sectionSpacing: Dp = 20.dp,
  val screenPadding: Dp = 16.dp,
)

val LocalTapakSpacing = staticCompositionLocalOf { TapakSpacing() }

fun buildShapes(cornerStyle: CornerStyle): Shapes {
  return when (cornerStyle) {
    CornerStyle.CRISP ->
      Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(18.dp),
      )
    CornerStyle.STANDARD_M3 ->
      Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
      )
    CornerStyle.EXPRESSIVE ->
      Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(34.dp),
      )
  }
}

@Composable
fun TapakTheme(
  settings: AppSettings = AppSettings(),
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark =
    when (settings.themeMode) {
      ThemeMode.SYSTEM -> systemDark
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  val context = LocalContext.current
  val baseScheme =
    if (settings.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val dyn = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      if (isDark && settings.amoledDark) {
        dyn.copy(
          background = Color.Black,
          surface = Color.Black,
          surfaceContainerLowest = Color.Black,
          surfaceContainerLow = Color(0xFF0C0D10),
          surfaceContainer = Color(0xFF14161B),
          surfaceContainerHigh = Color(0xFF1C1F26),
          surfaceContainerHighest = Color(0xFF252831),
        )
      } else {
        dyn
      }
    } else {
      M3ColorGenerator.buildCustomColorScheme(
        primaryHex = settings.customPrimaryHex,
        secondaryHex = settings.customSecondaryHex,
        tertiaryHex = settings.customTertiaryHex,
        isDark = isDark,
        amoledDark = settings.amoledDark,
      )
    }

  val spacing =
    when (settings.uiDensity) {
      UiDensity.COMFORTABLE -> TapakSpacing()
      UiDensity.COMPACT ->
        TapakSpacing(
          cardPadding = 12.dp,
          itemSpacing = 8.dp,
          sectionSpacing = 14.dp,
          screenPadding = 14.dp,
        )
    }

  CompositionLocalProvider(LocalTapakSpacing provides spacing) {
    MaterialTheme(
      colorScheme = baseScheme,
      typography = AppTypography,
      shapes = buildShapes(settings.cornerStyle),
      content = content,
    )
  }
}
