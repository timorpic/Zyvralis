@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cool.swise.zyvralis.ui.feature.connections

import cool.swise.zyvralis.design.theme.NativeTokens
import cool.swise.zyvralis.i18n.t

import cool.swise.zyvralis.ui.common.SearchField

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.data.repository.ConnectionUi
import cool.swise.zyvralis.design.component.GlassCard
import cool.swise.zyvralis.design.theme.snackbarAboveFloatingBar
import cool.swise.zyvralis.ui.common.AppIcon
import cool.swise.zyvralis.common.formatBytes
import cool.swise.zyvralis.common.formatDateTime
import cool.swise.zyvralis.common.formatDuration

@Composable
fun ConnectionsScreen(
    state: ConnectionsUiState,
    onStartPolling: () -> Unit,
    onStopPolling: () -> Unit,
    onQueryChange: (String) -> Unit,
    onAppFilter: (String?) -> Unit,
    onRuleFilter: (String?) -> Unit,
    onChainFilter: (String?) -> Unit,
    onSortChange: (ConnectionSort) -> Unit,
    onShowDetail: (ConnectionUi) -> Unit,
    onDismissDetail: () -> Unit,
    onClose: (String) -> Unit,
    onCloseAll: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmCloseAll by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        onStartPolling()
        onPauseOrDispose { onStopPolling() }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = NativeTokens.Space.page)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = NativeTokens.Space.panelGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t("连接"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = t("%d 条", state.items.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = NativeTokens.Space.inlineGap)
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = { confirmCloseAll = true },
                    enabled = state.connected && state.items.isNotEmpty()
                ) {
                    Text(t("全部断开"), color = MaterialTheme.colorScheme.error)
                }
            }

            if (!state.connected) {
                EmptyCard(t("连接 VPN 后显示实时连接"))
            } else {
                SearchField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = t("搜索域名、IP、应用或规则"),
                    modifier = Modifier.padding(top = NativeTokens.Space.inlineGap)
                )

                // One row of content-sized menus; on narrow screens the row
                // scrolls sideways instead of truncating the selected values.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = NativeTokens.Space.inlineGap),
                    horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterMenu(t("应用"), state.apps, state.appFilter, onAppFilter)
                    FilterMenu(t("规则"), state.rules, state.ruleFilter, onRuleFilter)
                    FilterMenu(t("代理"), state.chains, state.chainFilter, onChainFilter)
                    SortMenu(state.sort, onSortChange)
                }

                when {
                    state.loading && state.items.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    state.visibleItems.isEmpty() -> {
                        EmptyCard(if (state.items.isEmpty()) t("暂无活动连接") else t("没有匹配的连接"))
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                bottom = NativeTokens.Space.floatingBarInset
                            )
                        ) {
                            items(state.visibleItems, key = { it.id }) { item ->
                                ConnectionRow(item = item, now = state.now) { onShowDetail(item) }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    state.detail?.let { detail ->
        ConnectionDetailDialog(
            detail = detail,
            now = state.now,
            onDismiss = onDismissDetail,
            onClose = {
                onClose(detail.id)
                onDismissDetail()
            }
        )
    }

    if (confirmCloseAll) {
        AlertDialog(
            onDismissRequest = { confirmCloseAll = false },
            title = { Text(t("断开全部连接")) },
            text = { Text(t("关闭当前所有由内核代理的连接？")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCloseAll()
                        confirmCloseAll = false
                    }
                ) { Text(t("全部断开"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCloseAll = false }) { Text(t("取消")) }
            }
        )
    }
}

@Composable
private fun FilterMenu(
    label: String,
    options: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val contentColor = if (selected != null) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box {
        TextButton(
            onClick = { expanded = true },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp)
        ) {
            Text(
                text = selected ?: label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                color = contentColor
            )
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(t("全部")) },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun SortMenu(
    selected: ConnectionSort,
    onSelect: (ConnectionSort) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    Box {
        TextButton(
            onClick = { expanded = true },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp)
        ) {
            Text(
                text = "${t("排序")}·${t(selected.label)}",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                color = contentColor
            )
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ConnectionSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(t(option.label)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ConnectionRow(item: ConnectionUi, now: Long, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = NativeTokens.Space.relatedGap)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(packageName = item.packageName, appName = item.appLabel)
            Text(
                text = item.appLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = NativeTokens.Space.inlineGap)
            )
            Text(
                text = formatDuration(item.startedAt, now),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = buildString {
                append(item.target)
                if (item.destinationPort > 0) append(":${item.destinationPort}")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Row {
            Text(
                text = item.chainLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = item.ruleLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = NativeTokens.Space.inlineGap)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "↑ ${formatBytes(item.upload)}   ↓ ${formatBytes(item.download)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ConnectionDetailDialog(
    detail: ConnectionUi,
    now: Long,
    onDismiss: () -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(detail.target, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DetailRow(t("应用"), detail.appLabel)
                DetailRow(t("目标"), "${detail.target}:${detail.destinationPort}")
                DetailRow(t("源 IP"), detail.sourceIp.ifBlank { "—" })
                DetailRow(t("网络"), detail.network.ifBlank { "—" })
                DetailRow(t("代理链"), detail.chainLabel)
                DetailRow(t("规则"), detail.ruleLabel)
                DetailRow(t("上行"), formatBytes(detail.upload))
                DetailRow(t("下行"), formatBytes(detail.download))
                DetailRow(t("持续时间"), formatDuration(detail.startedAt, now))
                DetailRow(t("建立时间"), if (detail.startedAt > 0) formatDateTime(detail.startedAt) else "—")
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) {
                Text(t("关闭连接"), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("返回")) }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(72.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
private fun EmptyCard(text: String) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = NativeTokens.Space.panelGap),
        shape = MaterialTheme.shapes.large
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(NativeTokens.Space.panelPad)
        )
    }
}
