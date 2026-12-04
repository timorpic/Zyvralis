package cool.swise.hoplink.ui.feature.home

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
import androidx.compose.runtime.remember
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
import cool.swise.hoplink.design.theme.BabyBluePalette
import cool.swise.hoplink.design.theme.Dimens
import cool.swise.hoplink.service.VpnState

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
            ProfileCard(snapshot = state.snapshot)
            ModeCard(
                mode = state.snapshot.mode,
                connected = state.snapshot.state == VpnState.Connected,
                onModeSelected = onModeSelected
            )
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
                text = "基于 mihomo 内核",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRefresh) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "刷新",
                tint = BabyBluePalette.Blue600
            )
        }
        IconButton(onClick = onNavigateRules) {
            Icon(
                imageVector = Icons.Filled.Rule,
                contentDescription = "规则",
                tint = BabyBluePalette.Blue600
            )
        }
        IconButton(onClick = onNavigateLogs) {
            Icon(
                imageVector = Icons.Filled.Article,
                contentDescription = "日志",
                tint = BabyBluePalette.Blue600
            )
        }
        IconButton(onClick = onNavigateSettings) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.navigation_settings),
                tint = BabyBluePalette.Blue600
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
            VpnState.Connected -> BabyBluePalette.Blue500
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
                            contentDescription = if (isConnected) "断开连接" else "建立连接",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }

            Text(
                text = when (vpnState) {
                    VpnState.Stopped -> "未连接"
                    VpnState.Starting -> "正在启动"
                    VpnState.Connected -> "已连接"
                    VpnState.Stopping -> "正在停止"
                    VpnState.Failed -> "连接异常"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = when {
                    vpnState == VpnState.Connected -> "流量经 mihomo 内核转发"
                    state.pendingPermission -> "等待 VPN 授权"
                    vpnState == VpnState.Failed -> state.snapshot.error ?: "内核启动失败"
                    else -> "点击开始代理"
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
                Button(onClick = onToggle) { Text("重试") }
            }
        }
    }
}

@Composable
private fun ProfileCard(snapshot: KernelSnapshot) {
    InfoCard(title = "当前配置") {
        val profile = snapshot.profile
        if (profile == null) {
            Text(
                text = "尚未导入配置",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = profile.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when (profile.source.type.name) {
                    "Url" -> "远程订阅 · ${profile.source.location}"
                    else -> "本地文件"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModeCard(mode: String, connected: Boolean, onModeSelected: (String) -> Unit) {
    InfoCard(title = "代理模式") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
        ) {
            ModeButton("rule", "规则", mode, connected, onModeSelected, Modifier.weight(1f))
            ModeButton("global", "全局", mode, connected, onModeSelected, Modifier.weight(1f))
            ModeButton("direct", "直连", mode, connected, onModeSelected, Modifier.weight(1f))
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
            containerColor = if (selected) BabyBluePalette.Blue500 else BabyBluePalette.Blue100,
            contentColor = if (selected) Color.White else BabyBluePalette.Blue800
        )
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun StrategyCard(snapshot: KernelSnapshot, onNavigateProxy: () -> Unit) {
    InfoCard(title = "当前策略组", onClick = onNavigateProxy) {
        if (snapshot.strategies.isEmpty()) {
            Text(
                text = if (snapshot.state == VpnState.Connected) {
                    "内核未返回策略组"
                } else {
                    "连接后可查看策略组"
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
                    color = BabyBluePalette.Blue600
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
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = BabyBluePalette.Blue100,
                    contentColor = BabyBluePalette.Blue800
                )
            ) { Text("重载配置") }

            FilledTonalButton(
                onClick = onRefresh,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = BabyBluePalette.Blue100,
                    contentColor = BabyBluePalette.Blue800
                )
            ) { Text("刷新状态") }
        }

        FilledTonalButton(
            onClick = onNavigateProxy,
            enabled = connected,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = BabyBluePalette.Blue100,
                contentColor = BabyBluePalette.Blue800
            )
        ) { Text("节点测速") }
    }
}

@Composable
private fun KernelCard(snapshot: KernelSnapshot) {
    InfoCard(title = "内核") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "mihomo 版本",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = snapshot.version.ifEmpty { "未运行" },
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
                text = "运行状态",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = when (snapshot.state) {
                    VpnState.Connected -> "运行中"
                    VpnState.Stopped -> "已停止"
                    else -> "切换中"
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
