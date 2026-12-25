package cool.swise.zyvralis.ui.feature.home

import cool.swise.zyvralis.i18n.t

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import cool.swise.zyvralis.R
import cool.swise.zyvralis.common.formatBytes
import cool.swise.zyvralis.common.formatElapsed
import cool.swise.zyvralis.common.formatRate
import cool.swise.zyvralis.data.repository.KernelSnapshot
import cool.swise.zyvralis.design.component.AdaptiveTwoColumn
import cool.swise.zyvralis.design.component.ContentSurface
import cool.swise.zyvralis.design.component.ContentWell
import cool.swise.zyvralis.design.component.GlassSurface
import cool.swise.zyvralis.design.component.InkGlassSurface
import cool.swise.zyvralis.design.component.ToolbarCircle
import cool.swise.zyvralis.design.theme.Motion
import cool.swise.zyvralis.design.theme.AirTokens
import cool.swise.zyvralis.design.theme.fluidClickable
import cool.swise.zyvralis.design.theme.fluidPressable
import cool.swise.zyvralis.design.theme.snackbarAboveFloatingBar
import cool.swise.zyvralis.design.theme.successColor
import cool.swise.zyvralis.service.VpnState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AirTokens.Space.page)
                    .padding(top = AirTokens.Space.inlineGap)
            ) {
                Toolbar(
                    state = state,
                    onToggle = onToggle,
                    onNavigateLogs = onNavigateLogs,
                    onNavigateRules = onNavigateRules,
                    onRefresh = onRefresh
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AirTokens.Space.page)
                    .padding(top = AirTokens.Space.inlineGap)
                    .padding(bottom = AirTokens.Space.floatingBarInset)
            ) {
                AdaptiveTwoColumn(
                    left = {
                        Hero(state = state)
                        ActivityPanel(state = state, onOpen = onNavigateConnections)
                    },
                    right = {
                        NetworkPanel(snapshot = state.snapshot)
                        KernelPanel(snapshot = state.snapshot)
                    }
                )
            }
        }
    }
}

@Composable
private fun Toolbar(
    state: HomeUiState,
    onToggle: () -> Unit,
    onNavigateLogs: () -> Unit,
    onNavigateRules: () -> Unit,
    onRefresh: () -> Unit
) {
    var tapCount by remember { mutableStateOf(0) }
    var lastTapAt by remember { mutableStateOf(0L) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        GlassSurface(
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics {
                    contentDescription = t("Zyvralis 日志")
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
                    .heightIn(min = AirTokens.Space.toolbar)
                    .padding(
                        horizontal = AirTokens.Space.panelGap,
                        vertical = AirTokens.Space.inlineGap
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(AirTokens.Space.inlineGap))
                Text(
                    text = "Zyvralis",
                    style = AirTokens.Type.toolbarPill,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AirTokens.Space.inlineGap)
        ) {
            ConnectCapsule(
                connected = state.snapshot.state == VpnState.Connected,
                busy = state.snapshot.state == VpnState.Starting ||
                    state.snapshot.state == VpnState.Stopping,
                onToggle = onToggle
            )
            MoreMenu(
                onNavigateRules = onNavigateRules,
                onRefresh = onRefresh
            )
        }
    }
}

@Composable
private fun ConnectCapsule(
    connected: Boolean,
    busy: Boolean,
    onToggle: () -> Unit
) {
    if (!connected && !busy) {
        InkGlassSurface(shape = RoundedCornerShape(percent = 50)) {
            ConnectAction(connected = false, busy = false, onToggle = onToggle)
        }
    } else {
        GlassSurface(shape = RoundedCornerShape(percent = 50)) {
            ConnectAction(connected = connected, busy = busy, onToggle = onToggle)
        }
    }
}

@Composable
private fun MoreMenu(
    onNavigateRules: () -> Unit,
    onRefresh: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        ToolbarCircle(
            icon = Icons.Filled.MoreHoriz,
            contentDescription = t("更多"),
            onClick = { menuExpanded = true }
        )
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            offset = DpOffset(x = (-8).dp, y = 4.dp),
            shape = RoundedCornerShape(AirTokens.Radius.panel),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        ) {
            DropdownMenuItem(
                text = { Text(t("刷新")) },
                leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onRefresh()
                }
            )
            DropdownMenuItem(
                text = { Text(t("规则")) },
                leadingIcon = { Icon(Icons.Filled.Rule, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onNavigateRules()
                }
            )
        }
    }
}

