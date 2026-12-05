package cool.swise.hoplink.design.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Rounded card with a light rim and a soft shadow.
 *
 * The fill is opaque: translucent fills and sheen layers render as rectangular
 * masks on some ROMs, so the glass look is carried by the rim and shadow only.
 * [tint] keeps a selection colour visible.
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
    val container = tint ?: MaterialTheme.colorScheme.surface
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
        shadowElevation = if (dark) 3.dp else 8.dp,
        border = border,
        content = content
    )
}
