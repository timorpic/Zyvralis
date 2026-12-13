package cool.swise.zyvralis.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import cool.swise.zyvralis.design.theme.AirTokens
import cool.swise.zyvralis.design.theme.fluidClickable

/**
 * Capsule action: 50dp tall. [primary] uses ink glass for the one main action
 * on a screen; everything else uses regular glass.
 */
@Composable
fun CapsuleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(percent = 50)
    val surfaceModifier = modifier
        .heightIn(min = AirTokens.Space.button)
        .alpha(if (enabled) 1f else 0.38f)
    val buttonContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AirTokens.Space.button)
                .fluidClickable(enabled = enabled, onClick = onClick)
                .semantics { role = Role.Button }
                .padding(horizontal = AirTokens.Space.panelGap),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
    if (primary) {
        InkGlassSurface(modifier = surfaceModifier, shape = shape, content = buttonContent)
    } else {
        GlassSurface(modifier = surfaceModifier, shape = shape, content = buttonContent)
    }
}