@Composable
private fun ConnectAction(
    connected: Boolean,
    busy: Boolean,
    onToggle: () -> Unit
) {
    val tint = androidx.compose.material3.LocalContentColor.current
    val label = if (connected) t("停止") else t("启动")
    Row(
        modifier = Modifier
            .heightIn(min = AirTokens.Space.toolbar)
            .fluidClickable(enabled = !busy) { onToggle() }
            .padding(horizontal = AirTokens.Space.panelGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = tint
            )
        } else {
            Icon(
                imageVector = Icons.Filled.PowerSettingsNew,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(AirTokens.Space.iconGap))
        Text(
            text = label,
            style = AirTokens.Type.label,
            color = tint,
            maxLines = 1,
            softWrap = false
        )
        if (connected && !busy) {
            Spacer(Modifier.width(AirTokens.Space.iconGap))
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(successColor(), RoundedCornerShape(percent = 50))
            )
        }
    }
}

@Composable
private fun Hero(state: HomeUiState) {
    val vpnState = state.snapshot.state
    val startedAt = state.snapshot.sessionStartedAt
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(startedAt) {
        now = System.currentTimeMillis()
        val job = if (startedAt != null) {
            scope.launch {
                while (true) {
                    delay(1000)
                    now = System.currentTimeMillis()
                }
            }
        } else {
            null
        }
        onPauseOrDispose { job?.cancel() }
    }
    val timer = if (startedAt != null) formatElapsed(now - startedAt) else "00:00"
    val density = LocalDensity.current
    val figureSize = with(density) { if (timer.length > 5) 40.dp.toSp() else 56.dp.toSp() }
    val figureLine = with(density) { if (timer.length > 5) 44.dp.toSp() else 60.dp.toSp() }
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
            style = AirTokens.Type.eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = timer,
            style = AirTokens.Type.heroFigure.copy(
                fontSize = figureSize,
                lineHeight = figureLine,
                letterSpacing = (-1.2).sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false
        )
        Spacer(Modifier.height(6.dp))
        AnimatedContent(
            targetState = statusLabel,
            transitionSpec = {
                fadeIn(tween(Motion.ShortMs)) togetherWith
                    fadeOut(tween(Motion.ShortMs))
            }
        ) { label ->
            Text(
                text = label,
                style = AirTokens.Type.statement,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = note,
            style = AirTokens.Type.note,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ActivityPanel(state: HomeUiState, onOpen: () -> Unit) {
    ContentSurface(
        modifier = Modifier
            .fillMaxWidth()
            .fluidPressable { onOpen() },
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(modifier = Modifier.padding(AirTokens.Space.panelPad)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = t("活动"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "↓ ${formatRate(state.downloadRate)}   ↑ ${formatRate(state.uploadRate)}",
                    style = AirTokens.Type.note,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(AirTokens.Space.panelInnerGap))
            ContentWell(modifier = Modifier.fillMaxWidth()) {
                RateChart(
                    history = state.rateHistory,
                    downColor = MaterialTheme.colorScheme.onSurface,
                    upColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    gridColor = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .padding(horizontal = AirTokens.Space.rowPad, vertical = AirTokens.Space.inlineGap),
                    description = t(
                        "实时速率：下行 %s，上行 %s",
                        formatRate(state.downloadRate),
                        formatRate(state.uploadRate)
                    )
                )
            }
            Spacer(Modifier.height(AirTokens.Space.panelInnerGap))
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
            style = AirTokens.Type.stampLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = AirTokens.Type.stampValue,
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
    ContentSurface(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { index, (title, value) ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = AirTokens.Space.panelPad),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                        thickness = 0.5.dp
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AirTokens.Space.row)
                        .padding(horizontal = AirTokens.Space.panelPad),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = AirTokens.Type.rowTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = value,
                        style = AirTokens.Type.rowValue,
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
    gridColor: Color,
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
        listOf(0.25f, 0.5f, 0.75f).forEach { fraction ->
            drawLine(
                color = gridColor,
                start = Offset(0f, size.height * fraction),
                end = Offset(size.width, size.height * fraction),
                strokeWidth = 1f
            )
        }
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
