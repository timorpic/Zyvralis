package cool.swise.zyvralis.design.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import cool.swise.zyvralis.design.theme.AirTokens

/**
 * Air background: a cool, faintly luminous field with three low-contrast
 * washes — ice at the top, warm silver on the right and a breath of mint low
 * on the left. Painted once behind the app so every screen shares the light.
 */
@Composable
fun AirBackground(modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = if (dark) AirTokens.Dark else AirTokens.Light

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = palette.air)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.airIce.copy(alpha = if (dark) 0.55f else 0.90f),
                    palette.airIce.copy(alpha = 0f)
                ),
                center = Offset(size.width * 0.28f, 0f),
                radius = size.width * 0.95f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.airSilver.copy(alpha = if (dark) 0.35f else 0.55f),
                    palette.airSilver.copy(alpha = 0f)
                ),
                center = Offset(size.width * 0.95f, size.height * 0.22f),
                radius = size.width * 0.75f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.airMint.copy(alpha = if (dark) 0.40f else 0.50f),
                    palette.airMint.copy(alpha = 0f)
                ),
                center = Offset(size.width * 0.08f, size.height * 0.78f),
                radius = size.width * 0.65f
            )
        )
    }
}
