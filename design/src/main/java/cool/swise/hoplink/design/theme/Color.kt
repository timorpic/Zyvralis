package cool.swise.hoplink.design.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private val light = NativeTokens.Light
private val dark = NativeTokens.Dark

/** Native light appearance: warm canvas, amber tint, glass surfaces. */
val LightColorScheme = lightColorScheme(
    primary = light.tint,
    onPrimary = light.ink,
    primaryContainer = light.glow,
    onPrimaryContainer = light.ink,
    inversePrimary = light.tint,
    secondary = light.glow,
    onSecondary = light.ink,
    secondaryContainer = light.well,
    onSecondaryContainer = light.ink,
    tertiary = light.ink2,
    onTertiary = light.canvas,
    tertiaryContainer = light.well,
    onTertiaryContainer = light.ink,
    background = light.canvas,
    onBackground = light.ink,
    surface = Color(0xFFFBFBFA),
    onSurface = light.ink,
    surfaceVariant = light.well,
    onSurfaceVariant = light.ink2,
    surfaceTint = light.tint,
    inverseSurface = light.ink,
    inverseOnSurface = light.canvas,
    outline = light.hairline,
    outlineVariant = light.hairline,
    error = light.error,
    onError = Color.White,
    errorContainer = Color(0xFFF7DDD7),
    onErrorContainer = Color(0xFF6B1F13),
    scrim = light.ink,
    surfaceDim = light.canvas,
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFBFA),
    surfaceContainer = Color(0xFFFBFBFA),
    surfaceContainerHigh = Color(0xFFF3F3F0),
    surfaceContainerHighest = light.well
)

/** Native dark appearance: near-black canvas, glass surfaces, amber tint. */
val DarkColorScheme = darkColorScheme(
    primary = dark.tint,
    onPrimary = Color(0xFF2B1A05),
    primaryContainer = dark.glow,
    onPrimaryContainer = Color(0xFF2B1A05),
    inversePrimary = dark.tint,
    secondary = dark.glow,
    onSecondary = Color(0xFF2B1A05),
    secondaryContainer = dark.well,
    onSecondaryContainer = dark.ink,
    tertiary = dark.ink2,
    onTertiary = dark.canvas,
    tertiaryContainer = dark.well,
    onTertiaryContainer = dark.ink,
    background = dark.canvas,
    onBackground = dark.ink,
    surface = Color(0xFF242428),
    onSurface = dark.ink,
    surfaceVariant = dark.well,
    onSurfaceVariant = dark.ink2,
    surfaceTint = dark.tint,
    inverseSurface = dark.ink,
    inverseOnSurface = dark.canvas,
    outline = dark.hairline,
    outlineVariant = dark.hairline,
    error = dark.error,
    onError = Color(0xFF2B0A05),
    errorContainer = Color(0xFF5C2418),
    onErrorContainer = Color(0xFFFFDAD2),
    scrim = dark.canvas,
    surfaceDim = dark.canvas,
    surfaceBright = dark.well,
    surfaceContainerLowest = dark.canvas,
    surfaceContainerLow = Color(0xFF1C1C1F),
    surfaceContainer = Color(0xFF242428),
    surfaceContainerHigh = dark.well,
    surfaceContainerHighest = Color(0xFF343438)
)

/** Status colours are limited to error, success and the single amber tint. */
object SemanticColors {
    val Warning = NativeTokens.Light.tint
    val Success = NativeTokens.Light.success
    val Upload = NativeTokens.Light.ink2
    val SyntaxString = NativeTokens.Light.success
    val SyntaxLiteral = NativeTokens.Light.tint
}

@Composable
private fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun warningColor(): Color = if (isDark()) NativeTokens.Dark.tint else NativeTokens.Light.tint

@Composable
fun successColor(): Color = if (isDark()) NativeTokens.Dark.success else NativeTokens.Light.success

/** Upload is a secondary series, so it stays grey; only amber carries emphasis. */
@Composable
fun uploadColor(): Color = if (isDark()) NativeTokens.Dark.ink2 else NativeTokens.Light.ink2

@Composable
fun syntaxStringColor(): Color = if (isDark()) NativeTokens.Dark.success else NativeTokens.Light.success

@Composable
fun syntaxLiteralColor(): Color = if (isDark()) NativeTokens.Dark.tint else NativeTokens.Light.tint
