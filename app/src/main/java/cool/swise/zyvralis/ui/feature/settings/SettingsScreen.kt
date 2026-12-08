@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cool.swise.zyvralis.ui.feature.settings

import cool.swise.zyvralis.BuildConfig
import cool.swise.zyvralis.design.theme.NativeTokens
import cool.swise.zyvralis.i18n.t

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.net.Uri as AndroidUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import cool.swise.zyvralis.common.SplitTunnelMode
import cool.swise.zyvralis.common.TunStack
import cool.swise.zyvralis.i18n.AppLanguage
import cool.swise.zyvralis.data.repository.GeoDatabase
import cool.swise.zyvralis.data.repository.MetaField
import cool.swise.zyvralis.data.repository.MetaFieldKind
import cool.swise.zyvralis.data.repository.MetaFields
import cool.swise.zyvralis.data.repository.MetaGroup
import cool.swise.zyvralis.data.repository.UpdateInfo
import cool.swise.zyvralis.data.settings.ThemeMode
import cool.swise.zyvralis.design.component.AdaptiveTwoColumn
import cool.swise.zyvralis.design.component.GlassCard
import cool.swise.zyvralis.design.component.ScreenScaffold
import cool.swise.zyvralis.design.component.SectionCard
import cool.swise.zyvralis.design.component.NativeFilterChip
import cool.swise.zyvralis.design.theme.snackbarAboveFloatingBar
import cool.swise.zyvralis.design.theme.fluidClickable
import cool.swise.zyvralis.service.VpnState

/** Secondary pages of the settings hub. */
enum class SettingsSection(val key: String, val title: String) {
    Appearance("appearance", "外观与语言"),
    Network("network", "启动与网络"),
    Subscriptions("subscriptions", "订阅"),
    Kernel("kernel", "内核"),
    Advanced("advanced", "高级"),
    Override("override", "Meta 特性");

    companion object {
        fun fromKey(key: String?): SettingsSection? = entries.firstOrNull { it.key == key }
    }
}

private val ThemeOptions = listOf(
    ThemeMode.System to "跟随系统",
    ThemeMode.Light to "浅色",
    ThemeMode.Dark to "深色"
)

private val LanguageOptions = listOf(
    AppLanguage.System.tag to "跟随系统",
    AppLanguage.Chinese.tag to "简体中文",
    AppLanguage.ChineseTraditional.tag to "繁體中文",
    AppLanguage.English.tag to "English"
)

private val TunStackOptions = listOf(
    TunStack.System to "系统",
    TunStack.Gvisor to "gVisor",
    TunStack.Mixed to "混合"
)

private val MtuOptions = listOf(1280, 1500, 9000)
private val UdpTimeoutOptions = listOf(0, 60, 120, 300)

private val UpdateIntervalOptions = listOf(0, 3, 6, 12, 24)

private val ModeOptions = listOf(
    "rule" to "规则",
    "global" to "全局",
    "direct" to "直连"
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
    section: SettingsSection?,
    onOpenSection: (SettingsSection) -> Unit,
    onBack: () -> Unit,
    onThemeChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onAutoStartChange: (Boolean) -> Unit,
    onAllowLanChange: (Boolean) -> Unit,
    onIpv6Change: (Boolean) -> Unit,
    onBypassPrivateChange: (Boolean) -> Unit,
    onDnsHijackChange: (Boolean) -> Unit,
    onAllowBypassChange: (Boolean) -> Unit,
    onTunStackChange: (String) -> Unit,
    onTunMtuChange: (Int) -> Unit,
    onTunUdpTimeoutChange: (Int) -> Unit,
    onControllerPortChange: (Int) -> Unit,
    onMixedPortChange: (Int) -> Unit,
    onControllerLanAccessChange: (Boolean) -> Unit,
    onRegenerateControllerSecret: () -> Unit,
    onUpdateIntervalChange: (Int) -> Unit,
    onSubscriptionUserAgentChange: (String) -> Unit,
    onSystemProxyChange: (Boolean) -> Unit,
    onDynamicNotificationChange: (Boolean) -> Unit,
    onLogLevelChange: (String) -> Unit,
    onModeChange: (String) -> Unit,
    onSplitTunnelClick: () -> Unit,
    onRestartKernel: () -> Unit,
    onUpdateGeo: () -> Unit,
    onFlushFakeIp: () -> Unit,
    onFlushDns: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onNavigateRules: () -> Unit,
    onNavigateLogs: () -> Unit,
    onSaveMeta: (Map<String, String>, Map<String, String>) -> Unit,
    onGenerateAgeKey: (Boolean) -> Unit,
    onSaveAgeSecretKey: (String) -> Unit,
    onSaveControllerTlsPort: (Int) -> Unit,
    onImportControllerTls: (Uri, Boolean) -> Unit,
    onImportGeo: (Uri, GeoDatabase) -> Unit,
    onRefreshEnvironment: () -> Unit,
    onCheckUpdate: () -> Unit,
    onDismissUpdate: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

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
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.snackbarAboveFloatingBar()) }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        if (section == null) {
            SettingsHub(
                state = state,
                onOpenSection = onOpenSection,
                modifier = contentModifier
            )
        } else {
            SettingsDetail(
                section = section,
                state = state,
                onBack = onBack,
                onOpenSection = onOpenSection,
                onThemeChange = onThemeChange,
                onLanguageChange = onLanguageChange,
                onAutoStartChange = onAutoStartChange,
                onAllowLanChange = onAllowLanChange,
                onIpv6Change = onIpv6Change,
                onBypassPrivateChange = onBypassPrivateChange,
                onDnsHijackChange = onDnsHijackChange,
                onAllowBypassChange = onAllowBypassChange,
                onTunStackChange = onTunStackChange,
                onTunMtuChange = onTunMtuChange,
                onTunUdpTimeoutChange = onTunUdpTimeoutChange,
                onControllerPortChange = onControllerPortChange,
                onMixedPortChange = onMixedPortChange,
                onControllerLanAccessChange = onControllerLanAccessChange,
                onRegenerateControllerSecret = onRegenerateControllerSecret,
                onUpdateIntervalChange = onUpdateIntervalChange,
                onSubscriptionUserAgentChange = onSubscriptionUserAgentChange,
                onSystemProxyChange = onSystemProxyChange,
                onDynamicNotificationChange = onDynamicNotificationChange,
                onLogLevelChange = onLogLevelChange,
                onModeChange = onModeChange,
                onSplitTunnelClick = onSplitTunnelClick,
                onRestartKernel = onRestartKernel,
                onUpdateGeo = onUpdateGeo,
                onFlushFakeIp = onFlushFakeIp,
                onFlushDns = onFlushDns,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onNavigateRules = onNavigateRules,
                onNavigateLogs = onNavigateLogs,
                onSaveMeta = onSaveMeta,
                onGenerateAgeKey = onGenerateAgeKey,
                onSaveAgeSecretKey = onSaveAgeSecretKey,
                onSaveControllerTlsPort = onSaveControllerTlsPort,
                onImportControllerTls = onImportControllerTls,
                onImportGeo = onImportGeo,
                onCheckUpdate = onCheckUpdate,
                modifier = contentModifier
            )
        }
    }

    UpdateDialog(
        update = state.update,
        error = state.updateError,
        onDismiss = onDismissUpdate
    )
}

