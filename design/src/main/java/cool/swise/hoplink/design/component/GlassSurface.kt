package cool.swise.hoplink.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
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
import cool.swise.hoplink.design.theme.NativeTokens

/**
 * Native glass panel: frosted translucent fill, a 0.5dp top-lit rim and one
 * wide faint shadow. Without a backdrop blur the fill uses the documented
 * fallback alpha so panels still read as glass over the atmosphere.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    tint: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    /** Clear glass for the one hero/chart panel that overlaps the atmosphere. */
    clear: Boolean = false,
    content: @Composable () -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = if (dark) NativeTokens.Dark else NativeTokens.Light
    val fill = tint ?: when {
        clear -> palette.glassClear
        dark -> palette.glass
        else -> palette.glass.copy(alpha = 0.78f)
    }
    val rimTop = if (dark) palette.rim else Color.White.copy(alpha = 0.95f)
    val rimBottom = if (dark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.25f)

    Box(
        modifier = modifier
            .semantics { isTraversalGroup = true }
            .nativeShadow(
                shape = shape,
                blur = 12.dp,
                offsetY = 3.dp,
                color = if (dark) Color.Transparent else Color(0xFF111113).copy(alpha = 0.10f)
            )
            .clip(shape)
            .background(fill)
            .border(
                width = 0.5.dp,
                brush = Brush.verticalGradient(listOf(rimTop, rimBottom)),
                shape = shape
            )
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box { content() }
        }
    }
}
