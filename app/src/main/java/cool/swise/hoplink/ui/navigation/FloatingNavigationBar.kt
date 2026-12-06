package cool.swise.hoplink.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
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
import cool.swise.hoplink.design.component.nativeShadow
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeSourceRetention
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import cool.swise.hoplink.design.theme.Motion
import cool.swise.hoplink.design.theme.NativeTokens
import cool.swise.hoplink.design.theme.fluidPressable

private val BarShape = RoundedCornerShape(percent = 50)
private val BarHeight = NativeTokens.Space.tabBar
private val BarInset = 20.dp
private val PillInset = 4.dp

/**
 * Native tab bar: a floating glass capsule with a well-coloured pill behind
 * the selected tab, a 24dp glyph over a 10pt label, and amber for selection.
 */
@Composable
internal fun FloatingNavigationBar(
    activeDestination: RootDestination?,
    onSelect: (RootDestination) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    var lastActive by rememberSaveable {
        mutableStateOf(activeDestination ?: RootDestination.Home)
    }
    LaunchedEffect(activeDestination) {
        activeDestination?.let { lastActive = it }
    }
    val effective = activeDestination ?: lastActive
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = if (dark) NativeTokens.Dark else NativeTokens.Light
    val blurStyle = remember { HazeBlurStyle { blurRadius(24.dp) } }
    val rimTop = if (dark) palette.rim else Color.White.copy(alpha = 0.95f)
    val rimBottom = if (dark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.25f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = BarInset, end = BarInset, top = 8.dp, bottom = 8.dp)
    ) {
        // The glass is drawn on the capsule itself, never on the padding or
        // the gesture inset, so no white band appears below the bar.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .nativeShadow(
                    shape = BarShape,
                    blur = 12.dp,
                    offsetY = 3.dp,
                    color = palette.shadow
                )
                .clip(BarShape)
                .hazeBlur(input = HazeInput.Sources(
                    hazeState,
                    retention = HazeSourceRetention.ClearWhenUnavailable
                ), style = blurStyle)
                .background(if (dark) palette.glass else palette.glass.copy(alpha = 0.62f))
                .border(
                    width = 0.5.dp,
                    brush = Brush.verticalGradient(listOf(rimTop, rimBottom)),
                    shape = BarShape
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
            ) {
            val itemWidth = maxWidth / RootDestination.entries.size
            val selectedIndex = RootDestination.entries.indexOf(effective).coerceAtLeast(0)
            val pillWidth = itemWidth - PillInset * 2
            val pillX by animateDpAsState(
                targetValue = itemWidth * selectedIndex + PillInset,
                animationSpec = Motion.fluid(),
                label = "navPill"
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = pillX)
                    .width(pillWidth)
                    .height(BarHeight - PillInset * 2)
                    .clip(BarShape)
                    .background(palette.well)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                RootDestination.entries.forEach { destination ->
                    val isActive = destination == effective
                    val tint by animateColorAsState(
                        targetValue = if (isActive) palette.tint else palette.ink,
                        animationSpec = Motion.fluid(),
                        label = "navTint"
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (isActive) 1.06f else 1f,
                        animationSpec = Motion.fluid(),
                        label = "navScale"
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
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        }
    }
}
