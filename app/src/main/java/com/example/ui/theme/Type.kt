package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val BricolageGrotesqueFamily = FontFamily(
  Font(R.font.bricolage_grotesque, FontWeight.Normal),
  Font(R.font.bricolage_grotesque, FontWeight.Medium),
  Font(R.font.bricolage_grotesque, FontWeight.SemiBold),
  Font(R.font.bricolage_grotesque, FontWeight.Bold),
  Font(R.font.bricolage_grotesque, FontWeight.ExtraBold),
)

val PlusJakartaSansFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val JetBrainsMonoFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
  Font(R.font.jetbrains_mono, FontWeight.SemiBold),
  Font(R.font.jetbrains_mono, FontWeight.Bold),
)

val DisplayStatLarge = TextStyle(
  fontFamily = BricolageGrotesqueFamily,
  fontWeight = FontWeight.ExtraBold,
  fontSize = 36.sp,
  lineHeight = 40.sp,
  letterSpacing = (-1.0).sp,
  fontFeatureSettings = "tnum",
)

val DisplayStatMedium = TextStyle(
  fontFamily = BricolageGrotesqueFamily,
  fontWeight = FontWeight.Bold,
  fontSize = 26.sp,
  lineHeight = 30.sp,
  letterSpacing = (-0.6).sp,
  fontFeatureSettings = "tnum",
)

val MonoMetricLarge = TextStyle(
  fontFamily = BricolageGrotesqueFamily,
  fontWeight = FontWeight.Bold,
  fontSize = 26.sp,
  lineHeight = 30.sp,
  fontFeatureSettings = "tnum",
)

val MonoMetricMedium = TextStyle(
  fontFamily = JetBrainsMonoFamily,
  fontWeight = FontWeight.SemiBold,
  fontSize = 15.sp,
  lineHeight = 20.sp,
  fontFeatureSettings = "tnum",
)

val MonoMetricSmall = TextStyle(
  fontFamily = JetBrainsMonoFamily,
  fontWeight = FontWeight.Medium,
  fontSize = 12.sp,
  lineHeight = 16.sp,
  fontFeatureSettings = "tnum",
)

val DroidPulseTypography = Typography(
  displaySmall = TextStyle(
    fontFamily = BricolageGrotesqueFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.8).sp,
  ),
  headlineLarge = TextStyle(
    fontFamily = BricolageGrotesqueFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
    lineHeight = 34.sp,
    letterSpacing = (-0.5).sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = BricolageGrotesqueFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.3).sp,
  ),
  headlineSmall = TextStyle(
    fontFamily = BricolageGrotesqueFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
  ),
  titleLarge = TextStyle(
    fontFamily = BricolageGrotesqueFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 21.sp,
  ),
  titleSmall = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 22.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 19.sp,
  ),
  bodySmall = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 14.sp,
    lineHeight = 18.sp,
  ),
  labelMedium = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.2.sp,
  ),
  labelSmall = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.4.sp,
  ),
)
