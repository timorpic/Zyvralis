package cool.swise.hoplink.ui.feature.home

import cool.swise.hoplink.i18n.t

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import cool.swise.hoplink.R
import cool.swise.hoplink.data.repository.KernelSnapshot
import cool.swise.hoplink.design.component.AdaptiveTwoColumn
import cool.swise.hoplink.design.component.GlassCard
import cool.swise.hoplink.design.component.GlassSurface
import cool.swise.hoplink.design.theme.Dimens
import cool.swise.hoplink.design.theme.snackbarAboveFloatingBar
import cool.swise.hoplink.design.theme.Motion
import cool.swise.hoplink.design.theme.fluidClickable
import cool.swise.hoplink.design.theme.successColor
import cool.swise.hoplink.design.theme.uploadColor
import cool.swise.hoplink.service.VpnState
import cool.swise.hoplink.common.formatBytes
import cool.swise.hoplink.common.formatElapsed
import cool.swise.hoplink.common.formatRate
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggle: () -> Unit,
    onRefresh: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateLogs: () -> Unit,
    onNavigateRules: () -> Unit,
    onNavigateConnections: () -> Unit,
    onVisibleChange: (Boolean) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val density = LocalDensity.current
    var headerHeight by remember { mutableStateOf(Dimens.HeaderContentPadding) }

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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.snackbarAboveFloatingBar()) }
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
                    .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.ItemSpacing)
                    .padding(top = headerHeight)
                    .padding(bottom = Dimens.FloatingBarContentPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing)
            ) {
                AdaptiveTwoColumn(
                    left = {
                        StatusCard(state = state, onToggle = onToggle)
                        ActivityCard(state = state, onOpen = onNavigateConnections)
                    },
                    right = {
                        NetworkCard(snapshot = state.snapshot)
                        KernelCard(snapshot = state.snapshot)
                    }
                )
            }
            // The header stays pinned while cards scroll beneath a fade of the
            // page background, so the logo never collides with card text.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        val measured = with(density) { coordinates.size.height.toDp() }
                        if (measured != headerHeight) headerHeight = measured
                    }
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to MaterialTheme.colorScheme.background,
                                0.75f to MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                                1f to MaterialTheme.colorScheme.background.copy(alpha = 0f)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = Dimens.ScreenPadding,
                            vertical = Dimens.ItemSpacing
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Header(
                        mode = state.snapshot.mode,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 56.dp)
                    )
                }
                HeaderActions(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = Dimens.ScreenPadding),
                    onNavigateSettings = onNavigateSettings,
                    onNavigateLogs = onNavigateLogs,
                    onNavigateRules = onNavigateRules,
                    onRefresh = onRefresh
                )
            }
        }
    }
}

@Composable
private fun Header(mode: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = null,
            modifier = Modifier.size(44.dp)
        )
        Spacer(Modifier.width(Dimens.SmallSpacing))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "hopLink",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = modeTitle(mode),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Floating capsule that expands to the left over the page content. */
