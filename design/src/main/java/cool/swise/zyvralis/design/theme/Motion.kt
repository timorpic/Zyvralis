package cool.swise.zyvralis.design.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Motion tokens for the fluid, follow-the-finger feel ColorOS describes:
 * short responses, soft springs, no abrupt jumps.
 */
object Motion {
    const val ShortMs = 160
    const val MediumMs = 240
    const val LongMs = 320

    const val PressedScale = 0.96f
    const val FocusedScale = 1.03f

    fun <T> fluid(dampingRatio: Float = 0.82f) = spring<T>(
        dampingRatio = dampingRatio,
        stiffness = Spring.StiffnessMediumLow
    )
}

/** Clickable surface that scales down slightly while pressed, on a soft spring. */
fun Modifier.fluidClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            enabled && pressed -> Motion.PressedScale
            enabled && focused -> Motion.FocusedScale
            else -> 1f
        },
        animationSpec = Motion.fluid(),
        label = "pressScale"
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Same press spring without a ripple, for surfaces that draw their own
 * selection state (for example the floating navigation bar).
 */
fun Modifier.fluidPressable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            enabled && pressed -> Motion.PressedScale
            enabled && focused -> Motion.FocusedScale
            else -> 1f
        },
        animationSpec = Motion.fluid(),
        label = "pressScale"
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}
