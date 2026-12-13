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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.design.theme.AirTokens

/**
 * Air glass control: translucent fill, a top-lit rim and one wide faint
 * shadow. Reserved for chrome — toolbar pills and circles, the search field
 * and the floating tab bar. Never for content cards.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(percent = 50),
    tint: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable () -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = if (dark) AirTokens.Dark else AirTokens.Light
    val fill = tint ?: palette.glass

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
            .background(fill)
            .border(
                width = 0.5.dp,
                brush = Brush.verticalGradient(listOf(palette.rimTop, palette.rimBottom)),
                shape = shape
            )
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box { content() }
        }
    }
}
