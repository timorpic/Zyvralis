@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cool.swise.zyvralis.ui.feature.settings

import android.content.Intent
import android.net.Uri
import android.net.Uri as AndroidUri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.BuildConfig
import cool.swise.zyvralis.data.repository.GeoDatabase
import cool.swise.zyvralis.design.component.NativeFilterChip
import cool.swise.zyvralis.design.component.SectionCard
import cool.swise.zyvralis.design.theme.NativeTokens
import cool.swise.zyvralis.i18n.t
import cool.swise.zyvralis.service.VpnState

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
internal fun AppearanceSection(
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
internal fun SubscriptionSection(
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

@Composable
internal fun KernelSection(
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
internal fun AdvancedSection(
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
