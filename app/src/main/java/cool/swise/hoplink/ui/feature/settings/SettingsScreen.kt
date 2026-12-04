package cool.swise.hoplink.ui.feature.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import cool.swise.hoplink.data.repository.DnsSummary
import cool.swise.hoplink.data.settings.SplitTunnelMode
import cool.swise.hoplink.data.settings.ThemeMode
import cool.swise.hoplink.design.component.ScreenScaffold
import cool.swise.hoplink.design.component.SectionCard
import cool.swise.hoplink.design.theme.BabyBluePalette
import cool.swise.hoplink.design.theme.Dimens
import cool.swise.hoplink.service.VpnState

private val ThemeOptions = listOf(
    ThemeMode.System to "跟随系统",
    ThemeMode.Light to "浅色",
    ThemeMode.Dark to "深色"
)

private val LogLevels = listOf(
    "debug" to "调试",
    "info" to "信息",
    "warning" to "警告",
    "error" to "错误"
)

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onThemeChange: (String) -> Unit,
    onAutoStartChange: (Boolean) -> Unit,
    onAllowLanChange: (Boolean) -> Unit,
    onIpv6Change: (Boolean) -> Unit,
    onLogLevelChange: (String) -> Unit,
    onSplitTunnelClick: () -> Unit,
    onRestartKernel: () -> Unit,
    onUpdateGeo: () -> Unit,
    onFlushFakeIp: () -> Unit,
    onFlushDns: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onNavigateRules: () -> Unit,
    onOpenEditor: (String) -> Unit,
    onRefreshEnvironment: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExportBackup) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportBackup) }

    LifecycleResumeEffect(Unit) {
        onRefreshEnvironment()
        onPauseOrDispose { }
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
        ScreenScaffold(
            title = "设置",
            modifier = Modifier.padding(padding)
        ) {
            Spacer(Modifier.height(Dimens.ItemSpacing))

            SectionCard(title = "外观") {
                Spacer(Modifier.height(Dimens.SmallSpacing))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
                ) {
                    ThemeOptions.forEach { (value, label) ->
                        FilterChip(
                            selected = state.themeMode == value,
                            onClick = { onThemeChange(value) },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(Dimens.SmallSpacing))
                StatusRow(
                    title = "通知",
                    value = if (state.notificationsGranted) "已授权" else "未授权",
                    valueColor = if (state.notificationsGranted) {
                        BabyBluePalette.Blue600
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    onClick = {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        runCatching { context.startActivity(intent) }
                    }
                )
            }

            Spacer(Modifier.height(Dimens.ItemSpacing))

            SectionCard(title = "启动") {
                Spacer(Modifier.height(Dimens.SmallSpacing))
                SwitchRow(
                    title = "开机自动连接",
                    subtitle = if (state.vpnPermissionPending) {
                        "尚未授予 VPN 权限，开机后不会连接"
                    } else {
                        "设备启动后自动恢复上次的配置"
                    },
                    checked = state.autoStart,
                    onChange = onAutoStartChange
                )
            }

            Spacer(Modifier.height(Dimens.ItemSpacing))

            SectionCard(title = "VPN") {
                Spacer(Modifier.height(Dimens.SmallSpacing))
                SwitchRow(
                    title = "允许局域网连接",
                    subtitle = "允许同一网络内的设备使用本机代理端口",
                    checked = state.allowLan,
                    onChange = onAllowLanChange
                )
                SwitchRow(
                    title = "启用 IPv6",
                    subtitle = "为 TUN 分配 IPv6 地址并接管 IPv6 流量；地址变更在下次连接时生效",
                    checked = state.ipv6,
                    onChange = onIpv6Change
                )
                StatusRow(
                    title = "应用分流",
                    value = splitTunnelLabel(state),
                    onClick = onSplitTunnelClick
                )
                Text(
                    text = "应用分流在下次连接时生效。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusRow(
                    title = "VPN 授权",
                    value = if (state.vpnPermissionPending) "未授权" else "已授权",
                    valueColor = if (state.vpnPermissionPending) {
                        MaterialTheme.colorScheme.error
                    } else {
                        BabyBluePalette.Blue600
                    }
                )
            }

            Spacer(Modifier.height(Dimens.ItemSpacing))

            SectionCard(title = "DNS") {
                Spacer(Modifier.height(Dimens.SmallSpacing))
                val dns = state.dns
                if (dns == null) {
                    Text(
                        text = "当前配置未定义 dns 段，内核使用直连解析",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    DnsRows(dns)
                }
                TextButton(
                    onClick = {
                        state.profileId?.let(onOpenEditor)
                    },
                    enabled = state.profileId != null
                ) {
                    Text("在 YAML 编辑器中修改 DNS")
                }
            }

            Spacer(Modifier.height(Dimens.ItemSpacing))

            SectionCard(title = "内核") {
                Spacer(Modifier.height(Dimens.SmallSpacing))
                StatusRow(title = "运行状态", value = kernelStateLabel(state.kernelState))
                StatusRow(title = "mihomo 版本", value = state.kernelVersion.ifEmpty { "未运行" })
                StatusRow(title = "当前配置", value = state.profileName ?: "未选择")
                Text(
                    text = "日志级别",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = Dimens.SmallSpacing)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
                ) {
                    LogLevels.forEach { (value, label) ->
                        FilterChip(
                            selected = state.logLevel == value,
                            onClick = { onLogLevelChange(value) },
                            label = { Text(label) }
                        )
                    }
                }
                Text(
                    text = "内核随应用版本发布，更新应用即更新内核。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(Dimens.SmallSpacing))
                ActionRow(
                    title = "重启内核",
                    enabled = state.kernelState == VpnState.Connected && !state.busy,
                    busy = state.busy,
                    onClick = onRestartKernel
                )
            }

            Spacer(Modifier.height(Dimens.ItemSpacing))

            SectionCard(title = "高级") {
                Spacer(Modifier.height(Dimens.SmallSpacing))
                StatusRow(title = "规则列表", value = "查看", onClick = onNavigateRules)
                ActionRow(
                    title = "更新 GeoIP / GeoSite",
                    enabled = state.kernelState == VpnState.Connected && !state.busy,
                    busy = state.busy,
                    onClick = onUpdateGeo
                )
                ActionRow(
                    title = "清空 Fake-IP 缓存",
                    enabled = state.kernelState == VpnState.Connected && !state.busy,
                    busy = false,
                    onClick = onFlushFakeIp
                )
                ActionRow(
                    title = "清空 DNS 缓存",
                    enabled = state.kernelState == VpnState.Connected && !state.busy,
                    busy = false,
                    onClick = onFlushDns
                )
                Spacer(Modifier.height(Dimens.SmallSpacing))
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)) {
                    FilledTonalButton(
                        onClick = { exportLauncher.launch("hoplink-backup.json") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = BabyBluePalette.Blue100,
                            contentColor = BabyBluePalette.Blue800
                        )
                    ) { Text("导出备份") }
                    FilledTonalButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = BabyBluePalette.Blue100,
                            contentColor = BabyBluePalette.Blue800
                        )
                    ) { Text("恢复备份") }
                }
            }

            Spacer(Modifier.height(Dimens.SectionSpacing))
        }
    }
}

