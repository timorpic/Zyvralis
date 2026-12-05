package cool.swise.hoplink.design.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Translucent card with a glass rim, a soft shadow and a light sheen.
 *
 * Compose has no cross-platform backdrop blur without an extra dependency, so
 * the frosted look comes from the translucent fill over the page background.
 * [tint] keeps a selection colour visible while remaining translucent.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    tint: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable () -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val container = tint?.copy(alpha = if (dark) 0.55f else 0.50f)
        ?: MaterialTheme.colorScheme.surface.copy(alpha = if (dark) 0.72f else 0.62f)
    val border = BorderStroke(
        1.dp,
        if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.70f)
    )

    Surface(
        modifier = modifier,
        shape = shape,
        color = container,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        shadowElevation = if (dark) 4.dp else 10.dp,
        border = border
    ) {
        Box {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (dark) 0.05f else 0.20f),
                                Color.Transparent
                            )
                        )
                    )
            )
            content()
        }
    }
}
