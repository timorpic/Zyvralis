package cool.swise.hoplink.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cool.swise.hoplink.design.theme.Motion
import cool.swise.hoplink.design.theme.fluidPressable

private val BarShape = RoundedCornerShape(28.dp)
private val BarHeight = 64.dp
private val BarInset = 16.dp

/**
 * Surge-style floating tab bar: a rounded, elevated surface above the page
 * with a circular highlight behind the selected icon.
 */
@Composable
internal fun FloatingNavigationBar(
    activeDestination: RootDestination?,
    onSelect: (RootDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    // Detail pages keep the last root tab highlighted.
    var lastActive by rememberSaveable {
        mutableStateOf(activeDestination ?: RootDestination.Home)
    }
    LaunchedEffect(activeDestination) {
        activeDestination?.let { lastActive = it }
    }
    val effective = activeDestination ?: lastActive
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val hairline = if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = BarInset, vertical = 8.dp),
        shape = BarShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, hairline)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
        ) {
            val itemWidth = (maxWidth - 16.dp) / RootDestination.entries.size
            val selectedIndex = RootDestination.entries.indexOf(effective).coerceAtLeast(0)
            val highlightWidth = minOf(itemWidth - 8.dp, 96.dp)
            val highlightHeight = BarHeight - 8.dp
            val highlightShape = RoundedCornerShape(16.dp)
            val highlightX by animateDpAsState(
                targetValue = 8.dp + itemWidth * selectedIndex + (itemWidth - highlightWidth) / 2,
                animationSpec = Motion.fluid(),
                label = "navHighlight"
            )
            val highlightFill = if (dark) {
                Color.White.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = highlightX)
                    .width(highlightWidth)
                    .height(highlightHeight)
                    .clip(highlightShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(highlightFill, highlightFill.copy(alpha = 0.03f))
                        )
                    )
                    .border(
                        1.dp,
                        if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.85f),
                        highlightShape
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
            RootDestination.entries.forEach { destination ->
                val isActive = destination == effective
                val tint by animateColorAsState(
                    targetValue = if (isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = Motion.fluid(),
                    label = "navItemTint"
                )
                val scale by animateFloatAsState(
                    targetValue = if (isActive) 1.08f else 1f,
                    animationSpec = Motion.fluid(),
                    label = "navItemScale"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .fluidPressable { onSelect(destination) }
                        .semantics {
                            selected = isActive
                            role = Role.Tab
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isActive) {
                                destination.selectedIcon
                            } else {
                                destination.unselectedIcon
                            },
                            contentDescription = destination.label,
                            tint = tint,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = destination.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
            }
        }
    }
}
