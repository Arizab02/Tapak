package com.tapak.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.tapak.app.data.local.model.TodoStatus

@Immutable
data class SeedPalettePreset(
  val id: String,
  val labelEn: String,
  val labelId: String,
  val primaryHex: String,
  val secondaryHex: String,
  val tertiaryHex: String,
)

@Immutable
data class StatusColorPair(val container: Color, val content: Color)

object M3ColorGenerator {

  val CuratedPresets =
    listOf(
      SeedPalettePreset(
        id = "google_m3",
        labelEn = "Google M3 Cobalt",
        labelId = "Google M3 Kobalt",
        primaryHex = "#0B57D0",
        secondaryHex = "#4A6278",
        tertiaryHex = "#006B5E",
      ),
      SeedPalettePreset(
        id = "terracotta",
        labelEn = "M3 Warm Terracotta",
        labelId = "M3 Terakota Hangat",
        primaryHex = "#9A4523",
        secondaryHex = "#5D5F4B",
        tertiaryHex = "#2E6A5C",
      ),
      SeedPalettePreset(
        id = "emerald",
        labelEn = "M3 Forest Sage",
        labelId = "M3 Hijau Hutan",
        primaryHex = "#146C43",
        secondaryHex = "#4E6356",
        tertiaryHex = "#2B5F8A",
      ),
      SeedPalettePreset(
        id = "indigo_plum",
        labelEn = "M3 Editorial Indigo",
        labelId = "M3 Indigo Editorial",
        primaryHex = "#4753A7",
        secondaryHex = "#5A5D72",
        tertiaryHex = "#7A4E6A",
      ),
      SeedPalettePreset(
        id = "ink_mono",
        labelEn = "M3 High-Contrast Ink",
        labelId = "M3 Tinta Kontras",
        primaryHex = "#1F2937",
        secondaryHex = "#4B5563",
        tertiaryHex = "#0B57D0",
      ),
    )

  fun parseHexColor(hex: String, fallback: Color = Color(0xFF0B57D0)): Color {
    return runCatching {
        val normalized = if (hex.startsWith("#")) hex else "#$hex"
        Color(android.graphics.Color.parseColor(normalized))
      }
      .getOrDefault(fallback)
  }

  fun toHexString(color: Color): String {
    val rgb = color.toArgb() and 0xFFFFFF
    return String.format("#%06X", rgb)
  }

