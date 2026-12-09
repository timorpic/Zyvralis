@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cool.swise.zyvralis.ui.feature.settings

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import cool.swise.zyvralis.data.repository.MetaField
import cool.swise.zyvralis.data.repository.MetaFieldKind
import cool.swise.zyvralis.data.repository.MetaFields
import cool.swise.zyvralis.data.repository.MetaGroup
import cool.swise.zyvralis.design.component.GlassCard
import cool.swise.zyvralis.design.component.NativeFilterChip
import cool.swise.zyvralis.design.theme.NativeTokens
import cool.swise.zyvralis.design.theme.fluidClickable
import cool.swise.zyvralis.i18n.t

private const val META_AGE_PANEL = "age"
private const val META_TLS_PANEL = "tls"

/** Fields that belong on the controller TLS card instead of the ports group. */
internal val ControllerCorsIds = setOf("cors-origins", "cors-private")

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
internal fun MetaSection(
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
internal fun MetaFieldList(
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
