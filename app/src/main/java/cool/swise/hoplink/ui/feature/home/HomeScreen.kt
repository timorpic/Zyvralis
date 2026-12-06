package cool.swise.hoplink.ui.feature.home

import cool.swise.hoplink.i18n.t

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import cool.swise.hoplink.R
import cool.swise.hoplink.common.formatBytes
import cool.swise.hoplink.common.formatElapsed
import cool.swise.hoplink.common.formatRate
import cool.swise.hoplink.data.repository.KernelSnapshot
import cool.swise.hoplink.design.component.AdaptiveTwoColumn
import cool.swise.hoplink.design.component.GlassSurface
import cool.swise.hoplink.design.theme.Dimens
import cool.swise.hoplink.design.theme.Motion
import cool.swise.hoplink.design.theme.NativeTokens
import cool.swise.hoplink.design.theme.fluidPressable
import cool.swise.hoplink.design.theme.snackbarAboveFloatingBar
import cool.swise.hoplink.service.VpnState
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggle: () -> Unit,
    onRefresh: () -> Unit,
    onNavigateLogs: () -> Unit,
    onNavigateRules: () -> Unit,
    onNavigateConnections: () -> Unit,
    onVisibleChange: (Boolean) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleResumeEffect(Unit) {
        onVisibleChange(true)
        onPauseOrDispose { onVisibleChange(false) }
    }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = {
            SnackbarHost(
                snackbarHostState,
                modifier = Modifier.snackbarAboveFloatingBar()
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.ScreenPadding)
                    .padding(top = Dimens.HeaderContentPadding)
                    .padding(bottom = Dimens.FloatingBarContentPadding)
            ) {
                AdaptiveTwoColumn(
                    left = {
                        Hero(state = state, onToggle = onToggle)
                        ActivityPanel(state = state, onOpen = onNavigateConnections)
                    },
                    right = {
                        NetworkPanel(snapshot = state.snapshot)
                        KernelPanel(snapshot = state.snapshot)
                    }
                )
            }

            // Content fades under the pinned header instead of colliding with it.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Dimens.HeaderContentPadding)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.35f to MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                            0.75f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                            1f to MaterialTheme.colorScheme.background
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.ScreenPadding)
                    .padding(top = Dimens.SmallSpacing)
            ) {
                Toolbar(
                    onNavigateLogs = onNavigateLogs,
                    onNavigateRules = onNavigateRules,
                    onRefresh = onRefresh
                )
            }
        }
    }
}