  fun buildCustomColorScheme(
    primaryHex: String,
    secondaryHex: String,
    tertiaryHex: String,
    isDark: Boolean,
    amoledDark: Boolean = false,
  ): ColorScheme {
    val pSeed = parseHexColor(primaryHex, Color(0xFF0B57D0))
    val sSeed = parseHexColor(secondaryHex, Color(0xFF4A6278))
    val tSeed = parseHexColor(tertiaryHex, Color(0xFF006B5E))

    return if (!isDark) {
      val primary = tone(pSeed, 0.36f)
      val onPrimary = contrastTextOn(primary)
      val primaryContainer = tone(pSeed, 0.89f, saturationScale = 0.75f)
      val onPrimaryContainer = tone(pSeed, 0.16f)

      val secondary = tone(sSeed, 0.40f)
      val onSecondary = contrastTextOn(secondary)
      val secondaryContainer = tone(sSeed, 0.90f, saturationScale = 0.65f)
      val onSecondaryContainer = tone(sSeed, 0.16f)

      val tertiary = tone(tSeed, 0.38f)
      val onTertiary = contrastTextOn(tertiary)
      val tertiaryContainer = tone(tSeed, 0.89f, saturationScale = 0.72f)
      val onTertiaryContainer = tone(tSeed, 0.16f)

      val surface = blendNeutralTint(Color(0xFFFCFDFE), pSeed, 0.02f)
      val surfaceLow = blendNeutralTint(Color(0xFFF5F7FA), pSeed, 0.03f)
      val surfaceStd = blendNeutralTint(Color(0xFFEEF1F6), pSeed, 0.04f)
      val surfaceHigh = blendNeutralTint(Color(0xFFE7ECF3), pSeed, 0.05f)
      val surfaceHighest = blendNeutralTint(Color(0xFFE0E6EE), pSeed, 0.06f)

      lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = surface,
        onBackground = Color(0xFF191C20),
        surface = surface,
        onSurface = Color(0xFF191C20),
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = Color(0xFF43474E),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surfaceStd,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest,
        outline = Color(0xFF74777F),
        outlineVariant = Color(0xFFC4C6D0),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
      )
    } else {
      val primary = tone(pSeed, 0.76f, saturationScale = 0.85f)
      val onPrimary = tone(pSeed, 0.18f)
      val primaryContainer = tone(pSeed, 0.28f, saturationScale = 0.85f)
      val onPrimaryContainer = tone(pSeed, 0.90f, saturationScale = 0.75f)

      val secondary = tone(sSeed, 0.75f, saturationScale = 0.72f)
      val onSecondary = tone(sSeed, 0.18f)
      val secondaryContainer = tone(sSeed, 0.27f, saturationScale = 0.70f)
      val onSecondaryContainer = tone(sSeed, 0.90f, saturationScale = 0.65f)

      val tertiary = tone(tSeed, 0.75f, saturationScale = 0.80f)
      val onTertiary = tone(tSeed, 0.17f)
      val tertiaryContainer = tone(tSeed, 0.27f, saturationScale = 0.80f)
      val onTertiaryContainer = tone(tSeed, 0.90f, saturationScale = 0.72f)

      val baseSurface = if (amoledDark) Color(0xFF000000) else blendNeutralTint(Color(0xFF111318), pSeed, 0.04f)
      val surfaceLowest = if (amoledDark) Color(0xFF000000) else blendNeutralTint(Color(0xFF0C0E12), pSeed, 0.03f)
      val surfaceLow = if (amoledDark) Color(0xFF0C0D10) else blendNeutralTint(Color(0xFF181B21), pSeed, 0.05f)
      val surfaceStd = if (amoledDark) Color(0xFF14161B) else blendNeutralTint(Color(0xFF1D2027), pSeed, 0.06f)
      val surfaceHigh = if (amoledDark) Color(0xFF1C1F26) else blendNeutralTint(Color(0xFF272A32), pSeed, 0.07f)
      val surfaceHighest = if (amoledDark) Color(0xFF252831) else blendNeutralTint(Color(0xFF32353E), pSeed, 0.08f)

      darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = baseSurface,
        onBackground = Color(0xFFE2E2E9),
        surface = baseSurface,
        onSurface = Color(0xFFE2E2E9),
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = Color(0xFFC4C6D0),
        surfaceContainerLowest = surfaceLowest,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surfaceStd,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest,
        outline = Color(0xFF8E9099),
        outlineVariant = Color(0xFF43474E),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
      )
    }
  }

  fun statusColors(status: TodoStatus, scheme: ColorScheme): StatusColorPair {
    return when (status) {
      TodoStatus.TO_DO ->
        StatusColorPair(scheme.secondaryContainer, scheme.onSecondaryContainer)
      TodoStatus.ON_GOING ->
        StatusColorPair(scheme.primaryContainer, scheme.onPrimaryContainer)
      TodoStatus.SUCCESS ->
        StatusColorPair(scheme.primary, scheme.onPrimary)
      TodoStatus.FAILED ->
        StatusColorPair(scheme.errorContainer, scheme.onErrorContainer)
      TodoStatus.SKIPPED ->
        StatusColorPair(scheme.surfaceContainerHighest, scheme.onSurfaceVariant)
    }
  }

  fun contrastTextOn(background: Color): Color =
    if (background.luminance() > 0.42f) Color(0xFF111318) else Color.White

  private fun tone(seed: Color, lightness: Float, saturationScale: Float = 1f): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    hsl[1] = (hsl[1] * saturationScale).coerceIn(0f, 1f)
    hsl[2] = lightness.coerceIn(0.05f, 0.96f)
    return Color(ColorUtils.HSLToColor(hsl))
  }

  private fun blendNeutralTint(neutral: Color, tint: Color, ratio: Float): Color {
    val blended = ColorUtils.blendARGB(neutral.toArgb(), tint.toArgb(), ratio)
    return Color(blended)
  }
}
