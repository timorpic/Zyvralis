package cool.swise.hoplink.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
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

/**
 * Liquid-glass container: translucent gradient fill, a bright top rim and a
 * 1.5dp gloss along the top edge. The fill, border and gloss are clipped to
 * [shape]; the gloss is a hairline so it never reads as a white block over the
 * content. Pass [translucent] = false when the surface floats over scrolling
 * content and text must not show through.
 *
 * Compose has no backdrop filter, so the glass is simulated with translucency
 * and rim lighting rather than a blurred copy of the content behind it.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    tint: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    /** False for surfaces floating over scrolling content, where text must not show through. */
    translucent: Boolean = true,
    content: @Composable () -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val base = tint ?: MaterialTheme.colorScheme.surface
    val fillTop = when {
        !translucent -> base
        dark -> base.copy(alpha = 0.74f)
        else -> base.copy(alpha = 0.82f)
    }
    val fillBottom = when {
        !translucent -> base
        dark -> base.copy(alpha = 0.58f)
        else -> base.copy(alpha = 0.70f)
    }
    val rimTop = if (dark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.95f)
    val rimBottom = if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .semantics { isTraversalGroup = true }
            .shadow(
                elevation = if (dark) 6.dp else 10.dp,
                shape = shape,
                clip = false
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(fillTop, fillBottom)))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(rimTop, rimBottom)),
                shape = shape
            )
    ) {
        // A hairline gloss along the top edge: enough to catch the light
        // without turning into a white band over the content.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0f),
                            Color.White.copy(alpha = if (dark) 0.24f else 0.70f),
                            Color.White.copy(alpha = 0f)
                        )
                    )
                )
        )
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box { content() }
        }
    }
}