@Composable
private fun SettingsHub(
    state: SettingsUiState,
    onOpenSection: (SettingsSection) -> Unit,
    modifier: Modifier
) {
    val entries = listOf(
        HubEntry(
            section = SettingsSection.Appearance,
            summary = "${t(themeLabel(state.themeMode))} · ${t(languageLabel(state.language))}"
        ),
        HubEntry(
            section = SettingsSection.Network,
            summary = t("开机自启、VPN、DNS 与应用分流")
        ),
        HubEntry(
            section = SettingsSection.Subscriptions,
            summary = if (state.updateIntervalHours == 0) {
                t("自动更新已关闭")
            } else {
                t("每 %d 小时自动更新", state.updateIntervalHours)
            }
        ),
        HubEntry(
            section = SettingsSection.Kernel,
            summary = state.kernelVersion.ifEmpty { t("未运行") }
        ),
        HubEntry(
            section = SettingsSection.Advanced,
            summary = t("规则、Geo 数据、缓存与备份")
        ),
        HubEntry(
            section = SettingsSection.Override,
            summary = t("端口、嗅探、DNS 与内核开关")
        )
    )

    ScreenScaffold(title = t("设置"), modifier = modifier) {
        AdaptiveTwoColumn(
            left = {
                SectionCard(title = t("外观")) {
                    HubEntries(listOf(entries[0]), onOpenSection)
                }
                SectionCard(title = t("连接")) {
                    HubEntries(listOf(entries[1]), onOpenSection)
                }
            },
            right = {
                SectionCard(title = t("订阅")) {
                    HubEntries(listOf(entries[2]), onOpenSection)
                }
                SectionCard(title = t("内核与工具")) {
                    HubEntries(entries.subList(3, 6), onOpenSection)
                }
            }
        )
        Spacer(Modifier.height(NativeTokens.Space.panelGap))
    }
}

private data class HubEntry(val section: SettingsSection, val summary: String)

@Composable
private fun HubEntries(
    entries: List<HubEntry>,
    onOpenSection: (SettingsSection) -> Unit
) {
    entries.forEachIndexed { index, entry ->
        if (index > 0) DividerRow()
        HubRow(
            title = t(entry.section.title),
            summary = entry.summary,
            onClick = { onOpenSection(entry.section) }
        )
    }
}

