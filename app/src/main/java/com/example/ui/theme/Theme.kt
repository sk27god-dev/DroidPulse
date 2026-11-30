package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class TelemetryColors(
  val isDark: Boolean,
  val cyan: Color,
  val emerald: Color,
  val amber: Color,
  val crimson: Color,
  val trackBackground: Color,
  val cardBorder: Color,
  val cardSurface: Color,
  val innerTileSurface: Color,
  val primaryFixed: Color,
  val onPrimaryFixed: Color,
  val primaryShadowLip: Color,
  val secondaryFixed: Color,
  val onSecondaryFixed: Color,
  val secondaryShadowLip: Color,
  val tertiaryFixed: Color,
  val onTertiaryFixed: Color,
  val tertiaryShadowLip: Color,
  val errorShadowLip: Color,
  val cobalt: Color,
  val ochre: Color,
  val oliveBright: Color,
)

val LightTelemetryColors = TelemetryColors(
  isDark = false,
  cyan = SageSecondary,
  emerald = SagePrimary,
  amber = SageTertiary,
  crimson = SageError,
  trackBackground = SageSurfaceHigh,
  cardBorder = SageSoftBorder,
  cardSurface = SageSurfaceLowest,
  innerTileSurface = SageSurfaceLow,
  primaryFixed = SagePrimaryFixed,
  onPrimaryFixed = SageOnPrimaryFixed,
  primaryShadowLip = SagePrimaryShadowLip,
  secondaryFixed = SageSecondaryFixed,
  onSecondaryFixed = SageOnSecondaryFixed,
  secondaryShadowLip = SageSecondaryShadowLip,
  tertiaryFixed = SageTertiaryFixed,
  onTertiaryFixed = SageOnTertiaryFixed,
  tertiaryShadowLip = SageTertiaryShadowLip,
  errorShadowLip = SageErrorShadowLip,
  cobalt = SageSecondary,
  ochre = SageTertiary,
  oliveBright = SagePrimaryContainer,
)

val DarkTelemetryColors = TelemetryColors(
  isDark = true,
  cyan = ForestSecondary,
  emerald = ForestPrimary,
  amber = ForestTertiary,
  crimson = ForestError,
  trackBackground = ForestSurfaceHigh,
  cardBorder = ForestOutlineVariant,
  cardSurface = ForestSurfaceLowest,
  innerTileSurface = ForestSurfaceLow,
  primaryFixed = ForestPrimaryContainer,
  onPrimaryFixed = ForestOnPrimaryContainer,
  primaryShadowLip = ForestPrimaryShadowLip,
  secondaryFixed = ForestSecondaryContainer,
  onSecondaryFixed = ForestOnSecondaryContainer,
  secondaryShadowLip = ForestSecondaryShadowLip,
  tertiaryFixed = ForestTertiaryContainer,
  onTertiaryFixed = ForestOnTertiaryContainer,
  tertiaryShadowLip = Color(0xFF452B00),
  errorShadowLip = ForestErrorShadowLip,
  cobalt = ForestSecondary,
  ochre = ForestTertiary,
  oliveBright = ForestPrimary,
)

val LocalTelemetryColors = staticCompositionLocalOf { LightTelemetryColors }

private val BotanicalSageLightScheme = lightColorScheme(
  primary = SagePrimary,
  onPrimary = SageOnPrimary,
  primaryContainer = SagePrimaryContainer,
  onPrimaryContainer = SageOnPrimaryContainer,
  secondary = SageSecondary,
  onSecondary = SageOnSecondary,
  secondaryContainer = SageSecondaryFixed,
  onSecondaryContainer = SageOnSecondaryContainer,
  tertiary = SageTertiary,
  onTertiary = SageOnTertiary,
  tertiaryContainer = SageTertiaryFixed,
  onTertiaryContainer = SageOnTertiaryFixed,
  background = SageCanvas,
  onBackground = SageOnSurface,
  surface = SageSurfaceLowest,
  onSurface = SageOnSurface,
  surfaceVariant = SageSurfaceHigh,
  onSurfaceVariant = SageOnSurfaceVariant,
  surfaceContainerLowest = SageSurfaceLowest,
  surfaceContainerLow = SageSurfaceLow,
  surfaceContainer = SageSurface,
  surfaceContainerHigh = SageSurfaceHigh,
  surfaceContainerHighest = SageSurfaceHighest,
  outline = SageOutline,
  outlineVariant = SageOutlineVariant,
  error = SageError,
  onError = SageOnError,
  errorContainer = SageErrorContainer,
  onErrorContainer = SageOnErrorContainer,
)

private val BotanicalForestDarkScheme = darkColorScheme(
  primary = ForestPrimary,
  onPrimary = ForestOnPrimary,
  primaryContainer = ForestPrimaryContainer,
  onPrimaryContainer = ForestOnPrimaryContainer,
  secondary = ForestSecondary,
  onSecondary = ForestOnSecondary,
  secondaryContainer = ForestSecondaryContainer,
  onSecondaryContainer = ForestOnSecondaryContainer,
  tertiary = ForestTertiary,
  onTertiary = ForestOnTertiary,
  tertiaryContainer = ForestTertiaryContainer,
  onTertiaryContainer = ForestOnTertiaryContainer,
  background = ForestCanvas,
  onBackground = ForestOnSurface,
  surface = ForestSurfaceLowest,
  onSurface = ForestOnSurface,
  surfaceVariant = ForestSurfaceHigh,
  onSurfaceVariant = ForestOnSurfaceVariant,
  surfaceContainerLowest = ForestSurfaceLowest,
  surfaceContainerLow = ForestSurfaceLow,
  surfaceContainer = ForestSurface,
  surfaceContainerHigh = ForestSurfaceHigh,
  surfaceContainerHighest = ForestSurfaceHighest,
  outline = ForestOutline,
  outlineVariant = ForestOutlineVariant,
  error = ForestError,
  onError = ForestOnError,
  errorContainer = ForestErrorContainer,
  onErrorContainer = ForestOnErrorContainer,
)

val DroidPulseShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DroidPulseTheme(
  darkTheme: Boolean = false,
  useDynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val colorScheme = when {
    useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> BotanicalForestDarkScheme
    else -> BotanicalSageLightScheme
  }

  val telemetryColors = if (darkTheme) DarkTelemetryColors else LightTelemetryColors

  CompositionLocalProvider(LocalTelemetryColors provides telemetryColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = DroidPulseTypography,
      shapes = DroidPulseShapes,
      content = content,
    )
  }
}
