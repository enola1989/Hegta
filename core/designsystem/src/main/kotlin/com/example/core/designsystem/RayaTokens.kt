package com.example.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.NumeralMode

object RayaColors {
  // Primary Executive Emerald Teal & Warm Amber Palette
  val PrimaryLight = Color(0xFF134E4A)
  val OnPrimaryLight = Color(0xFFFFFFFF)
  val PrimaryContainerLight = Color(0xFFCCFBF1)
  val OnPrimaryContainerLight = Color(0xFF042F2E)

  val SecondaryLight = Color(0xFFD97706)
  val OnSecondaryLight = Color(0xFFFFFFFF)
  val SecondaryContainerLight = Color(0xFFFEF3C7)
  val OnSecondaryContainerLight = Color(0xFF451A03)

  val TertiaryLight = Color(0xFF1E3A8A)
  val BackgroundLight = Color(0xFFF6F7F9)
  val SurfaceLight = Color(0xFFFFFFFF)
  val SurfaceVariantLight = Color(0xFFEEF1F5)
  val OutlineLight = Color(0xFFD0D7DE)
  val TextPrimaryLight = Color(0xFF111827)
  val TextSecondaryLight = Color(0xFF4B5563)

  // Dark Theme Palette
  val PrimaryDark = Color(0xFF2DD4BF)
  val OnPrimaryDark = Color(0xFF042F2E)
  val PrimaryContainerDark = Color(0xFF115E59)
  val OnPrimaryContainerDark = Color(0xFFCCFBF1)

  val SecondaryDark = Color(0xFFFBBF24)
  val OnSecondaryDark = Color(0xFF451A03)
  val SecondaryContainerDark = Color(0xFF78350F)
  val OnSecondaryContainerDark = Color(0xFFFEF3C7)

  val BackgroundDark = Color(0xFF0F1419)
  val SurfaceDark = Color(0xFF171E26)
  val SurfaceVariantDark = Color(0xFF222B36)
  val OutlineDark = Color(0xFF334155)
  val TextPrimaryDark = Color(0xFFF3F4F6)
  val TextSecondaryDark = Color(0xFF9CA3AF)

  // Semantic Status Colors
  val StatusSuccess = Color(0xFF15803D)
  val StatusSuccessBg = Color(0xFFDCFCE7)
  val StatusInfo = Color(0xFF0284C7)
  val StatusInfoBg = Color(0xFFE0F2FE)
  val StatusWarning = Color(0xFFD97706)
  val StatusWarningBg = Color(0xFFFEF3C7)
  val StatusDanger = Color(0xFFDC2626)
  val StatusDangerBg = Color(0xFFFEE2E2)
  val StatusNeutral = Color(0xFF64748B)
  val StatusNeutralBg = Color(0xFFF1F5F9)

  val BrandColorSwatches = listOf(
    "#134E4A", // زمرد اجرایی
    "#1E3A8A", // لاجوردی سازمانی
    "#7C2D12", // مسی گرم
    "#4C1D95", // بنفش مهندسی
    "#0F766E", // فیروزه‌ای تیره
    "#B45309", // کهربایی
    "#1F2937", // ذغالی رسمی
    "#881337", // زرشکی صنعتی
  )
}

object RayaSpacing {
  val xxs = 4.dp
  val xs = 8.dp
  val sm = 12.dp
  val md = 16.dp
  val lg = 24.dp
  val xl = 32.dp
  val xxl = 48.dp
}

val RayaShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

val VazirmatnFontFamily = FontFamily(
  Font(R.font.vazirmatn, FontWeight.Normal),
  Font(R.font.vazirmatn, FontWeight.Medium),
  Font(R.font.vazirmatn, FontWeight.SemiBold),
  Font(R.font.vazirmatn, FontWeight.Bold),
)

val RayaTypography = Typography(
  displaySmall = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 30.sp,
    lineHeight = 40.sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    lineHeight = 34.sp,
  ),
  headlineSmall = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 30.sp,
  ),
  titleLarge = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 26.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 16.sp,
    lineHeight = 24.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 24.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 21.sp,
  ),
  bodySmall = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 18.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
  ),
  labelMedium = TextStyle(
    fontFamily = VazirmatnFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
  ),
)

val LocalNumeralMode = staticCompositionLocalOf { NumeralMode.PERSIAN }
val LocalCompanyAccentColor = staticCompositionLocalOf { RayaColors.PrimaryLight }

fun parseHexColorOrDefault(hex: String?, fallback: Color = RayaColors.PrimaryLight): Color {
  if (hex.isNullOrBlank()) return fallback
  return try {
    val clean = hex.trim().removePrefix("#")
    val colorInt = clean.toLong(16)
    when (clean.length) {
      6 -> Color(0xFF000000L or colorInt)
      8 -> Color(colorInt)
      else -> fallback
    }
  } catch (_: Exception) {
    fallback
  }
}
