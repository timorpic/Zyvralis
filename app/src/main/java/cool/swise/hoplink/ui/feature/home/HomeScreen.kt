package cool.swise.hoplink.ui.feature.home

import cool.swise.hoplink.mihomo.displayName
import cool.swise.hoplink.i18n.t

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cool.swise.hoplink.R
import cool.swise.hoplink.data.repository.KernelSnapshot
import cool.swise.hoplink.data.settings.SessionSummary
import cool.swise.hoplink.design.theme.BabyBluePalette
import cool.swise.hoplink.design.theme.Dimens
import cool.swise.hoplink.ui.common.formatBytes
import cool.swise.hoplink.ui.common.formatDateTime
import cool.swise.hoplink.ui.common.formatDuration
import cool.swise.hoplink.ui.common.formatElapsed
import cool.swise.hoplink.service.VpnState
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggle: () -> Unit,
    onRefresh: () -> Unit,
    onModeSelected: (String) -> Unit,
    onUpdateSubscription: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateProxy: () -> Unit,
    onNavigateLogs: () -> Unit,
    onNavigateRules: () -> Unit,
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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.ItemSpacing),
            verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing)
        ) {
            Header(
                onNavigateSettings = onNavigateSettings,
                onNavigateProxy = onNavigateProxy,
                onNavigateLogs = onNavigateLogs,
                onNavigateRules = onNavigateRules,
                onRefresh = onRefresh
            )
            ConnectionCard(state = state, onToggle = onToggle)
            ModeCard(
                mode = state.snapshot.mode,
                connected = state.snapshot.state == VpnState.Connected,
                onModeSelected = onModeSelected
            )
            SessionCard(snapshot = state.snapshot, lastSession = state.lastSession)
            ProfileCard(snapshot = state.snapshot)
            StrategyCard(snapshot = state.snapshot, onNavigateProxy = onNavigateProxy)
            QuickActions(
                connected = state.snapshot.state == VpnState.Connected,
                onUpdateSubscription = onUpdateSubscription,
                onRefresh = onRefresh,
                onNavigateProxy = onNavigateProxy
            )
            KernelCard(snapshot = state.snapshot)
        }
    }
}

