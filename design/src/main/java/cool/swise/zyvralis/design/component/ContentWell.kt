package cool.swise.zyvralis.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import cool.swise.zyvralis.design.theme.AirTokens

/** Recessed tile inside a content card: charts, stat wells, icon wells. */
@Composable
fun ContentWell(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AirTokens.Radius.tile),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        content = content
    )
}
