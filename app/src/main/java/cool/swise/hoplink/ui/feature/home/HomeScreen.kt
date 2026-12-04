package cool.swise.hoplink.ui.feature.home

import cool.swise.hoplink.mihomo.displayName
import cool.swise.hoplink.i18n.t

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cool.swise.hoplink.data.repository.KernelSnapshot
import cool.swise.hoplink.data.settings.SessionSummary
import cool.swise.hoplink.design.theme.BabyBluePalette
import cool.swise.hoplink.design.theme.Dimens
import cool.swise.hoplink.design.theme.Motion
import cool.swise.hoplink.design.theme.fluidClickable
import cool.swise.hoplink.design.theme.successColor
import cool.swise.hoplink.ui.common.formatBytes
import cool.swise.hoplink.ui.common.formatRate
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
            StatusHero(state = state, onToggle = onToggle)
            SessionSection(
                snapshot = state.snapshot,
                lastSession = state.lastSession,
                uploadRate = state.uploadRate,
                downloadRate = state.downloadRate
            )
            ConfigSection(
                snapshot = state.snapshot,
                onModeSelected = onModeSelected
            )
            StrategySection(snapshot = state.snapshot, onNavigateProxy = onNavigateProxy)
            QuickActions(
                connected = state.snapshot.state == VpnState.Connected,
                onUpdateSubscription = onUpdateSubscription,
                onRefresh = onRefresh,
                onNavigateProxy = onNavigateProxy
            )
            KernelSection(snapshot = state.snapshot)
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
private fun StatusHero(state: HomeUiState, onToggle: () -> Unit) {
    val vpnState = state.snapshot.state
    val isConnected = vpnState == VpnState.Connected
    val isBusy = vpnState == VpnState.Starting || vpnState == VpnState.Stopping
    val success = successColor()

    val accent by animateColorAsState(
        targetValue = when (vpnState) {
            VpnState.Connected -> success
            VpnState.Starting, VpnState.Stopping -> BabyBluePalette.Blue400
            VpnState.Failed -> MaterialTheme.colorScheme.error
            VpnState.Stopped -> BabyBluePalette.Blue300
        },
        label = "accent"
    )

    // Light accents need dark glyphs to stay readable in dark mode.
    val onAccent = if (accent.luminance() > 0.5f) Color(0xFF0B1220) else Color.White

    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (isBusy) 1.06f else 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "scale"
    )

    val statusLabel = when (vpnState) {
        VpnState.Stopped -> t("未连接")
        VpnState.Starting -> t("正在启动")
        VpnState.Connected -> t("已连接")
        VpnState.Stopping -> t("正在停止")
        VpnState.Failed -> t("连接异常")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.SmallSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.ItemSpacing)
    ) {
        StatusPill(label = statusLabel, color = accent)

        Box(
            modifier = Modifier
                .size(132.dp)
                .background(accent.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .background(accent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .shadow(elevation = 14.dp, shape = CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(accent, accent.copy(alpha = 0.78f))
                            ),
                            CircleShape
                        )
                        .fluidClickable(enabled = !isBusy, onClick = onToggle),
                    contentAlignment = Alignment.Center
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = onAccent,
                            strokeWidth = 3.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PowerSettingsNew,
                            contentDescription = if (isConnected) t("断开连接") else t("建立连接"),
                            tint = onAccent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = statusLabel,
            transitionSpec = {
                fadeIn(tween(Motion.MediumMs)) togetherWith fadeOut(tween(Motion.ShortMs))
            },
            label = "statusLabel"
        ) { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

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

@Composable
private fun StatusPill(label: String, color: Color) {
    Row(
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = color
        )
    }
}

@Composable
private fun SessionSection(
    snapshot: KernelSnapshot,
    lastSession: SessionSummary?,
    uploadRate: Long,
    downloadRate: Long
) {
    SectionTitle(t("会话"))
    SectionCard {
        val startedAt = snapshot.sessionStartedAt
        if (snapshot.state == VpnState.Connected && startedAt != null) {
            var now by remember { mutableStateOf(System.currentTimeMillis()) }
            LaunchedEffect(startedAt) {
                while (true) {
                    delay(1000)
                    now = System.currentTimeMillis()
                }
            }
            SettingRow(icon = null, title = t("开始于"), value = formatDateTime(startedAt))
            DividerLine()
            SettingRow(icon = null, title = t("持续时间"), value = formatDuration(startedAt, now))
            DividerLine()
            SettingRow(icon = null, title = t("实时上行"), value = formatRate(uploadRate))
            DividerLine()
            SettingRow(icon = null, title = t("实时下行"), value = formatRate(downloadRate))
            DividerLine()
            SettingRow(icon = null, title = t("累计上行"), value = formatBytes(snapshot.uploadTotal))
            DividerLine()
            SettingRow(icon = null, title = t("累计下行"), value = formatBytes(snapshot.downloadTotal))
        } else if (lastSession != null) {
            SettingRow(
                icon = null,
                title = t("上次会话"),
                value = formatDateTime(lastSession.startedAt)
            )
            DividerLine()
            SettingRow(icon = null, title = t("持续时间"), value = formatElapsed(lastSession.durationMs))
            DividerLine()
            SettingRow(icon = null, title = t("上行"), value = formatBytes(lastSession.upload))
            DividerLine()
            SettingRow(icon = null, title = t("下行"), value = formatBytes(lastSession.download))
        } else {
            Text(
                text = t("暂无会话记录"),
                modifier = Modifier.padding(Dimens.CardPadding),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ConfigSection(snapshot: KernelSnapshot, onModeSelected: (String) -> Unit) {
    val connected = snapshot.state == VpnState.Connected

    SectionTitle(t("配置项"))
    SectionCard {
        val profile = snapshot.profile
        SettingRow(
            icon = Icons.Filled.Tune,
            title = t("当前配置"),
            value = profile?.displayName() ?: t("尚未导入配置"),
            detail = profile?.let {
                when (it.source.type.name) {
                    "Url" -> t("远程订阅")
                    else -> t("本地文件")
                }
            }
        )
        DividerLine()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.CardPadding, vertical = Dimens.ItemSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.SwapHoriz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(Dimens.ItemSpacing))
            Text(
                text = t("代理模式"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Dimens.CardPadding, end = Dimens.CardPadding, bottom = Dimens.CardPadding),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
        ) {
            ModeButton("rule", t("规则"), snapshot.mode, connected, onModeSelected, Modifier.weight(1f))
            ModeButton("global", t("全局"), snapshot.mode, connected, onModeSelected, Modifier.weight(1f))
            ModeButton("direct", t("直连"), snapshot.mode, connected, onModeSelected, Modifier.weight(1f))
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
private fun StrategySection(snapshot: KernelSnapshot, onNavigateProxy: () -> Unit) {
    SectionTitle(t("策略"))
    SectionCard {
        if (snapshot.strategies.isEmpty()) {
            Text(
                text = if (snapshot.state == VpnState.Connected) {
                    t("内核未返回策略组")
                } else {
                    t("连接后可查看策略组")
                },
                modifier = Modifier.padding(Dimens.CardPadding),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            snapshot.strategies.forEachIndexed { index, strategy ->
                if (index > 0) DividerLine()
                SettingRow(
                    icon = null,
                    title = strategy.group,
                    value = strategy.delay?.let { "$it ms" } ?: "",
                    detail = strategy.node,
                    onClick = onNavigateProxy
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
private fun KernelSection(snapshot: KernelSnapshot) {
    SectionTitle(t("内核"))
    SectionCard {
        SettingRow(
            icon = null,
            title = t("mihomo 版本"),
            value = snapshot.version.ifEmpty { t("未运行") }
        )
        DividerLine()
        SettingRow(
            icon = null,
            title = t("运行状态"),
            value = when (snapshot.state) {
                VpnState.Connected -> t("运行中")
                VpnState.Stopped -> t("已停止")
                VpnState.Failed -> t("连接异常")
                else -> t("切换中")
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 4.dp, top = Dimens.SmallSpacing),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun DividerLine() {
    HorizontalDivider(
        modifier = Modifier.padding(start = Dimens.CardPadding),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector?,
    title: String,
    value: String,
    detail: String? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Dimens.CardPadding, vertical = Dimens.ItemSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(Dimens.ItemSpacing))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (value.isNotEmpty()) {
            Text(
                text = value,
                modifier = Modifier.padding(start = Dimens.SmallSpacing),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End
            )
        }
        if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}
