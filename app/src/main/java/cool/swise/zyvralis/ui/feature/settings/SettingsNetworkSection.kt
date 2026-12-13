@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cool.swise.zyvralis.ui.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.common.TunStack
import cool.swise.zyvralis.design.component.CapsuleButton
import cool.swise.zyvralis.design.component.CapsuleChip
import cool.swise.zyvralis.design.component.SectionCard
import cool.swise.zyvralis.design.theme.AirTokens
import cool.swise.zyvralis.i18n.t

private val TunStackOptions = listOf(
    TunStack.System to "系统",
    TunStack.Gvisor to "gVisor",
    TunStack.Mixed to "混合"
)

private val MtuOptions = listOf(1280, 1500, 9000)
private val UdpTimeoutOptions = listOf(0, 60, 120, 300)

@Composable
internal fun NetworkSection(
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

    Spacer(Modifier.height(AirTokens.Space.panelGap))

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
        Spacer(Modifier.height(AirTokens.Space.inlineGap))
        Text(
            text = t("TUN 栈"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(AirTokens.Space.inlineGap))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AirTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TunStackOptions.forEach { (value, label) ->
                CapsuleChip(
                    selected = state.tunStack == value,
                    onClick = { onTunStackChange(value) },
                    label = t(label)
                )
            }
        }
        Spacer(Modifier.height(AirTokens.Space.inlineGap))
        Text(
            text = t("MTU"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(AirTokens.Space.inlineGap))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AirTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MtuOptions.forEach { mtu ->
                CapsuleChip(
                    selected = state.tunMtu == mtu,
                    onClick = { onTunMtuChange(mtu) },
                    label = mtu.toString()
                )
            }
        }
        Spacer(Modifier.height(AirTokens.Space.inlineGap))
        Text(
            text = t("UDP 超时"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(AirTokens.Space.inlineGap))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AirTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UdpTimeoutOptions.forEach { seconds ->
                CapsuleChip(
                    selected = state.tunUdpTimeout == seconds,
                    onClick = { onTunUdpTimeoutChange(seconds) },
                    label = if (seconds == 0) t("默认") else t("%d 秒", seconds)
                )
            }
        }
        Spacer(Modifier.height(AirTokens.Space.inlineGap))
        Text(
            text = t("旁路私有网络、DNS 劫持、允许绕过 VPN、TUN 栈、MTU、UDP 超时与 IPv6 在下次连接时生效。"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Spacer(Modifier.height(AirTokens.Space.panelGap))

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
                color = MaterialTheme.colorScheme.onSurface,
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
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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

        Spacer(Modifier.height(AirTokens.Space.inlineGap))
        OutlinedTextField(
            value = controllerPortText,
            onValueChange = { value -> controllerPortText = value.filter { it.isDigit() }.take(5) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(t("控制器端口")) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(AirTokens.Space.inlineGap))
        CapsuleButton(
            onClick = { controllerPortText.toIntOrNull()?.let(onControllerPortChange) },
            modifier = Modifier.fillMaxWidth(),
            enabled = controllerPortText.toIntOrNull()?.let { it in 1024..65535 } == true &&
                controllerPortText.toIntOrNull() != state.controllerPort,
            primary = true
        ) { Text(t("保存控制器端口")) }

        Spacer(Modifier.height(AirTokens.Space.inlineGap))
        OutlinedTextField(
            value = mixedPortText,
            onValueChange = { value -> mixedPortText = value.filter { it.isDigit() }.take(5) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(t("混合端口（留空使用配置）")) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(AirTokens.Space.inlineGap))
        CapsuleButton(
            onClick = { onMixedPortChange(mixedPortText.toIntOrNull() ?: 0) },
            modifier = Modifier.fillMaxWidth(),
            enabled = (mixedPortText.toIntOrNull()?.let { it in 1024..65535 } ?: true) &&
                (mixedPortText.toIntOrNull() ?: 0) != state.mixedPort,
            primary = true
        ) { Text(t("保存混合端口")) }

        Spacer(Modifier.height(AirTokens.Space.inlineGap))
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
            Text(t("重置控制器密钥"), color = MaterialTheme.colorScheme.error)
        }
        Text(
            text = t("端口、密钥与绑定地址的修改在下次连接时生效。"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Spacer(Modifier.height(AirTokens.Space.panelGap))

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

    Spacer(Modifier.height(AirTokens.Space.panelGap))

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
