package cool.swise.hoplink.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cool.swise.hoplink.design.theme.Motion
import cool.swise.hoplink.design.theme.fluidPressable

private val BarShape = RoundedCornerShape(28.dp)
private val IndicatorShape = RoundedCornerShape(20.dp)
private val BarHeight = 64.dp
private val IndicatorHeight = 52.dp
private val BarInset = 16.dp
private val ItemInset = 4.dp

/**
 * Surge-style floating tab bar: a rounded, elevated surface above the page
 * with a spring-driven selection pill that slides between tabs.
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
    val destinations = RootDestination.entries

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = BarInset, vertical = 8.dp),
        shape = BarShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .padding(horizontal = 8.dp)
        ) {
            val itemWidth = maxWidth / destinations.size.toFloat()
            val index = destinations.indexOf(effective).coerceAtLeast(0)
            val indicatorOffset by animateDpAsState(
                targetValue = itemWidth * index.toFloat() + ItemInset,
                animationSpec = Motion.fluid(),
                label = "navIndicatorOffset"
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = indicatorOffset)
                    .width(itemWidth - ItemInset * 2f)
                    .height(IndicatorHeight)
                    .clip(IndicatorShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                destinations.forEach { destination ->
                    val isActive = destination == effective
                    val tint by animateColorAsState(
                        targetValue = if (isActive) {
                            MaterialTheme.colorScheme.onPrimaryContainer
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
