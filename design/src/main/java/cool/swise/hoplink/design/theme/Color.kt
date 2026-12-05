package cool.swise.hoplink.design.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Flexoki Cyan scale for the light theme; [Link] is the reference link colour. */
object FlexokiCyanPalette {
    val Cyan50 = Color(0xFFDDF1E4)
    val Cyan100 = Color(0xFFBFE8D9)
    val Cyan200 = Color(0xFF87D3C3)
    val Cyan300 = Color(0xFF5ABDAC)
    val Cyan400 = Color(0xFF3AA99F)
    val Cyan500 = Color(0xFF2F968D)
    val Cyan600 = Color(0xFF24837B)
    val Cyan700 = Color(0xFF1C6C66)
    val Cyan800 = Color(0xFF164F4A)
    val Cyan900 = Color(0xFF122F2C)
    val Link = Color(0xFF0090D4)
}

private val LightColors = lightColorScheme(
    primary = FlexokiCyanPalette.Cyan600,
    onPrimary = Color.White,
    primaryContainer = FlexokiCyanPalette.Cyan100,
    onPrimaryContainer = FlexokiCyanPalette.Cyan900,
    inversePrimary = FlexokiCyanPalette.Cyan400,
    secondary = FlexokiCyanPalette.Cyan400,
    onSecondary = FlexokiCyanPalette.Cyan900,
    secondaryContainer = FlexokiCyanPalette.Cyan50,
    onSecondaryContainer = FlexokiCyanPalette.Cyan900,
    tertiary = FlexokiCyanPalette.Link,
    onTertiary = Color.White,
    tertiaryContainer = FlexokiCyanPalette.Cyan50,
    onTertiaryContainer = FlexokiCyanPalette.Cyan900,
    background = FlexokiCyanPalette.Cyan50,
    onBackground = FlexokiCyanPalette.Cyan900,
    surface = Color.White,
    onSurface = FlexokiCyanPalette.Cyan900,
    surfaceVariant = FlexokiCyanPalette.Cyan100,
    onSurfaceVariant = FlexokiCyanPalette.Cyan700,
    surfaceTint = FlexokiCyanPalette.Cyan600,
    inverseSurface = FlexokiCyanPalette.Cyan900,
    inverseOnSurface = FlexokiCyanPalette.Cyan50,
    outline = FlexokiCyanPalette.Cyan600,
    outlineVariant = FlexokiCyanPalette.Cyan300,
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = FlexokiCyanPalette.Cyan900,
    surfaceDim = FlexokiCyanPalette.Cyan100,
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = FlexokiCyanPalette.Cyan50,
    surfaceContainerHighest = FlexokiCyanPalette.Cyan100
)

/**
 * Flexoki Black scale: warm black, neutral text steps and one neon accent.
 * Used only by the dark theme.
 */
object FlexokiPalette {
    val Black = Color(0xFF100F0F)
    val Base950 = Color(0xFF1C181A)
    val Base900 = Color(0xFF282726)
    val Base850 = Color(0xFF343331)
    val Base800 = Color(0xFF403E3C)
    val Base700 = Color(0xFF575653)
    val Base600 = Color(0xFF6F6E69)
    val Base500 = Color(0xFF878580)
    val Base400 = Color(0xFF9F9D96)
    val Base200 = Color(0xFFCECDC3)
    val Accent = Color(0xFFFF5CAA)
}

private val DarkColors = darkColorScheme(
    primary = FlexokiPalette.Accent,
    onPrimary = FlexokiPalette.Black,
    primaryContainer = Color(0xFF3A1A2A),
    onPrimaryContainer = Color(0xFFFFD7E8),
    inversePrimary = Color(0xFF8A2B5B),
    secondary = FlexokiPalette.Base400,
    onSecondary = FlexokiPalette.Black,
    secondaryContainer = FlexokiPalette.Base900,
    onSecondaryContainer = FlexokiPalette.Base200,
    tertiary = FlexokiPalette.Base500,
    onTertiary = FlexokiPalette.Black,
    tertiaryContainer = FlexokiPalette.Base850,
    onTertiaryContainer = FlexokiPalette.Base200,
    background = FlexokiPalette.Black,
    onBackground = FlexokiPalette.Base200,
    surface = FlexokiPalette.Base950,
    onSurface = FlexokiPalette.Base200,
    surfaceVariant = FlexokiPalette.Base900,
    onSurfaceVariant = FlexokiPalette.Base500,
    surfaceTint = FlexokiPalette.Accent,
    inverseSurface = FlexokiPalette.Base200,
    inverseOnSurface = FlexokiPalette.Black,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = FlexokiPalette.Base600,
    outlineVariant = FlexokiPalette.Base800,
    scrim = FlexokiPalette.Black,
    surfaceDim = FlexokiPalette.Black,
    surfaceBright = FlexokiPalette.Base850,
    surfaceContainerLowest = FlexokiPalette.Black,
    surfaceContainerLow = FlexokiPalette.Base950,
    surfaceContainer = FlexokiPalette.Base950,
    surfaceContainerHigh = FlexokiPalette.Base900,
    surfaceContainerHighest = FlexokiPalette.Base850
)

/** Status colors outside the Flexoki scales, used for state. */
object SemanticColors {
    val Warning = Color(0xFFB45309)
    val Success = Color(0xFF15803D)
    val Upload = Color(0xFFD97706)
    val SyntaxString = Color(0xFF15803D)
    val SyntaxLiteral = Color(0xFFB45309)
}

@Composable
private fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun warningColor(): Color = if (isDark()) Color(0xFFFBBF24) else SemanticColors.Warning

@Composable
fun successColor(): Color = if (isDark()) Color(0xFF4ADE80) else SemanticColors.Success

@Composable
fun uploadColor(): Color = if (isDark()) Color(0xFFFBBF24) else SemanticColors.Upload

@Composable
fun syntaxStringColor(): Color =
    if (isDark()) Color(0xFF4ADE80) else SemanticColors.SyntaxString

@Composable
fun syntaxLiteralColor(): Color =
    if (isDark()) Color(0xFFFBBF24) else SemanticColors.SyntaxLiteral

val LightColorScheme = LightColors
val DarkColorScheme = DarkColors
