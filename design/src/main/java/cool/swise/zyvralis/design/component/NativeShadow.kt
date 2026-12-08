package cool.swise.zyvralis.design.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp

/**
 * Soft shadow drawn strictly outside [shape].
 *
 * Android draws elevation shadows as a blurred copy of the whole outline,
 * including its interior. A translucent glass fill lets that interior shadow
 * show through, so the panel reads as a white rectangle inside a grey frame.
 * Clipping the blurred silhouette to the outside of the shape keeps the fill
 * genuinely translucent without the artifact.
 */
fun Modifier.nativeShadow(
    shape: Shape,
    blur: Dp,
    offsetY: Dp,
    color: Color
): Modifier = drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply {
        when (outline) {
            is Outline.Rectangle -> addRect(outline.rect)
            is Outline.Rounded -> addRoundRect(outline.roundRect)
            is Outline.Generic -> addPath(outline.path)
        }
    }
    val androidPath = path.asAndroidPath()
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        maskFilter = android.graphics.BlurMaskFilter(
            blur.toPx(),
            android.graphics.BlurMaskFilter.Blur.NORMAL
        )
    }
    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        val save = native.save()
        native.clipOutPath(androidPath)
        native.translate(0f, offsetY.toPx())
        native.drawPath(androidPath, paint)
        native.restoreToCount(save)
    }
}