@Composable
private fun SettingsDetail(
    section: SettingsSection,
    state: SettingsUiState,
    onBack: () -> Unit,
    onOpenSection: (SettingsSection) -> Unit,
    onThemeChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onAutoStartChange: (Boolean) -> Unit,
    onAllowLanChange: (Boolean) -> Unit,
    onIpv6Change: (Boolean) -> Unit,
    onBypassPrivateChange: (Boolean) -> Unit,
    onDnsHijackChange: (Boolean) -> Unit,
    onAllowBypassChange: (Boolean) -> Unit,
    onTunStackChange: (String) -> Unit,
    onTunMtuChange: (Int) -> Unit,
    onTunUdpTimeoutChange: (Int) -> Unit,
    onControllerPortChange: (Int) -> Unit,
    onMixedPortChange: (Int) -> Unit,
    onControllerLanAccessChange: (Boolean) -> Unit,
    onRegenerateControllerSecret: () -> Unit,
    onUpdateIntervalChange: (Int) -> Unit,
    onSubscriptionUserAgentChange: (String) -> Unit,
    onSystemProxyChange: (Boolean) -> Unit,
    onDynamicNotificationChange: (Boolean) -> Unit,
    onLogLevelChange: (String) -> Unit,
    onModeChange: (String) -> Unit,
    onSplitTunnelClick: () -> Unit,
    onRestartKernel: () -> Unit,
    onUpdateGeo: () -> Unit,
    onFlushFakeIp: () -> Unit,
    onFlushDns: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onNavigateRules: () -> Unit,
    onNavigateLogs: () -> Unit,
    onSaveMeta: (Map<String, String>, Map<String, String>) -> Unit,
    onGenerateAgeKey: (Boolean) -> Unit,
    onSaveAgeSecretKey: (String) -> Unit,
    onSaveControllerTlsPort: (Int) -> Unit,
    onImportControllerTls: (Uri, Boolean) -> Unit,
    onImportGeo: (Uri, GeoDatabase) -> Unit,
    onCheckUpdate: () -> Unit,
    modifier: Modifier
) {
    val savedMeta = state.metaValues ?: emptyMap()
    var metaDraft by rememberSaveable(
        state.metaValues,
        state.overrideRevision,
        stateSaver = MetaDraftSaver
    ) {
        mutableStateOf(savedMeta)
    }
    val metaDirty = section == SettingsSection.Override && metaDraft != savedMeta

    ScreenScaffold(
        title = t(section.title),
        modifier = modifier,
        actions = {
            if (metaDirty) {
                TextButton(
                    onClick = { onSaveMeta(metaDraft, savedMeta) },
                    enabled = state.profileId != null && !state.busy
                ) {
                    Text(t("保存"))
                }
            }
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = t("返回"),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    ) {
        when (section) {
            SettingsSection.Appearance -> AppearanceSection(
                state = state,
                onThemeChange = onThemeChange,
                onLanguageChange = onLanguageChange,
                onDynamicNotificationChange = onDynamicNotificationChange
            )
            SettingsSection.Network -> NetworkSection(
                state = state,
                onAutoStartChange = onAutoStartChange,
                onAllowLanChange = onAllowLanChange,
                onIpv6Change = onIpv6Change,
                onBypassPrivateChange = onBypassPrivateChange,
                onDnsHijackChange = onDnsHijackChange,
                onAllowBypassChange = onAllowBypassChange,
                onTunStackChange = onTunStackChange,
                onTunMtuChange = onTunMtuChange,
                onTunUdpTimeoutChange = onTunUdpTimeoutChange,
                onControllerPortChange = onControllerPortChange,
                onMixedPortChange = onMixedPortChange,
                onControllerLanAccessChange = onControllerLanAccessChange,
                onRegenerateControllerSecret = onRegenerateControllerSecret,
                onSystemProxyChange = onSystemProxyChange,
                onSplitTunnelClick = onSplitTunnelClick
            )
            SettingsSection.Subscriptions -> SubscriptionSection(
                state = state,
                onUpdateIntervalChange = onUpdateIntervalChange,
                onUserAgentChange = onSubscriptionUserAgentChange,
            )
            SettingsSection.Override -> MetaSection(
                state = state,
                draft = metaDraft,
                onDraftChange = { metaDraft = it },
                onGenerateAgeKey = onGenerateAgeKey,
                onSaveAgeSecretKey = onSaveAgeSecretKey,
                onSaveControllerTlsPort = onSaveControllerTlsPort,
                onImportControllerTls = onImportControllerTls
            )
            SettingsSection.Kernel -> KernelSection(
                state = state,
                onLogLevelChange = onLogLevelChange,
                onModeChange = onModeChange,
                onRestartKernel = onRestartKernel,
                onCheckUpdate = onCheckUpdate
            )
            SettingsSection.Advanced -> AdvancedSection(
                state = state,
                onNavigateRules = onNavigateRules,
                onNavigateLogs = onNavigateLogs,
                onUpdateGeo = onUpdateGeo,
                onFlushFakeIp = onFlushFakeIp,
                onFlushDns = onFlushDns,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onImportGeo = onImportGeo
            )
        }
        Spacer(Modifier.height(NativeTokens.Space.panelGap))
    }
}

@Composable
private fun AppearanceSection(
    state: SettingsUiState,
    onThemeChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onDynamicNotificationChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    SectionCard(title = t("主题")) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ThemeOptions.forEach { (value, label) ->
                NativeFilterChip(
                    selected = state.themeMode == value,
                    onClick = { onThemeChange(value) },
                    label = t(label)
                )
            }
        }
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))

    SectionCard(title = t("语言")) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LanguageOptions.forEach { (value, label) ->
                NativeFilterChip(
                    selected = state.language == value,
                    onClick = { onLanguageChange(value) },
                    label = t(label)
                )
            }
        }
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))

    SectionCard(title = t("通知")) {
        SwitchRow(
            title = t("动态通知"),
            subtitle = t("在通知中显示本次会话的上下行总量；下次连接生效"),
            checked = state.dynamicNotification,
            onChange = onDynamicNotificationChange
        )
        StatusRow(
            title = t("通知"),
            value = if (state.notificationsGranted) t("已授权") else t("未授权"),
            valueColor = if (state.notificationsGranted) {
                MaterialTheme.colorScheme.primary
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

    Spacer(Modifier.height(NativeTokens.Space.panelGap))
}

@Composable
private fun NetworkSection(
    state: SettingsUiState,
    onAutoStartChange: (Boolean) -> Unit,
    onAllowLanChange: (Boolean) -> Unit,
    onIpv6Change: (Boolean) -> Unit,
    onBypassPrivateChange: (Boolean) -> Unit,
    onDnsHijackChange: (Boolean) -> Unit,
    onAllowBypassChange: (Boolean) -> Unit,
    onTunStackChange: (String) -> Unit,
    onTunMtuChange: (Int) -> Unit,
    onTunUdpTimeoutChange: (Int) -> Unit,
    onControllerPortChange: (Int) -> Unit,
    onMixedPortChange: (Int) -> Unit,
    onControllerLanAccessChange: (Boolean) -> Unit,
    onRegenerateControllerSecret: () -> Unit,
    onSystemProxyChange: (Boolean) -> Unit,
    onSplitTunnelClick: () -> Unit
) {
    val context = LocalContext.current
    var confirmControllerLan by remember { mutableStateOf(false) }

    SectionCard(title = t("启动设置")) {
        SwitchRow(
            title = t("开机自动连接"),
            subtitle = if (state.vpnPermissionPending) {
                t("尚未授予 VPN 权限，开机后不会连接")
            } else {
                t("设备启动后自动恢复上次的配置")
            },
            checked = state.autoStart,
            onChange = onAutoStartChange
        )
        SwitchRow(
            title = t("允许局域网连接"),
            subtitle = t("允许同一网络内的设备使用本机代理端口"),
            checked = state.allowLan,
            onChange = onAllowLanChange
        )
        SwitchRow(
            title = t("系统代理"),
            subtitle = t("把核心的 HTTP 代理写入 VPN 的系统代理设置；下次连接生效"),
            checked = state.systemProxy,
            onChange = onSystemProxyChange
        )
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))

    SectionCard(title = t("隧道")) {
        SwitchRow(
            title = t("启用 IPv6"),
            subtitle = t("为 TUN 分配 IPv6 地址并接管 IPv6 流量；地址变更在下次连接时生效"),
            checked = state.ipv6,
            onChange = onIpv6Change
        )
        SwitchRow(
            title = t("旁路私有网络"),
            subtitle = t("局域网、回环与链路本地地址不经过 VPN"),
            checked = state.bypassPrivateNetwork,
            onChange = onBypassPrivateChange
        )
        SwitchRow(
            title = t("DNS 劫持"),
            subtitle = t("把发往任意服务器的 DNS 查询重定向到本地内核；关闭后仅虚拟 DNS 地址生效"),
            checked = state.dnsHijacking,
            onChange = onDnsHijackChange
        )
        SwitchRow(
            title = t("允许绕过 VPN"),
            subtitle = t("允许其他应用不使用 VPN 直接联网"),
            checked = state.allowBypass,
            onChange = onAllowBypassChange
        )
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        Text(
            text = t("TUN 栈"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TunStackOptions.forEach { (value, label) ->
                NativeFilterChip(
                    selected = state.tunStack == value,
                    onClick = { onTunStackChange(value) },
                    label = t(label)
                )
            }
        }
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        Text(
            text = t("MTU"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MtuOptions.forEach { mtu ->
                NativeFilterChip(
                    selected = state.tunMtu == mtu,
                    onClick = { onTunMtuChange(mtu) },
                    label = mtu.toString()
                )
            }
        }
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        Text(
            text = t("UDP 超时"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UdpTimeoutOptions.forEach { seconds ->
                NativeFilterChip(
                    selected = state.tunUdpTimeout == seconds,
                    onClick = { onTunUdpTimeoutChange(seconds) },
                    label = if (seconds == 0) t("默认") else t("%d 秒", seconds)
                )
            }
        }
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        Text(
            text = t("旁路私有网络、DNS 劫持、允许绕过 VPN、TUN 栈、MTU、UDP 超时与 IPv6 在下次连接时生效。"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))

    var controllerPortText by remember(state.controllerPort) {
        mutableStateOf(state.controllerPort.toString())
    }
    var mixedPortText by remember(state.mixedPort) {
        mutableStateOf(if (state.mixedPort == 0) "" else state.mixedPort.toString())
    }
    val clipboard = context.getSystemService(ClipboardManager::class.java)

    SectionCard(title = t("控制器与端口")) {
        Text(
            text = t("控制器地址"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "127.0.0.1:${state.controllerPort}",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    clipboard?.setPrimaryClip(
                        ClipData.newPlainText(t("控制器密钥"), state.controllerSecret)
                    )
                }
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = t("复制控制器密钥"),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        Text(
            text = "${t("控制器密钥")} ${state.controllerSecret.ifEmpty { "—" }}",
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        OutlinedTextField(
            value = controllerPortText,
            onValueChange = { value -> controllerPortText = value.filter { it.isDigit() }.take(5) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(t("控制器端口")) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        Button(
            onClick = { controllerPortText.toIntOrNull()?.let(onControllerPortChange) },
            modifier = Modifier.fillMaxWidth(),
            enabled = controllerPortText.toIntOrNull()?.let { it in 1024..65535 } == true &&
                controllerPortText.toIntOrNull() != state.controllerPort
        ) { Text(t("保存控制器端口")) }

        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        OutlinedTextField(
            value = mixedPortText,
            onValueChange = { value -> mixedPortText = value.filter { it.isDigit() }.take(5) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(t("混合端口（留空使用配置）")) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        Button(
            onClick = { onMixedPortChange(mixedPortText.toIntOrNull() ?: 0) },
            modifier = Modifier.fillMaxWidth(),
            enabled = (mixedPortText.toIntOrNull()?.let { it in 1024..65535 } ?: true) &&
                (mixedPortText.toIntOrNull() ?: 0) != state.mixedPort
        ) { Text(t("保存混合端口")) }

        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        SwitchRow(
            title = t("允许局域网访问控制器"),
            subtitle = t("控制器将绑定 0.0.0.0，请依赖密钥限制访问；下次连接生效"),
            checked = state.controllerLanAccess,
            onChange = { enabled ->
                if (enabled && !state.controllerLanAccess) {
                    confirmControllerLan = true
                } else {
                    onControllerLanAccessChange(false)
                }
            }
        )
        if (state.controllerLanAccess) {
            Text(
                text = t("局域网设备使用本机的局域网 IP 与该端口访问。"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onRegenerateControllerSecret) {
            Text(t("重置控制器密钥"))
        }
        Text(
            text = t("端口、密钥与绑定地址的修改在下次连接时生效。"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))

    SectionCard(title = t("分流与权限")) {
        StatusRow(
            title = t("应用分流"),
            value = splitTunnelLabel(state),
            onClick = onSplitTunnelClick
        )
        Text(
            text = t("应用分流在下次连接时生效。"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        StatusRow(
            title = t("VPN 授权"),
            value = if (state.vpnPermissionPending) t("未授权") else t("已授权"),
            valueColor = if (state.vpnPermissionPending) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            }
        )
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))

    if (confirmControllerLan) {
        AlertDialog(
            onDismissRequest = { confirmControllerLan = false },
            title = { Text(t("允许局域网访问控制器？")) },
            text = {
                Text(
                    t("控制器使用明文 HTTP，密钥可被读取。请仅在可信网络开启，并在用完后关闭。")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onControllerLanAccessChange(true)
                        confirmControllerLan = false
                    }
                ) { Text(t("开启")) }
            },
            dismissButton = {
                TextButton(onClick = { confirmControllerLan = false }) { Text(t("取消")) }
            }
        )
    }
}

@Composable
private fun SubscriptionSection(
    state: SettingsUiState,
    onUpdateIntervalChange: (Int) -> Unit,
    onUserAgentChange: (String) -> Unit
) {
    var userAgent by remember(state.subscriptionUserAgent) {
        mutableStateOf(state.subscriptionUserAgent)
    }

    SectionCard(title = t("自动更新")) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UpdateIntervalOptions.forEach { hours ->
                NativeFilterChip(
                    selected = state.updateIntervalHours == hours,
                    onClick = {
                        if (state.updateIntervalHours != hours) {
                            onUpdateIntervalChange(hours)
                        }
                    },
                    label = if (hours == 0) t("关闭") else t("每 %d 小时", hours)
                )
            }
        }
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        Text(
            text = t("作为未单独设置的订阅的默认周期；失败时保留原配置。"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(NativeTokens.Space.panelGap))
        OutlinedTextField(
            value = userAgent,
            onValueChange = { userAgent = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(t("订阅 User-Agent")) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        Button(
            onClick = { onUserAgentChange(userAgent.trim()) },
            modifier = Modifier.fillMaxWidth(),
            enabled = userAgent.trim() != state.subscriptionUserAgent && !state.busy
        ) {
            Text(t("保存 User-Agent"))
        }
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        Text(
            text = t("下载订阅时随请求发送；留空使用 Zyvralis 内置标识。"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private const val META_AGE_PANEL = "age"
private const val META_TLS_PANEL = "tls"

/** Keeps an unsaved Meta draft across an Activity recreation. */
private val MetaDraftSaver = listSaver<Map<String, String>, String>(
    save = { draft -> draft.flatMap { (id, value) -> listOf(id, value) } },
    restore = { saved -> saved.chunked(2).associate { it[0] to it[1] } }
)

/** Fields that belong on the controller TLS card instead of the ports group. */
private val ControllerCorsIds = setOf("cors-origins", "cors-private")

private data class MetaSubGroup(val title: String, val ids: List<String>)

/** Large groups are split so expanding one keeps the page near a single screen. */
private val MetaSubGroups: Map<String, List<MetaSubGroup>> = mapOf(
    "流量嗅探" to listOf(
        MetaSubGroup(
            "开关",
            listOf("sniffer-enable", "sniffer-override", "force-dns-mapping", "parse-pure-ip")
        ),
        MetaSubGroup(
            "端口与覆盖",
            listOf(
                "sniff-http-ports", "sniff-http-override",
                "sniff-tls-ports", "sniff-tls-override",
                "sniff-quic-ports", "sniff-quic-override"
            )
        ),
        MetaSubGroup(
            "过滤",
            listOf("force-domain", "skip-domain", "skip-src-address", "skip-dst-address")
        )
    ),
    "DNS" to listOf(
        MetaSubGroup(
            "基础",
            listOf("dns-enable", "dns-mode", "nameserver", "fallback", "default-nameserver")
        ),
        MetaSubGroup(
            "解析",
            listOf(
                "dns-ipv6", "dns-ipv6-timeout", "dns-respect-rules", "dns-prefer-h3",
                "dns-use-hosts", "dns-use-system-hosts", "dns-append-system", "dns-listen"
            )
        ),
        MetaSubGroup("FakeIP", listOf("fake-ip-range", "fake-ip-filter", "fake-ip-filter-mode")),
        MetaSubGroup(
            "Fallback 与策略",
            listOf(
                "fallback-geoip", "fallback-geoip-code", "fallback-domain",
                "fallback-ipcidr", "nameserver-policy"
            )
        )
    )
)

@Composable
private fun MetaSection(
    state: SettingsUiState,
    draft: Map<String, String>,
    onDraftChange: (Map<String, String>) -> Unit,
    onGenerateAgeKey: (Boolean) -> Unit,
    onSaveAgeSecretKey: (String) -> Unit,
    onSaveControllerTlsPort: (Int) -> Unit,
    onImportControllerTls: (Uri, Boolean) -> Unit
) {
    var expandedPanel by rememberSaveable { mutableStateOf("连接优化") }
    var editingFieldId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingField = editingFieldId?.let { id -> MetaFields.all.firstOrNull { it.id == id } }
    // Collapsing a card removes its content from composition, so the two forms
    // with their own text state keep it here and survive a collapse.
    var ageSecretText by rememberSaveable(state.ageSecretKey) {
        mutableStateOf(state.ageSecretKey)
    }
    var tlsPortText by rememberSaveable(state.controllerTlsPort) {
        mutableStateOf(if (state.controllerTlsPort == 0) "" else state.controllerTlsPort.toString())
    }
    var editingText by rememberSaveable(editingFieldId) {
        mutableStateOf(editingFieldId?.let { id -> draft[id].orEmpty() }.orEmpty())
    }

    MetaFieldTextDialog(
        field = editingField,
        value = editingText,
        onValueChange = { editingText = it },
        onDismiss = { editingFieldId = null },
        onConfirm = {
            editingFieldId?.let { id -> onDraftChange(draft + (id to editingText)) }
            editingFieldId = null
        }
    )

    MetaFields.groups.forEach { group ->
        MetaCollapsibleCard(
            title = t(group.title),
            summary = metaGroupSummary(group, draft),
            expanded = expandedPanel == group.title,
            onToggle = {
                expandedPanel = if (expandedPanel == group.title) "" else group.title
            }
        ) {
            MetaGroupBody(
                group = group,
                draft = draft,
                onDraftChange = onDraftChange,
                onEditLong = { field -> editingFieldId = field.id }
            )
        }
        Spacer(Modifier.height(NativeTokens.Space.panelGap))
    }

    MetaCollapsibleCard(
        title = t("Age 密钥"),
        summary = if (state.ageSecretKey.isBlank()) t("未设置") else t("已保存"),
        expanded = expandedPanel == META_AGE_PANEL,
        onToggle = {
            expandedPanel = if (expandedPanel == META_AGE_PANEL) "" else META_AGE_PANEL
        }
    ) {
        AgeKeyContent(
            state = state,
            secret = ageSecretText,
            onSecretChange = { ageSecretText = it },
            onGenerate = onGenerateAgeKey,
            onSave = onSaveAgeSecretKey
        )
    }
    Spacer(Modifier.height(NativeTokens.Space.panelGap))

    MetaCollapsibleCard(
        title = t("控制器 TLS"),
        summary = controllerTlsSummary(state),
        expanded = expandedPanel == META_TLS_PANEL,
        onToggle = {
            expandedPanel = if (expandedPanel == META_TLS_PANEL) "" else META_TLS_PANEL
        }
    ) {
        ControllerTlsContent(
            state = state,
            draft = draft,
            portText = tlsPortText,
            onPortTextChange = { tlsPortText = it },
            onDraftChange = onDraftChange,
            onSavePort = onSaveControllerTlsPort,
            onImport = onImportControllerTls,
            onEditLong = { field -> editingFieldId = field.id }
        )
    }
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    Text(
        text = t("保存到当前配置的覆写文件，订阅更新不会覆盖；只写入本次改动的字段。"),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    Text(
        text = t(
            "在配置页的 YAML 覆写中，可用 prepend-rules、append-rules、prepend-proxies、append-proxies、prepend-proxy-groups、append-proxy-groups 增补列表。"
        ),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun MetaCollapsibleCard(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fluidClickable(onClick = onToggle)
                    .padding(NativeTokens.Space.panelPad),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (summary.isNotBlank()) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) {
                        Icons.Filled.KeyboardArrowUp
                    } else {
                        Icons.Filled.KeyboardArrowDown
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                Column(
                    modifier = Modifier.padding(
                        start = NativeTokens.Space.panelPad,
                        end = NativeTokens.Space.panelPad,
                        bottom = NativeTokens.Space.panelPad
                    )
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun MetaGroupBody(
    group: MetaGroup,
    draft: Map<String, String>,
    onDraftChange: (Map<String, String>) -> Unit,
    onEditLong: (MetaField) -> Unit
) {
    val fieldById = remember { MetaFields.all.associateBy { it.id } }
    val subGroups = MetaSubGroups[group.title]
    if (subGroups == null) {
        MetaFieldList(
            fields = group.fields.filterNot { it.id in ControllerCorsIds },
            draft = draft,
            onDraftChange = onDraftChange,
            onEditLong = onEditLong
        )
        return
    }

    var expandedSub by rememberSaveable(group.title) {
        mutableStateOf(subGroups.firstOrNull()?.title.orEmpty())
    }
    subGroups.forEachIndexed { index, subGroup ->
        val fields = subGroup.ids.mapNotNull { fieldById[it] }
        if (fields.isEmpty()) return@forEachIndexed
        if (index > 0) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
        MetaSubGroupHeader(
            title = subGroup.title,
            summary = metaSubGroupSummary(fields, draft),
            expanded = expandedSub == subGroup.title,
            onToggle = {
                expandedSub = if (expandedSub == subGroup.title) "" else subGroup.title
            }
        )
        if (expandedSub == subGroup.title) {
            Spacer(Modifier.height(NativeTokens.Space.inlineGap))
            MetaFieldList(fields, draft, onDraftChange, onEditLong)
            Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        }
    }
}

@Composable
private fun MetaSubGroupHeader(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fluidClickable(onClick = onToggle)
            .padding(vertical = NativeTokens.Space.relatedGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = t(title),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = if (expanded) {
                Icons.Filled.KeyboardArrowUp
            } else {
                Icons.Filled.KeyboardArrowDown
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun MetaFieldList(
    fields: List<MetaField>,
    draft: Map<String, String>,
    onDraftChange: (Map<String, String>) -> Unit,
    onEditLong: (MetaField) -> Unit
) {
    fields.forEachIndexed { index, field ->
        if (index > 0) Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        MetaFieldRow(
            field = field,
            value = draft[field.id].orEmpty(),
            onChange = { value -> onDraftChange(draft + (field.id to value)) },
            onEdit = { onEditLong(field) }
        )
    }
}

private fun metaGroupSummary(group: MetaGroup, draft: Map<String, String>): String =
    when (group.title) {
        "连接优化" -> listOf(
            "unified-delay" to "统一延迟",
            "tcp-concurrent" to "TCP 并发"
        ).filter { draft[it.first] == "true" }
            .map { t(it.second) }
            .joinToString(" · ")
            .ifEmpty { t("默认") }
        "流量嗅探" -> {
            val on = if (draft["sniffer-enable"] == "true") t("已开启") else t("已关闭")
            val ports = listOf("sniff-http-ports", "sniff-tls-ports", "sniff-quic-ports")
                .count { !draft[it].isNullOrBlank() }
            if (ports > 0) "$on · ${t("%d 个协议", ports)}" else on
        }
        "端口与入站" -> listOf(
            "http-port" to "HTTP",
            "socks-port" to "SOCKS",
            "redir-port" to "Redirect",
            "tproxy-port" to "TProxy"
        ).mapNotNull { (id, label) ->
            draft[id]?.takeIf { it.isNotBlank() }?.let { "$label $it" }
        }.joinToString(" · ").ifEmpty { t("未设置") }
        "DNS" -> {
            val mode = draft["dns-mode"].orEmpty().ifBlank { "—" }
            val servers = draft["nameserver"].orEmpty().lines().count { it.isNotBlank() }
            "$mode · ${t("主 DNS %d 条", servers)}"
        }
        "Hosts" -> t("%d 行", draft["hosts"].orEmpty().lines().count { it.isNotBlank() })
        else -> ""
    }

private fun metaSubGroupSummary(fields: List<MetaField>, draft: Map<String, String>): String {
    val configured = fields.count { field ->
        when (field.kind) {
            MetaFieldKind.Bool -> draft[field.id] == "true"
            else -> !draft[field.id].isNullOrBlank()
        }
    }
    return t("已设置 %d 项", configured)
}

private fun controllerTlsSummary(state: SettingsUiState): String {
    val port = if (state.controllerTlsPort != 0) "TLS ${state.controllerTlsPort}" else t("未启用")
    val certificate = when {
        !state.controllerTlsCertificate || !state.controllerTlsPrivateKey -> t("证书未导入")
        state.controllerTlsValid -> t("证书匹配")
        else -> t("证书不匹配")
    }
    return "$port · $certificate"
}

@Composable
private fun MetaFieldRow(
    field: MetaField,
    value: String,
    onChange: (String) -> Unit,
    onEdit: () -> Unit
) {
    when (field.kind) {
        MetaFieldKind.Bool -> SwitchRow(
            title = t(field.label),
            subtitle = t(field.hint),
            checked = value == "true",
            onChange = { onChange(it.toString()) }
        )
        MetaFieldKind.TriState, MetaFieldKind.Choice -> {
            Text(
                text = t(field.label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (field.hint.isNotBlank()) {
                Text(
                    text = t(field.hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                field.options.forEach { (option, label) ->
                    NativeFilterChip(
                        selected = value == option,
                        onClick = { onChange(option) },
                        label = t(label)
                    )
                }
            }
        }
        MetaFieldKind.Number -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t(field.label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (field.hint.isNotBlank()) {
                        Text(
                            text = t(field.hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.size(NativeTokens.Space.inlineGap))
                OutlinedTextField(
                    value = value,
                    onValueChange = { text ->
                        onChange(text.filter { it.isDigit() }.take(5))
                    },
                    modifier = Modifier.width(116.dp),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        }
        MetaFieldKind.Text -> {
            Text(
                text = t(field.label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )
            if (field.hint.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = t(field.hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        MetaFieldKind.Lines, MetaFieldKind.Hosts, MetaFieldKind.Policy -> {
            val lines = value.lines().count { it.isNotBlank() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fluidClickable(onClick = onEdit)
                    .padding(vertical = NativeTokens.Space.rowPad),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t(field.label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (lines == 0) t("未设置") else t("%d 行", lines),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (field.hint.isNotBlank()) {
                        Text(
                            text = t(field.hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.size(NativeTokens.Space.inlineGap))
                Text(
                    text = t("编辑"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun MetaFieldTextDialog(
    field: MetaField?,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    if (field == null) return
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(NativeTokens.Space.page)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = t(field.label),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss) { Text(t("取消")) }
                    TextButton(onClick = onConfirm) { Text(t("保存")) }
                }
                if (field.hint.isNotBlank()) {
                    Text(
                        text = t(field.hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(NativeTokens.Space.inlineGap))
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = MaterialTheme.shapes.medium
                )
            }
        }
    }
}

@Composable
private fun AgeKeyContent(
    state: SettingsUiState,
    secret: String,
    onSecretChange: (String) -> Unit,
    onGenerate: (Boolean) -> Unit,
    onSave: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    var viewedKey by remember { mutableStateOf<Pair<String, String>?>(null) }

    Text(
        text = t("用于解密 age 加密的配置与提供者；私钥只保存在本机。"),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    FilledTonalButton(
        onClick = { onGenerate(false) },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.filledTonalButtonColors()
    ) { Text(t("生成 X25519")) }
    Spacer(Modifier.height(4.dp))
    FilledTonalButton(
        onClick = { onGenerate(true) },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.filledTonalButtonColors()
    ) { Text(t("生成 MLKEM768-X25519")) }
    state.ageKeyPair?.let { pair ->
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        AgeKeyRow(t("私钥"), pair.secretKey, clipboard) {
            viewedKey = t("私钥") to pair.secretKey
        }
        AgeKeyRow(t("公钥"), pair.publicKey, clipboard) {
            viewedKey = t("公钥") to pair.publicKey
        }
    }
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    OutlinedTextField(
        value = secret,
        onValueChange = onSecretChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(t("age-secret-key")) },
        minLines = 2,
        shape = MaterialTheme.shapes.medium
    )
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    Button(
        onClick = { onSave(secret) },
        modifier = Modifier.fillMaxWidth(),
        enabled = secret.trim() != state.ageSecretKey
    ) { Text(t("保存密钥")) }

    viewedKey?.let { (title, value) ->
        TextValueDialog(
            title = title,
            value = value,
            clipboard = clipboard,
            onDismiss = { viewedKey = null }
        )
    }
}

@Composable
private fun AgeKeyRow(
    title: String,
    value: String,
    clipboard: ClipboardManager?,
    onView: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onView) { Text(t("查看")) }
        IconButton(
            onClick = { clipboard?.setPrimaryClip(ClipData.newPlainText(title, value)) }
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = t("复制"),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** Shows a long value on one line that can be dragged sideways and selected. */
@Composable
private fun TextValueDialog(
    title: String,
    value: String,
    clipboard: ClipboardManager?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                SelectionContainer {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    clipboard?.setPrimaryClip(ClipData.newPlainText(title, value))
                    onDismiss()
                }
            ) { Text(t("复制")) }
            TextButton(onClick = onDismiss) { Text(t("关闭弹窗")) }
        }
    )
}

@Composable
private fun ControllerTlsContent(
    state: SettingsUiState,
    draft: Map<String, String>,
    portText: String,
    onPortTextChange: (String) -> Unit,
    onDraftChange: (Map<String, String>) -> Unit,
    onSavePort: (Int) -> Unit,
    onImport: (Uri, Boolean) -> Unit,
    onEditLong: (MetaField) -> Unit
) {
    val certPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { onImport(it, false) } }
    val keyPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { onImport(it, true) } }

    Text(
        text = t("在明文控制器之外额外监听一个 TLS 端口；证书和私钥保存在本机。"),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(4.dp))
    StatusRow(
        title = t("证书"),
        value = if (state.controllerTlsCertificate) t("已导入") else t("未导入"),
        valueColor = if (state.controllerTlsCertificate) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.error
        }
    )
    StatusRow(
        title = t("私钥"),
        value = if (state.controllerTlsPrivateKey) t("已导入") else t("未导入"),
        valueColor = if (state.controllerTlsPrivateKey) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.error
        }
    )
    if (state.controllerTlsCertificate && state.controllerTlsPrivateKey) {
        StatusRow(
            title = t("证书与私钥"),
            value = if (state.controllerTlsValid) t("匹配") else t("不匹配"),
            valueColor = if (state.controllerTlsValid) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            }
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap)) {
        FilledTonalButton(
            onClick = { certPicker.launch(arrayOf("*/*")) },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.filledTonalButtonColors()
        ) { Text(t("导入证书")) }
        FilledTonalButton(
            onClick = { keyPicker.launch(arrayOf("*/*")) },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.filledTonalButtonColors()
        ) { Text(t("导入私钥")) }
    }
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    OutlinedTextField(
        value = portText,
        onValueChange = { value -> onPortTextChange(value.filter { it.isDigit() }.take(5)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(t("TLS 端口（留空关闭）")) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    Button(
        onClick = { onSavePort(portText.toIntOrNull() ?: 0) },
        modifier = Modifier.fillMaxWidth(),
        enabled = (portText.isBlank() || portText.toIntOrNull()?.let { it in 1024..65535 } == true) &&
            (portText.toIntOrNull() ?: 0) != state.controllerTlsPort
    ) { Text(t("保存 TLS 端口")) }
    Spacer(Modifier.height(2.dp))
    Text(
        text = t("端口与证书在下次连接生效；明文控制器仍按现有设置监听。"),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    HorizontalDivider(
        modifier = Modifier.padding(vertical = NativeTokens.Space.inlineGap),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
    Text(
        text = t("控制器 CORS"),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    MetaFieldList(
        fields = ControllerCorsIds.mapNotNull { id -> MetaFields.all.firstOrNull { it.id == id } },
        draft = draft,
        onDraftChange = onDraftChange,
        onEditLong = onEditLong
    )
}

@Composable
private fun KernelSection(
    state: SettingsUiState,
    onLogLevelChange: (String) -> Unit,
    onModeChange: (String) -> Unit,
    onRestartKernel: () -> Unit,
    onCheckUpdate: () -> Unit
) {
    SectionCard(title = t("版本与状态")) {
        StatusRow(title = t("Zyvralis 版本"), value = BuildConfig.VERSION_NAME)
        StatusRow(
            title = t("检查更新"),
            value = if (state.updateChecking) t("检查中…") else t("检查"),
            valueColor = if (state.updateChecking) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.primary
            },
            onClick = if (state.updateChecking) null else onCheckUpdate
        )
        StatusRow(title = t("运行状态"), value = kernelStateLabel(state.kernelState))
        StatusRow(title = t("内核版本"), value = state.kernelVersion.ifEmpty { t("未运行") })
        StatusRow(title = t("当前配置"), value = state.profileName ?: t("未选择"))
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))

    SectionCard(title = t("运行模式")) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModeOptions.forEach { (value, label) ->
                NativeFilterChip(
                    selected = state.mode == value,
                    onClick = { if (state.mode != value) onModeChange(value) },
                    label = t(label)
                )
            }
        }
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))

    SectionCard(title = t("日志与维护")) {
        Text(
            text = t("日志级别"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LogLevels.forEach { (value, label) ->
                NativeFilterChip(
                    selected = state.logLevel == value,
                    onClick = { onLogLevelChange(value) },
                    label = t(label)
                )
            }
        }
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        Text(
            text = t("内核随应用版本发布，更新应用即更新内核。"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(NativeTokens.Space.panelGap))
        ActionRow(
            title = t("重启内核"),
            enabled = state.kernelState == VpnState.Connected && !state.busy,
            busy = state.busy,
            onClick = onRestartKernel
        )
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))
}

@Composable
private fun AdvancedSection(
    state: SettingsUiState,
    onNavigateRules: () -> Unit,
    onNavigateLogs: () -> Unit,
    onUpdateGeo: () -> Unit,
    onFlushFakeIp: () -> Unit,
    onFlushDns: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onImportGeo: (Uri, GeoDatabase) -> Unit
) {
    val context = LocalContext.current
    val geoIpPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { onImportGeo(it, GeoDatabase.GeoIp) } }
    val geoSitePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { onImportGeo(it, GeoDatabase.GeoSite) } }
    val asnPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { onImportGeo(it, GeoDatabase.Asn) } }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExportBackup) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportBackup) }

    SectionCard(title = t("规则与数据")) {
        StatusRow(title = t("规则列表"), value = t("查看"), onClick = onNavigateRules)
        StatusRow(title = t("运行日志"), value = t("查看"), onClick = onNavigateLogs)
        StatusRow(
            title = t("导入 GeoIP 数据库"),
            value = t("选择"),
            onClick = { geoIpPicker.launch(arrayOf("*/*")) }
        )
        StatusRow(
            title = t("导入 GeoSite 数据库"),
            value = t("选择"),
            onClick = { geoSitePicker.launch(arrayOf("*/*")) }
        )
        StatusRow(
            title = t("导入 ASN 数据库"),
            value = t("选择"),
            onClick = { asnPicker.launch(arrayOf("*/*")) }
        )
        StatusRow(
            title = t("帮助与文档"),
            value = "GitHub",
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, AndroidUri.parse(
                            "https://github.com/timorpic/Zyvralis#readme"
                        ))
                    )
                }
            }
        )
        StatusRow(
            title = t("开源许可"),
            value = "GPL-3.0",
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, AndroidUri.parse(
                            "https://github.com/timorpic/Zyvralis/blob/main/THIRD-PARTY-NOTICES.md"
                        ))
                    )
                }
            }
        )
        ActionRow(
            title = t("更新 GeoIP / GeoSite"),
            enabled = state.kernelState == VpnState.Connected && !state.busy,
            busy = state.busy,
            onClick = onUpdateGeo
        )
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))

    SectionCard(title = t("缓存")) {
        ActionRow(
            title = t("清空 Fake-IP 缓存"),
            enabled = state.kernelState == VpnState.Connected && !state.busy,
            busy = false,
            onClick = onFlushFakeIp
        )
        ActionRow(
            title = t("清空 DNS 缓存"),
            enabled = state.kernelState == VpnState.Connected && !state.busy,
            busy = false,
            onClick = onFlushDns
        )
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))

    SectionCard(title = t("备份")) {
        Row(horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap)) {
            FilledTonalButton(
                onClick = { exportLauncher.launch("zyvralis-backup.json") },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.filledTonalButtonColors()
            ) { Text(t("导出备份")) }
            FilledTonalButton(
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.filledTonalButtonColors()
            ) { Text(t("恢复备份")) }
        }
    }

    Spacer(Modifier.height(NativeTokens.Space.panelGap))
}

@Composable
private fun HubRow(title: String, summary: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fluidClickable(onClick = onClick)
            .padding(vertical = NativeTokens.Space.relatedGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DividerRow() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

private fun themeLabel(mode: String): String =
    ThemeOptions.firstOrNull { it.first == mode }?.second ?: "跟随系统"

private fun languageLabel(tag: String): String =
    LanguageOptions.firstOrNull { it.first == tag }?.second ?: "跟随系统"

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
            .padding(vertical = NativeTokens.Space.relatedGap),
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
    val base = Modifier
        .fillMaxWidth()
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(vertical = NativeTokens.Space.relatedGap)
    if (value.length > 24) {
        // Long values (DNS URL lists, paths) go under the title instead of
        // squeezing it to zero width and wrapping character by character.
        Column(modifier = base) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = valueColor
            )
        }
    } else {
        Row(
            modifier = base,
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
            .padding(vertical = NativeTokens.Space.relatedGap),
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
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            TextButton(onClick = onClick, enabled = enabled) { Text(t("执行")) }
        }
    }
}

private fun splitTunnelLabel(state: SettingsUiState): String = when (state.splitMode) {
    SplitTunnelMode.Only -> t("仅代理 %d 个应用", state.splitApps.size)
    SplitTunnelMode.Bypass -> t("绕过 %d 个应用", state.splitApps.size)
    else -> t("全部应用")
}

private fun kernelStateLabel(state: VpnState): String = when (state) {
    VpnState.Connected -> t("运行中")
    VpnState.Starting -> t("启动中")
    VpnState.Stopping -> t("停止中")
    VpnState.Failed -> t("启动失败")
    VpnState.Stopped -> t("已停止")
}

@Composable
private fun UpdateDialog(
    update: UpdateInfo?,
    error: String?,
    onDismiss: () -> Unit
) {
    if (update == null && error == null) return
    val context = LocalContext.current
    val hasUpdate = update?.hasUpdate == true
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    error != null -> t("检查更新失败")
                    hasUpdate -> t("发现新版本 %s", update?.latestVersion.orEmpty())
                    else -> t("已是最新版本")
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                when {
                    error != null -> Text(error)
                    hasUpdate -> {
                        Text(t("当前版本 %s", BuildConfig.VERSION_NAME))
                        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
                        Text(update?.notes?.ifBlank { t("有新版本可用。") }.orEmpty())
                    }
                    else -> Text(t("当前版本 %s", BuildConfig.VERSION_NAME))
                }
            }
        },
        confirmButton = {
            if (hasUpdate) {
                TextButton(
                    onClick = {
                        update?.url?.let { url ->
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, AndroidUri.parse(url))
                                )
                            }
                        }
                        onDismiss()
                    }
                ) { Text(t("打开下载页")) }
            } else {
                TextButton(onClick = onDismiss) { Text(t("关闭窗口")) }
            }
        },
        dismissButton = if (hasUpdate) {
            { TextButton(onClick = onDismiss) { Text(t("关闭窗口")) } }
        } else {
            null
        }
    )
}