@Composable
private fun HeaderActions(
    modifier: Modifier = Modifier,
    onNavigateSettings: () -> Unit,
    onNavigateLogs: () -> Unit,
    onNavigateRules: () -> Unit,
    onRefresh: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(percent = 50),
        translucent = false
    ) {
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
                    HeaderAction(Icons.Filled.Article, t("日志")) {
                        expanded = false
                        onNavigateLogs()
                    }
                    HeaderAction(Icons.Filled.Settings, t("设置")) {
                        expanded = false
                        onNavigateSettings()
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
                        tint = MaterialTheme.colorScheme.primary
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
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun StatusCard(state: HomeUiState, onToggle: () -> Unit) {
    val vpnState = state.snapshot.state
    val isConnected = vpnState == VpnState.Connected
    val isBusy = vpnState == VpnState.Starting || vpnState == VpnState.Stopping

    val accent by animateColorAsState(
        targetValue = when (vpnState) {
            VpnState.Connected -> successColor()
            VpnState.Starting, VpnState.Stopping -> MaterialTheme.colorScheme.primary
            VpnState.Failed -> MaterialTheme.colorScheme.error
            VpnState.Stopped -> MaterialTheme.colorScheme.outline
        },
        label = "statusDot"
    )

    val statusLabel = when (vpnState) {
        VpnState.Stopped -> t("未连接")
        VpnState.Starting -> t("正在启动")
        VpnState.Connected -> t("已连接")
        VpnState.Stopping -> t("正在停止")
        VpnState.Failed -> t("连接异常")
    }

    val startedAt = state.snapshot.sessionStartedAt
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) {
        while (startedAt != null) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val timer = if (startedAt != null) formatElapsed(now - startedAt) else "00:00:00"

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.CardPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(accent, CircleShape)
            )
            Spacer(Modifier.width(Dimens.ItemSpacing))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = timer,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AnimatedContent(
                    targetState = statusLabel,
                    transitionSpec = {
                        fadeIn(tween(Motion.MediumMs)) togetherWith fadeOut(tween(Motion.ShortMs))
                    },
                    label = "statusLabel"
                ) { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (vpnState == VpnState.Failed) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .fluidClickable(enabled = !isBusy, onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.PowerSettingsNew,
                        contentDescription = if (isConnected) t("断开连接") else t("建立连接"),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
        if (vpnState == VpnState.Failed) {
            Text(
                text = state.snapshot.error ?: t("内核启动失败"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(
                    start = Dimens.CardPadding,
                    end = Dimens.CardPadding,
                    bottom = Dimens.SmallSpacing
                )
            )
        }
    }
}

@Composable
private fun ActivityCard(state: HomeUiState, onOpen: () -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.CardPadding)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = t("活动"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(Dimens.SmallSpacing))
            Row(modifier = Modifier.fillMaxWidth()) {
                RateColumn(
                    label = t("下行"),
                    value = formatRate(state.downloadRate),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                RateColumn(
                    label = t("上行"),
                    value = formatRate(state.uploadRate),
                    color = uploadColor(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(Dimens.ItemSpacing))
            RateChart(
                history = state.rateHistory,
                downColor = MaterialTheme.colorScheme.primary,
                upColor = uploadColor(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            )
            Spacer(Modifier.height(Dimens.ItemSpacing))
            Row(modifier = Modifier.fillMaxWidth()) {
                StatColumn(
                    label = t("累计下行"),
                    value = formatBytes(state.snapshot.downloadTotal),
                    modifier = Modifier.weight(1f)
                )
                StatColumn(
                    label = t("累计上行"),
                    value = formatBytes(state.snapshot.uploadTotal),
                    modifier = Modifier.weight(1f)
                )
                StatColumn(
                    label = t("连接数"),
                    value = state.snapshot.connectionCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RateColumn(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun StatColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Mirrors Surge's rolling 60-second bar chart, without keeping historical data. */
@Composable
private fun RateChart(
    history: List<Pair<Long, Long>>,
    downColor: Color,
    upColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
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

@Composable
private fun NetworkCard(snapshot: KernelSnapshot) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
        ) {
            Text(
                text = t("网络"),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            NetworkRow(
                label = t("网络类型"),
                value = snapshot.networkLabel.ifBlank { t("未知网络") }
            )
            NetworkRow(label = t("代理模式"), value = modeLabel(snapshot.mode))
            NetworkRow(label = t("本地 IP"), value = snapshot.localIp.ifBlank { "—" })
            NetworkRow(label = t("网关"), value = snapshot.gateway.ifBlank { "—" })
        }
    }
}

@Composable
private fun NetworkRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun KernelCard(snapshot: KernelSnapshot) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
        ) {
            Text(
                text = t("内核"),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            NetworkRow(label = t("内核版本"), value = snapshot.version.ifEmpty { t("未运行") })
            NetworkRow(
                label = t("运行状态"),
                value = when (snapshot.state) {
                    VpnState.Connected -> t("运行中")
                    VpnState.Stopped -> t("已停止")
                    VpnState.Failed -> t("连接异常")
                    else -> t("切换中")
                }
            )
            if (snapshot.state == VpnState.Failed) {
                Text(
                    text = snapshot.error ?: t("内核启动失败"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun modeLabel(mode: String): String = when (mode.lowercase()) {
    "global" -> t("全局")
    "direct" -> t("直连")
    else -> t("规则")
}

private fun modeTitle(mode: String): String = when (mode.lowercase()) {
    "global" -> t("全局模式")
    "direct" -> t("直连模式")
    else -> t("规则模式")
}
