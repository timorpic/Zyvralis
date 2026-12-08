package cool.swise.zyvralis.design.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Native type scale. The system font is used everywhere; figures are medium
 * weight, labels are grey semibold and row values stay tabular.
 *
 * Row-level roles are pinned to 15sp so settings, profiles, providers and the
 * other list screens read at the same size; page titles stay at 34sp.
 */
val Typography = Typography(
    displayLarge = NativeTokens.Type.heroFigure,
    displayMedium = NativeTokens.Type.panelFigure,
    displaySmall = NativeTokens.Type.tileFigure,
    headlineLarge = NativeTokens.Type.largeTitle,
    headlineMedium = NativeTokens.Type.keyWord,
    headlineSmall = NativeTokens.Type.statement,
    titleLarge = NativeTokens.Type.statement,
    titleMedium = NativeTokens.Type.rowTitle.copy(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = NativeTokens.Type.label,
    bodyLarge = NativeTokens.Type.rowTitle.copy(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = NativeTokens.Type.note,
    bodySmall = NativeTokens.Type.caption.copy(fontFeatureSettings = "tnum"),
    labelLarge = NativeTokens.Type.rowTitleStrong,
    labelMedium = NativeTokens.Type.caption,
    labelSmall = NativeTokens.Type.tabLabel
)
