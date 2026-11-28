package com.example.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.core.model.AppLanguage
import com.example.core.model.NumeralMode
import com.example.core.model.ThemePreference

@Composable
fun RayaTheme(
  themePreference: ThemePreference = ThemePreference.SYSTEM,
  numeralMode: NumeralMode = NumeralMode.PERSIAN,
  appLanguage: AppLanguage = AppLanguage.FA,
  companyBrandHex: String? = null,
  content: @Composable () -> Unit,
) {
  val isDark = when (themePreference) {
    ThemePreference.SYSTEM -> isSystemInDarkTheme()
    ThemePreference.LIGHT -> false
    ThemePreference.DARK -> true
  }

  val companyAccent = parseHexColorOrDefault(
    hex = companyBrandHex,
    fallback = if (isDark) RayaColors.PrimaryDark else RayaColors.PrimaryLight,
  )

  val colorScheme = if (isDark) {
    val primary = if (companyBrandHex != null) {
      if (companyAccent.luminance() < 0.25f) {
        Color(
          red = (companyAccent.red + 0.35f).coerceAtMost(1f),
          green = (companyAccent.green + 0.35f).coerceAtMost(1f),
          blue = (companyAccent.blue + 0.35f).coerceAtMost(1f),
        )
      } else companyAccent
    } else {
      RayaColors.PrimaryDark
    }
    darkColorScheme(
      primary = primary,
      onPrimary = RayaColors.OnPrimaryDark,
      primaryContainer = RayaColors.PrimaryContainerDark,
      onPrimaryContainer = RayaColors.OnPrimaryContainerDark,
      secondary = RayaColors.SecondaryDark,
      onSecondary = RayaColors.OnSecondaryDark,
      secondaryContainer = RayaColors.SecondaryContainerDark,
      onSecondaryContainer = RayaColors.OnSecondaryContainerDark,
      background = RayaColors.BackgroundDark,
      onBackground = RayaColors.TextPrimaryDark,
      surface = RayaColors.SurfaceDark,
      onSurface = RayaColors.TextPrimaryDark,
      surfaceVariant = RayaColors.SurfaceVariantDark,
      onSurfaceVariant = RayaColors.TextSecondaryDark,
      outline = RayaColors.OutlineDark,
      error = RayaColors.StatusDanger,
    )
  } else {
    val primary = if (companyBrandHex != null) companyAccent else RayaColors.PrimaryLight
    val onPrimary = if (primary.luminance() > 0.5f) Color(0xFF111827) else Color.White
    lightColorScheme(
      primary = primary,
      onPrimary = onPrimary,
      primaryContainer = primary.copy(alpha = 0.12f),
      onPrimaryContainer = primary,
      secondary = RayaColors.SecondaryLight,
      onSecondary = RayaColors.OnSecondaryLight,
      secondaryContainer = RayaColors.SecondaryContainerLight,
      onSecondaryContainer = RayaColors.OnSecondaryContainerLight,
      tertiary = RayaColors.TertiaryLight,
      background = RayaColors.BackgroundLight,
      onBackground = RayaColors.TextPrimaryLight,
      surface = RayaColors.SurfaceLight,
      onSurface = RayaColors.TextPrimaryLight,
      surfaceVariant = RayaColors.SurfaceVariantLight,
      onSurfaceVariant = RayaColors.TextSecondaryLight,
      outline = RayaColors.OutlineLight,
      error = RayaColors.StatusDanger,
    )
  }

  val layoutDirection = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  val appStrings = stringsForLanguage(appLanguage)

  CompositionLocalProvider(
    LocalLayoutDirection provides layoutDirection,
    LocalNumeralMode provides numeralMode,
    LocalAppLanguage provides appLanguage,
    LocalAppStrings provides appStrings,
    LocalCompanyAccentColor provides companyAccent,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = RayaTypography,
      shapes = RayaShapes,
      content = content,
    )
  }
}
