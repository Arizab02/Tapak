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
import androidx.compose.ui.graphics.Shape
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

@Immutable
data class TapakCornerTokens(
  val extraSmall: Dp = 4.dp,
  val small: Dp = 8.dp,
  val medium: Dp = 12.dp,
  val large: Dp = 16.dp,
  val extraLarge: Dp = 20.dp,
)

val LocalTapakCornerTokens = staticCompositionLocalOf { TapakCornerTokens() }

fun cornerTokensFor(cornerStyle: CornerStyle): TapakCornerTokens {
  return when (cornerStyle) {
    CornerStyle.CRISP ->
      TapakCornerTokens(
        extraSmall = 2.dp,
        small = 4.dp,
        medium = 6.dp,
        large = 8.dp,
        extraLarge = 10.dp,
      )
    CornerStyle.STANDARD_M3 ->
      TapakCornerTokens(
        extraSmall = 4.dp,
        small = 8.dp,
        medium = 12.dp,
        large = 16.dp,
        extraLarge = 20.dp,
      )
    CornerStyle.EXPRESSIVE ->
      TapakCornerTokens(
        extraSmall = 8.dp,
        small = 14.dp,
        medium = 20.dp,
        large = 28.dp,
        extraLarge = 32.dp,
      )
  }
}

@Composable
fun tapakBottomSheetShape(): Shape {
  val xl = LocalTapakCornerTokens.current.extraLarge
  return RoundedCornerShape(topStart = xl, topEnd = xl, bottomStart = 0.dp, bottomEnd = 0.dp)
}

fun buildShapes(cornerStyle: CornerStyle): Shapes {
  val tokens = cornerTokensFor(cornerStyle)
  return Shapes(
    extraSmall = RoundedCornerShape(tokens.extraSmall),
    small = RoundedCornerShape(tokens.small),
    medium = RoundedCornerShape(tokens.medium),
    large = RoundedCornerShape(tokens.large),
    extraLarge = RoundedCornerShape(tokens.extraLarge),
  )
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

  val cornerTokens = cornerTokensFor(settings.cornerStyle)

  CompositionLocalProvider(
    LocalTapakSpacing provides spacing,
    LocalTapakCornerTokens provides cornerTokens,
  ) {
    MaterialTheme(
      colorScheme = baseScheme,
      typography = AppTypography,
      shapes = buildShapes(settings.cornerStyle),
      content = content,
    )
  }
}
