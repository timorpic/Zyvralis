package cool.swise.zyvralis.ui.feature.settings

import cool.swise.zyvralis.BuildConfig
import cool.swise.zyvralis.design.theme.NativeTokens
import cool.swise.zyvralis.i18n.t

import android.content.Intent
import android.net.Uri
import android.net.Uri as AndroidUri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import cool.swise.zyvralis.common.SplitTunnelMode
import cool.swise.zyvralis.i18n.AppLanguage
import cool.swise.zyvralis.data.repository.GeoDatabase
import cool.swise.zyvralis.data.repository.UpdateInfo
import cool.swise.zyvralis.data.settings.ThemeMode
import cool.swise.zyvralis.design.component.AdaptiveTwoColumn
import cool.swise.zyvralis.design.component.ScreenScaffold
import cool.swise.zyvralis.design.component.SectionCard
import cool.swise.zyvralis.design.theme.snackbarAboveFloatingBar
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

internal val ThemeOptions = listOf(
    ThemeMode.System to "跟随系统",
    ThemeMode.Light to "浅色",
    ThemeMode.Dark to "深色"
)

internal val LanguageOptions = listOf(
    AppLanguage.System.tag to "跟随系统",
    AppLanguage.Chinese.tag to "简体中文",
    AppLanguage.ChineseTraditional.tag to "繁體中文",
    AppLanguage.English.tag to "English"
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

/** Keeps an unsaved Meta draft across an Activity recreation. */
private val MetaDraftSaver = listSaver<Map<String, String>, String>(
    save = { draft -> draft.flatMap { (id, value) -> listOf(id, value) } },
    restore = { saved -> saved.chunked(2).associate { it[0] to it[1] } }
)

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

private fun themeLabel(mode: String): String =
    ThemeOptions.firstOrNull { it.first == mode }?.second ?: "跟随系统"

private fun languageLabel(tag: String): String =
    LanguageOptions.firstOrNull { it.first == tag }?.second ?: "跟随系统"

internal fun splitTunnelLabel(state: SettingsUiState): String = when (state.splitMode) {
    SplitTunnelMode.Only -> t("仅代理 %d 个应用", state.splitApps.size)
    SplitTunnelMode.Bypass -> t("绕过 %d 个应用", state.splitApps.size)
    else -> t("全部应用")
}

internal fun kernelStateLabel(state: VpnState): String = when (state) {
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
