package cool.swise.hoplink.design.theme

import androidx.compose.material3.Typography

/**
 * Native type scale. The system font is used everywhere; figures are medium
 * weight, labels are grey semibold and row values stay tabular.
 */
val Typography = Typography(
    displayLarge = NativeTokens.Type.heroFigure,
    displayMedium = NativeTokens.Type.panelFigure,
    displaySmall = NativeTokens.Type.tileFigure,
    headlineLarge = NativeTokens.Type.largeTitle,
    headlineMedium = NativeTokens.Type.keyWord,
    headlineSmall = NativeTokens.Type.statement,
    titleLarge = NativeTokens.Type.statement,
    titleMedium = NativeTokens.Type.rowTitleStrong,
    titleSmall = NativeTokens.Type.label,
    bodyLarge = NativeTokens.Type.rowTitle.copy(fontFeatureSettings = "tnum"),
    bodyMedium = NativeTokens.Type.note,
    bodySmall = NativeTokens.Type.caption.copy(fontFeatureSettings = "tnum"),
    labelLarge = NativeTokens.Type.rowTitleStrong,
    labelMedium = NativeTokens.Type.caption,
    labelSmall = NativeTokens.Type.tabLabel
)