@Composable
private fun Header(
    onNavigateSettings: () -> Unit,
    onNavigateProxy: () -> Unit,
    onNavigateLogs: () -> Unit,
    onNavigateRules: () -> Unit,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "hopLink",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = t("基于 mihomo 内核"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRefresh) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = t("刷新"),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(onClick = onNavigateRules) {
            Icon(
                imageVector = Icons.Filled.Rule,
                contentDescription = t("规则"),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(onClick = onNavigateLogs) {
            Icon(
                imageVector = Icons.Filled.Article,
                contentDescription = t("日志"),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(onClick = onNavigateSettings) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = t("设置"),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ConnectionCard(state: HomeUiState, onToggle: () -> Unit) {
    val vpnState = state.snapshot.state
    val isConnected = vpnState == VpnState.Connected
    val isBusy = vpnState == VpnState.Starting || vpnState == VpnState.Stopping

    val ringColor by animateColorAsState(
        targetValue = when (vpnState) {
            VpnState.Connected -> MaterialTheme.colorScheme.primary
            VpnState.Starting, VpnState.Stopping -> BabyBluePalette.Blue400
            VpnState.Failed -> MaterialTheme.colorScheme.error
            VpnState.Stopped -> BabyBluePalette.Blue300
        },
        label = "ring"
    )

    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (isBusy) 1.06f else 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "scale"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.CardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
        ) {
            Box(
                modifier = Modifier
                    .size(148.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .background(ringColor.copy(alpha = 0.18f), CircleShape)
                    .clickable(enabled = !isBusy, onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .background(ringColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(40.dp),
                            color = Color.White,
                            strokeWidth = 3.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PowerSettingsNew,
                            contentDescription = if (isConnected) t("断开连接") else t("建立连接"),
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }

            Text(
                text = when (vpnState) {
                    VpnState.Stopped -> t("未连接")
                    VpnState.Starting -> t("正在启动")
                    VpnState.Connected -> t("已连接")
                    VpnState.Stopping -> t("正在停止")
                    VpnState.Failed -> t("连接异常")
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = when {
                    vpnState == VpnState.Connected -> t("流量经 mihomo 内核转发")
                    state.pendingPermission -> t("等待 VPN 授权")
                    vpnState == VpnState.Failed -> state.snapshot.error ?: t("内核启动失败")
                    else -> t("点击开始代理")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (vpnState == VpnState.Failed) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center
            )

            if (vpnState == VpnState.Failed) {
                Button(onClick = onToggle) { Text(t("重试")) }
            }
        }
    }
}

@Composable
private fun SessionCard(snapshot: KernelSnapshot, lastSession: SessionSummary?) {
    InfoCard(title = t("会话")) {
        val startedAt = snapshot.sessionStartedAt
        if (snapshot.state == VpnState.Connected && startedAt != null) {
            var now by remember { mutableStateOf(System.currentTimeMillis()) }
            LaunchedEffect(startedAt) {
                while (true) {
                    delay(1000)
                    now = System.currentTimeMillis()
                }
            }
            SessionRow(t("开始于"), formatDateTime(startedAt))
            SessionRow(t("持续时间"), formatDuration(startedAt, now))
            SessionRow(t("上行"), formatBytes(snapshot.uploadTotal))
            SessionRow(t("下行"), formatBytes(snapshot.downloadTotal))
        } else if (lastSession != null) {
            SessionRow(t("上次会话 · %s", formatDateTime(lastSession.startedAt)), "")
            SessionRow(t("持续时间"), formatElapsed(lastSession.durationMs))
            SessionRow(t("上行"), formatBytes(lastSession.upload))
            SessionRow(t("下行"), formatBytes(lastSession.download))
        } else {
            Text(
                text = t("暂无会话记录"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SessionRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (value.isNotEmpty()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ProfileCard(snapshot: KernelSnapshot) {
    InfoCard(title = t("当前配置")) {
        val profile = snapshot.profile
        if (profile == null) {
            Text(
                text = t("尚未导入配置"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = profile.displayName(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when (profile.source.type.name) {
                    "Url" -> t("远程订阅 · %s", profile.source.location)
                    else -> t("本地文件")
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModeCard(mode: String, connected: Boolean, onModeSelected: (String) -> Unit) {
    InfoCard(title = t("代理模式")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
        ) {
            ModeButton("rule", t("规则"), mode, connected, onModeSelected, Modifier.weight(1f))
            ModeButton("global", t("全局"), mode, connected, onModeSelected, Modifier.weight(1f))
            ModeButton("direct", t("直连"), mode, connected, onModeSelected, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ModeButton(
    value: String,
    label: String,
    current: String,
    enabled: Boolean,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = current.equals(value, ignoreCase = true)
    FilledTonalButton(
        onClick = { onSelected(value) },
        enabled = enabled,
        modifier = modifier,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            contentColor = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            }
        )
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun StrategyCard(snapshot: KernelSnapshot, onNavigateProxy: () -> Unit) {
    InfoCard(title = t("当前策略组"), onClick = onNavigateProxy) {
        if (snapshot.strategies.isEmpty()) {
            Text(
                text = if (snapshot.state == VpnState.Connected) {
                    t("内核未返回策略组")
                } else {
                    t("连接后可查看策略组")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@InfoCard
        }

        snapshot.strategies.forEach { strategy ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strategy.group,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = strategy.node,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = strategy.delay?.let { "$it ms" } ?: "—",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun QuickActions(
    connected: Boolean,
    onUpdateSubscription: () -> Unit,
    onRefresh: () -> Unit,
    onNavigateProxy: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
        ) {
            FilledTonalButton(
                onClick = onUpdateSubscription,
                enabled = connected,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.filledTonalButtonColors()
            ) { Text(t("重载配置")) }

            FilledTonalButton(
                onClick = onRefresh,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.filledTonalButtonColors()
            ) { Text(t("刷新状态")) }
        }

        FilledTonalButton(
            onClick = onNavigateProxy,
            enabled = connected,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.filledTonalButtonColors()
        ) { Text(t("节点测速")) }
    }
}

@Composable
private fun KernelCard(snapshot: KernelSnapshot) {
    InfoCard(title = t("内核")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = t("mihomo 版本"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = snapshot.version.ifEmpty { t("未运行") },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(Dimens.SmallSpacing))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = t("运行状态"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = when (snapshot.state) {
                    VpnState.Connected -> t("运行中")
                    VpnState.Stopped -> t("已停止")
                    else -> t("切换中")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            content()
        }
    }
}
