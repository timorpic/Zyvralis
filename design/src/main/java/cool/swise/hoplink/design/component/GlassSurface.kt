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
import androidx.compose.ui.draw.shadow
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
    // Opaque fill: a translucent panel lets the elevation shadow bleed through
    // near its edges, which reads as a white block over a grey frame.
    val fill = tint ?: when {
        clear -> palette.glassClearSolid
        else -> palette.glassSolid
    }
    val rimTop = if (dark) palette.rim else Color.White.copy(alpha = 0.95f)
    val rimBottom = if (dark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.25f)

    Box(
        modifier = modifier
            .semantics { isTraversalGroup = true }
            .shadow(
                elevation = if (dark) 0.dp else 10.dp,
                shape = shape,
                clip = false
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