@Composable
private fun DnsRows(dns: DnsSummary) {
    dns.enhancedMode?.let { mode ->
        StatusRow(title = "解析模式", value = mode)
    }
    if (dns.nameservers.isNotEmpty()) {
        StatusRow(title = "主 DNS", value = dns.nameservers.joinToString(", "))
    }
    if (dns.fallback.isNotEmpty()) {
        StatusRow(title = "备用 DNS", value = dns.fallback.joinToString(", "))
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = Dimens.SmallSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun StatusRow(
    title: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = Dimens.SmallSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor
        )
    }
}

@Composable
private fun ActionRow(
    title: String,
    enabled: Boolean,
    busy: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.SmallSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = BabyBluePalette.Blue500
            )
        } else {
            TextButton(onClick = onClick, enabled = enabled) { Text("执行") }
        }
    }
}

private fun splitTunnelLabel(state: SettingsUiState): String = when (state.splitMode) {
    SplitTunnelMode.Only -> "仅代理 ${state.splitApps.size} 个应用"
    SplitTunnelMode.Bypass -> "绕过 ${state.splitApps.size} 个应用"
    else -> "全部应用"
}

private fun kernelStateLabel(state: VpnState): String = when (state) {
    VpnState.Connected -> "运行中"
    VpnState.Starting -> "启动中"
    VpnState.Stopping -> "停止中"
    VpnState.Failed -> "启动失败"
    VpnState.Stopped -> "已停止"
}
