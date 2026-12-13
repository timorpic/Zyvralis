package cool.swise.zyvralis.design.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Air type scale. The system font is used everywhere; numbers are semibold
 * and tabular, labels are titanium semibold, and row values stay tabular.
 *
 * Row-level roles are pinned to 16sp so settings, profiles, providers and the
 * other list screens read at the same size; page titles stay at 32sp.
 */
val Typography = Typography(
    displayLarge = AirTokens.Type.heroFigure,
    displayMedium = AirTokens.Type.panelFigure,
    displaySmall = AirTokens.Type.tileFigure,
    headlineLarge = AirTokens.Type.largeTitle,
    headlineMedium = AirTokens.Type.keyWord,
    headlineSmall = AirTokens.Type.statement,
    titleLarge = AirTokens.Type.statement,
    titleMedium = AirTokens.Type.cardTitle,
    titleSmall = AirTokens.Type.label,
    bodyLarge = AirTokens.Type.rowTitle.copy(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = AirTokens.Type.note,
    bodySmall = AirTokens.Type.caption.copy(fontFeatureSettings = "tnum"),
    labelLarge = AirTokens.Type.rowTitleStrong,
    labelMedium = AirTokens.Type.caption,
    labelSmall = AirTokens.Type.tabLabel
)
