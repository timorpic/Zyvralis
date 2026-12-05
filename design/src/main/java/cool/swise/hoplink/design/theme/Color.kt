package cool.swise.hoplink.design.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

object BabyBluePalette {
    val Blue50 = Color(0xFFEEF6FF)
    val Blue100 = Color(0xFFDBEAFE)
    val Blue200 = Color(0xFFBFDBFE)
    val Blue300 = Color(0xFF93C5FD)
    val Blue400 = Color(0xFF60A5FA)
    val Blue500 = Color(0xFF3B82F6)
    val Blue600 = Color(0xFF2563EB)
    val Blue700 = Color(0xFF1D4ED8)
    val Blue800 = Color(0xFF1E40AF)
    val Blue900 = Color(0xFF172554)
}

private val LightColors = lightColorScheme(
    primary = BabyBluePalette.Blue500,
    onPrimary = Color.White,
    primaryContainer = BabyBluePalette.Blue200,
    onPrimaryContainer = BabyBluePalette.Blue900,
    secondary = BabyBluePalette.Blue400,
    onSecondary = Color.White,
    secondaryContainer = BabyBluePalette.Blue100,
    onSecondaryContainer = BabyBluePalette.Blue800,
    tertiary = BabyBluePalette.Blue600,
    onTertiary = Color.White,
    background = BabyBluePalette.Blue50,
    onBackground = BabyBluePalette.Blue900,
    surface = Color.White,
    onSurface = BabyBluePalette.Blue800,
    surfaceVariant = BabyBluePalette.Blue100,
    onSurfaceVariant = BabyBluePalette.Blue800,
    surfaceTint = BabyBluePalette.Blue300,
    outline = BabyBluePalette.Blue300,
    outlineVariant = BabyBluePalette.Blue200,
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

private val DarkColors = darkColorScheme(
    primary = BabyBluePalette.Blue400,
    onPrimary = BabyBluePalette.Blue900,
    primaryContainer = BabyBluePalette.Blue800,
    onPrimaryContainer = BabyBluePalette.Blue100,
    secondary = BabyBluePalette.Blue300,
    onSecondary = BabyBluePalette.Blue900,
    secondaryContainer = Color(0xFF1B2C4F),
    onSecondaryContainer = BabyBluePalette.Blue200,
    tertiary = BabyBluePalette.Blue300,
    onTertiary = BabyBluePalette.Blue900,
    background = Color(0xFF0B1220),
    onBackground = BabyBluePalette.Blue100,
    surface = Color(0xFF111C31),
    onSurface = BabyBluePalette.Blue100,
    surfaceVariant = Color(0xFF1B2C4F),
    onSurfaceVariant = BabyBluePalette.Blue200,
    surfaceTint = BabyBluePalette.Blue400,
    outline = BabyBluePalette.Blue700,
    outlineVariant = Color(0xFF2B3C5A),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

/** Status colors that are not part of the Baby Blue scale but are used for state. */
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
fun syntaxStringColor(): Color = if (isDark()) Color(0xFF4ADE80) else SemanticColors.SyntaxString

@Composable
fun syntaxLiteralColor(): Color = if (isDark()) Color(0xFFFBBF24) else SemanticColors.SyntaxLiteral

val LightColorScheme = LightColors
val DarkColorScheme = DarkColors
