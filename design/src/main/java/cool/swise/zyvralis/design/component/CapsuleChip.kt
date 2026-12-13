package cool.swise.zyvralis.design.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Air capsule chip: 28dp tall, 13sp single-line label.
 *
 * Selected chips are an ink capsule with a surface label; unselected chips
 * sit on the tile fill with a 0.5dp hairline ring and a titanium label. The
 * 28dp floor is load-bearing: Material3's 32dp `defaultMinSize` only applies
 * when the incoming minimum is 0, so dropping `heightIn` would render every
 * chip 32dp tall. Long labels truncate instead of wrapping and deforming the
 * capsule.
 */
@Composable
fun CapsuleChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
    )
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = 28.dp),
        shape = RoundedCornerShape(percent = 50),
        colors = colors,
        contentPadding = PaddingValues(horizontal = 8.dp),
        border = if (selected) {
            null
        } else {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        label = {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}
