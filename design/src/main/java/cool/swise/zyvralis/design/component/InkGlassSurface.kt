package cool.swise.zyvralis.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.design.theme.AirTokens

/**
 * Ink glass: the one primary action on a screen. Smoked obsidian in light
 * appearance, a lit capsule in dark appearance; the label always takes
 * [AirTokens.Palette.onInk].
 */
@Composable
fun InkGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(percent = 50),
    content: @Composable () -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = if (dark) AirTokens.Dark else AirTokens.Light

    Box(
        modifier = modifier
            .semantics { isTraversalGroup = true }
            .softShadow(
                shape = shape,
                blur = 18.dp,
                offsetY = 8.dp,
                color = palette.shadow
            )
            .clip(shape)
            .background(palette.ink.copy(alpha = 0.90f))
            .border(
                width = 0.5.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        palette.rimTop.copy(alpha = if (dark) 0.40f else 0.30f),
                        palette.rimBottom.copy(alpha = 0.06f)
                    )
                ),
                shape = shape
            )
    ) {
        CompositionLocalProvider(LocalContentColor provides palette.onInk) {
            Box { content() }
        }
    }
}
