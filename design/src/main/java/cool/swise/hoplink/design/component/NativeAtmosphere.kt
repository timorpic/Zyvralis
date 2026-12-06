package cool.swise.hoplink.design.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import cool.swise.hoplink.design.theme.NativeTokens

/**
 * Native atmosphere: a cool mist over the top of the screen and one warm glow
 * near the top-right, both fading into the canvas. Painted once behind the app
 * so every screen shares the same light.
 */
@Composable
fun NativeAtmosphere(modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = if (dark) NativeTokens.Dark else NativeTokens.Light

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = palette.canvas)
        drawRect(
            brush = Brush.verticalGradient(
                0f to palette.mist.copy(alpha = if (dark) 0.72f else 0.90f),
                1f to palette.mist.copy(alpha = 0f)
            ),
            size = Size(size.width, 330.dp.toPx())
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.glow.copy(alpha = if (dark) 0.20f else 0.34f),
                    palette.glow.copy(alpha = 0f)
                ),
                center = Offset(size.width * 0.92f, 85.dp.toPx()),
                radius = 250.dp.toPx()
            )
        )
    }
}