@Composable
private fun Toolbar(
    onNavigateLogs: () -> Unit,
    onNavigateRules: () -> Unit,
    onRefresh: () -> Unit
) {
    var tapCount by remember { mutableStateOf(0) }
    var lastTapAt by remember { mutableStateOf(0L) }
    Box(modifier = Modifier.fillMaxWidth()) {
        GlassSurface(
            modifier = Modifier
                .semantics {
                    contentDescription = t("hopLink 日志")
                    role = Role.Button
                    onClick(label = t("打开日志")) {
                        onNavigateLogs()
                        true
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures {
                        val now = System.currentTimeMillis()
                        tapCount = if (now - lastTapAt > 600) 1 else tapCount + 1
                        lastTapAt = now
                        if (tapCount >= 3) {
                            tapCount = 0
                            onNavigateLogs()
                        }
                    }
                },
            shape = RoundedCornerShape(percent = 50)
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "hopLink",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        HeaderActions(
            modifier = Modifier.align(Alignment.CenterEnd),
            onNavigateRules = onNavigateRules,
            onRefresh = onRefresh
        )
    }
}

@Composable
private fun HeaderActions(
    modifier: Modifier = Modifier,
    onNavigateRules: () -> Unit,
    onRefresh: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    GlassSurface(modifier = modifier, shape = RoundedCornerShape(percent = 50)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(Motion.ShortMs)) + expandHorizontally(
                    animationSpec = tween(Motion.MediumMs),
                    expandFrom = Alignment.End
                ),
                exit = fadeOut(tween(Motion.ShortMs)) + shrinkHorizontally(
                    animationSpec = tween(Motion.ShortMs),
                    shrinkTowards = Alignment.End
                )
            ) {
                Row {
                    HeaderAction(Icons.Filled.Refresh, t("刷新")) {
                        expanded = false
                        onRefresh()
                    }
                    HeaderAction(Icons.Filled.Rule, t("规则")) {
                        expanded = false
                        onNavigateRules()
                    }
                }
            }
            IconButton(onClick = { expanded = !expanded }) {
                AnimatedContent(
                    targetState = expanded,
                    transitionSpec = {
                        fadeIn(tween(Motion.ShortMs)) togetherWith
                            fadeOut(tween(Motion.ShortMs))
                    },
                    label = "headerMenuIcon"
                ) { open ->
                    Icon(
                        imageVector = if (open) Icons.Filled.Close else Icons.Filled.MoreHoriz,
                        contentDescription = if (open) t("收起") else t("更多"),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Hero(state: HomeUiState, onToggle: () -> Unit) {
    val vpnState = state.snapshot.state
    val isConnected = vpnState == VpnState.Connected
    val isBusy = vpnState == VpnState.Starting || vpnState == VpnState.Stopping

    val startedAt = state.snapshot.sessionStartedAt
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) {
        while (startedAt != null) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val timer = if (startedAt != null) formatElapsed(now - startedAt) else "00:00"
    val density = LocalDensity.current
    val figureSize = with(density) { if (timer.length > 5) 36.dp.toSp() else 48.dp.toSp() }
    val figureLine = with(density) { if (timer.length > 5) 38.dp.toSp() else 50.dp.toSp() }
    val statusLabel = when (vpnState) {
        VpnState.Stopped -> t("未连接")
        VpnState.Starting -> t("正在启动")
        VpnState.Connected -> t("已连接")
        VpnState.Stopping -> t("正在停止")
        VpnState.Failed -> t("连接异常")
    }
    val note = listOf(
        modeLabel(state.snapshot.mode),
        state.snapshot.networkLabel.ifBlank { t("未知网络") }
    ).filter { it.isNotBlank() }.joinToString(" · ")

    Column {
        Text(
            text = t("当前会话"),
            style = NativeTokens.Type.eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = timer,
            style = NativeTokens.Type.heroFigure.copy(
                fontSize = figureSize,
                lineHeight = figureLine,
                letterSpacing = (-1.2).sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = statusLabel,
            style = NativeTokens.Type.statement,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = note,
            style = NativeTokens.Type.note,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(22.dp))
        PrimaryButton(
            label = if (isConnected) t("断开连接") else t("建立连接"),
            busy = isBusy,
            enabled = !isBusy,
            onClick = onToggle
        )
    }
}

@Composable
private fun PrimaryButton(
    label: String,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = NativeTokens.Space.button)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer, shape)
            .fluidPressable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Text(
                text = label,
                style = NativeTokens.Type.rowTitleStrong,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun ActivityPanel(state: HomeUiState, onOpen: () -> Unit) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .fluidPressable { onOpen() },
        shape = MaterialTheme.shapes.extraLarge,
        clear = true
    ) {
        Column(modifier = Modifier.padding(NativeTokens.Space.panelPad)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = t("活动"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "↓ ${formatRate(state.downloadRate)}   ↑ ${formatRate(state.uploadRate)}",
                    style = NativeTokens.Type.note,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            RateChart(
                history = state.rateHistory,
                downColor = MaterialTheme.colorScheme.primary,
                upColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                description = t(
                    "实时速率：下行 %s，上行 %s",
                    formatRate(state.downloadRate),
                    formatRate(state.uploadRate)
                )
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Stamp(
                    label = t("累计下行"),
                    value = formatBytes(state.snapshot.downloadTotal),
                    modifier = Modifier.weight(1f)
                )
                Stamp(
                    label = t("累计上行"),
                    value = formatBytes(state.snapshot.uploadTotal),
                    modifier = Modifier.weight(1f)
                )
                Stamp(
                    label = t("连接数"),
                    value = state.snapshot.connectionCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun Stamp(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = NativeTokens.Type.stampLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = NativeTokens.Type.stampValue,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun NetworkPanel(snapshot: KernelSnapshot) {
    ListPanel(
        rows = listOf(
            t("网络类型") to snapshot.networkLabel.ifBlank { t("未知网络") },
            t("代理模式") to modeLabel(snapshot.mode),
            t("本地 IP") to snapshot.localIp.ifBlank { "—" },
            t("网关") to snapshot.gateway.ifBlank { "—" }
        )
    )
}

@Composable
private fun KernelPanel(snapshot: KernelSnapshot) {
    ListPanel(
        rows = listOf(
            t("内核版本") to snapshot.version.ifEmpty { t("未运行") },
            t("运行状态") to when (snapshot.state) {
                VpnState.Connected -> t("运行中")
                VpnState.Stopped -> t("已停止")
                VpnState.Failed -> t("连接异常")
                else -> t("切换中")
            }
        )
    )
}

@Composable
private fun ListPanel(rows: List<Pair<String, String>>) {
    GlassSurface(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { index, (title, value) ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = NativeTokens.Space.panelPad),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                        thickness = 0.5.dp
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(NativeTokens.Space.row)
                        .padding(horizontal = NativeTokens.Space.panelPad),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = NativeTokens.Type.rowTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = value,
                        style = NativeTokens.Type.rowValue,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun modeLabel(mode: String): String = when (mode.lowercase()) {
    "global" -> t("全局")
    "direct" -> t("直连")
    else -> t("规则")
}

/** Native bars: activity in amber, the secondary series in a resting grey. */
@Composable
private fun RateChart(
    history: List<Pair<Long, Long>>,
    downColor: Color,
    upColor: Color,
    modifier: Modifier = Modifier,
    description: String? = null
) {
    Canvas(
        modifier = modifier.then(
            if (description == null) {
                Modifier
            } else {
                Modifier.semantics { contentDescription = description }
            }
        )
    ) {
        if (history.isEmpty()) return@Canvas
        val max = history.maxOfOrNull { maxOf(it.first, it.second) }?.coerceAtLeast(1L) ?: 1L
        val slot = size.width / 60f
        val barWidth = (slot * 0.32f).coerceAtLeast(1f)
        val baseline = size.height
        history.forEachIndexed { index, sample ->
            val x = size.width - (history.size - index) * slot
            val downHeight = (sample.first.toFloat() / max) * size.height
            val upHeight = (sample.second.toFloat() / max) * size.height
            if (downHeight > 0f) {
                drawRoundRect(
                    color = downColor,
                    topLeft = Offset(x, baseline - downHeight),
                    size = Size(barWidth, downHeight),
                    cornerRadius = CornerRadius(barWidth / 2)
                )
            }
            if (upHeight > 0f) {
                drawRoundRect(
                    color = upColor,
                    topLeft = Offset(x + barWidth + slot * 0.08f, baseline - upHeight),
                    size = Size(barWidth, upHeight),
                    cornerRadius = CornerRadius(barWidth / 2)
                )
            }
        }
    }
}
