package cool.swise.hoplink.design.component

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Native capsule chip: 28dp tall, 13sp single-line label, capsule corners.
 * The 28dp floor is load-bearing: Material3's own 32dp `defaultMinSize` only applies when the
 * incoming minimum is 0, so dropping `heightIn` would render every chip 32dp tall.
 * Long labels truncate instead of wrapping and deforming the capsule.
 */
@Composable
fun NativeFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    selectedContainerColor: Color? = null,
    containerColor: Color? = null
) {
    val colors = FilterChipDefaults.filterChipColors(
        containerColor = containerColor ?: MaterialTheme.colorScheme.surfaceVariant,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = selectedContainerColor ?: MaterialTheme.colorScheme.secondaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.primary
    )
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = 28.dp),
        shape = RoundedCornerShape(percent = 50),
        colors = colors,
        label = {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}
