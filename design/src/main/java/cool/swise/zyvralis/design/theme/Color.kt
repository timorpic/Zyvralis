package cool.swise.zyvralis.design.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private val light = AirTokens.Light
private val dark = AirTokens.Dark

/**
 * Air light appearance: cool air canvas, ink controls, near-opaque white
 * content surfaces, and jade reserved for positive data.
 */
val LightColorScheme = lightColorScheme(
    primary = light.ink,
    onPrimary = light.surfaceSolid,
    primaryContainer = light.ink,
    onPrimaryContainer = light.surfaceSolid,
    inversePrimary = light.ink2,
    secondary = light.jade,
    onSecondary = light.onInk,
    secondaryContainer = light.tile,
    onSecondaryContainer = light.ink2,
    tertiary = light.ink2,
    onTertiary = light.surfaceSolid,
    tertiaryContainer = light.tile,
    onTertiaryContainer = light.ink,
    background = light.air,
    onBackground = light.ink,
    surface = light.surfaceSolid,
    onSurface = light.ink,
    surfaceVariant = light.tile,
    onSurfaceVariant = light.ink2,
    surfaceTint = light.ink,
    inverseSurface = light.ink,
    inverseOnSurface = light.air,
    outline = light.hairline,
    outlineVariant = light.hairline,
    error = light.ember,
    onError = Color.White,
    errorContainer = light.ember.copy(alpha = 0.12f),
    onErrorContainer = light.ember,
    scrim = light.ink,
    surfaceDim = light.air,
    surfaceBright = light.surfaceSolid,
    surfaceContainerLowest = light.surfaceSolid,
    surfaceContainerLow = light.surfaceSolid,
    surfaceContainer = light.surfaceSolid,
    surfaceContainerHigh = light.tile,
    surfaceContainerHighest = light.tile
)

/** Air dark appearance: near-black air, light ink controls, dark content surfaces. */
val DarkColorScheme = darkColorScheme(
    primary = dark.ink,
    onPrimary = dark.air,
    primaryContainer = dark.ink,
    onPrimaryContainer = dark.air,
    inversePrimary = dark.ink2,
    secondary = dark.jade,
    onSecondary = dark.onInk,
    secondaryContainer = dark.tile,
    onSecondaryContainer = dark.ink2,
    tertiary = dark.ink2,
    onTertiary = dark.air,
    tertiaryContainer = dark.tile,
    onTertiaryContainer = dark.ink,
    background = dark.air,
    onBackground = dark.ink,
    surface = dark.surfaceSolid,
    onSurface = dark.ink,
    surfaceVariant = dark.tile,
    onSurfaceVariant = dark.ink2,
    surfaceTint = dark.ink,
    inverseSurface = dark.ink,
    inverseOnSurface = dark.air,
    outline = dark.hairline,
    outlineVariant = dark.hairline,
    error = dark.ember,
    onError = Color(0xFF2B0A05),
    errorContainer = dark.ember.copy(alpha = 0.16f),
    onErrorContainer = dark.ember,
    scrim = dark.air,
    surfaceDim = dark.air,
    surfaceBright = dark.tile,
    surfaceContainerLowest = dark.air,
    surfaceContainerLow = dark.surfaceSolid,
    surfaceContainer = dark.surfaceSolid,
    surfaceContainerHigh = dark.tile,
    surfaceContainerHighest = dark.tile
)

@Composable
private fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Positive data only: connected state, low latency, successful validation. */
@Composable
fun successColor(): Color = if (isDark()) AirTokens.Dark.jade else AirTokens.Light.jade

/** Alerts and warnings share ember; weight and wash carry the difference. */
@Composable
fun warningColor(): Color = if (isDark()) AirTokens.Dark.ember else AirTokens.Light.ember

@Composable
fun syntaxStringColor(): Color = if (isDark()) AirTokens.Dark.ink2 else AirTokens.Light.ink2

@Composable
fun syntaxLiteralColor(): Color = if (isDark()) AirTokens.Dark.ink else AirTokens.Light.ink
