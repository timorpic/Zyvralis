@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cool.swise.zyvralis.ui.feature.proxy

import cool.swise.zyvralis.i18n.t

import cool.swise.zyvralis.ui.common.RemoteIcon
import cool.swise.zyvralis.ui.common.SearchField

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.data.repository.ProxyGroupUi
import cool.swise.zyvralis.data.repository.ProxyNodeUi
import cool.swise.zyvralis.design.component.ContentCard
import cool.swise.zyvralis.design.component.GlassSurface
import cool.swise.zyvralis.design.component.ToolbarCircle
import cool.swise.zyvralis.design.component.CapsuleChip
import cool.swise.zyvralis.design.theme.AirTokens
import cool.swise.zyvralis.design.theme.snackbarAboveFloatingBar
import cool.swise.zyvralis.design.theme.fluidClickable
import cool.swise.zyvralis.design.theme.successColor

@Composable
fun ProxyScreen(
    state: ProxyUiState,
    onQueryChange: (String) -> Unit,
    onRegionChange: (String?) -> Unit,
    onSortToggle: () -> Unit,
    onHideUnavailableToggle: () -> Unit,
    onGroupToggle: (String) -> Unit,
    onSelectNode: (String, String) -> Unit,
    onTestGroup: (String) -> Unit,
    onTestAll: () -> Unit,
    onRefresh: () -> Unit,
    onProvidersClick: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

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
                .padding(horizontal = AirTokens.Space.page)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AirTokens.Space.panelGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t("代理"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                val testEnabled = state.connected && !state.testingAll && state.groups.isNotEmpty()
                val testTint = if (testEnabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                GlassSurface(shape = RoundedCornerShape(percent = 50)) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = AirTokens.Space.toolbar)
                            .fluidClickable(enabled = testEnabled) { onTestAll() }
                            .semantics { role = Role.Button }
                            .padding(horizontal = AirTokens.Space.panelGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.testingAll) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = testTint
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = null,
                                tint = testTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(AirTokens.Space.iconGap))
                        Text(
                            text = t("全部测速"),
                            style = AirTokens.Type.label,
                            color = testTint,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(Modifier.width(AirTokens.Space.iconGap))
                ToolbarCircle(
                    icon = Icons.Filled.Layers,
                    contentDescription = t("提供者"),
                    onClick = onProvidersClick
                )
                Spacer(Modifier.width(AirTokens.Space.iconGap))
                ToolbarCircle(
                    icon = Icons.Filled.Refresh,
                    contentDescription = t("刷新"),
                    onClick = onRefresh,
                    enabled = state.connected
                )
            }

            if (!state.connected) {
                EmptyCard(t("连接 VPN 后加载策略组"))
            } else {
                ConnectedContent(
                    state = state,
                    onQueryChange = onQueryChange,
                    onRegionChange = onRegionChange,
                    onSortToggle = onSortToggle,
                    onHideUnavailableToggle = onHideUnavailableToggle,
                    onGroupToggle = onGroupToggle,
                    onSelectNode = onSelectNode,
                    onTestGroup = onTestGroup
                )
            }
        }
    }
}

@Composable
private fun ConnectedContent(
    state: ProxyUiState,
    onQueryChange: (String) -> Unit,
    onRegionChange: (String?) -> Unit,
    onSortToggle: () -> Unit,
    onHideUnavailableToggle: () -> Unit,
    onGroupToggle: (String) -> Unit,
    onSelectNode: (String, String) -> Unit,
    onTestGroup: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SearchField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = t("搜索策略组或节点"),
            modifier = Modifier.padding(top = AirTokens.Space.inlineGap)
        )

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AirTokens.Space.inlineGap),
            horizontalArrangement = Arrangement.spacedBy(AirTokens.Space.inlineGap),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RegionChip(t("全部"), state.region == null) { onRegionChange(null) }
            state.knownRegions.forEach { region ->
                RegionChip(t(region), state.region == region) { onRegionChange(region) }
            }
            CapsuleChip(
                selected = state.sortByDelay,
                onClick = onSortToggle,
                label = t("按延迟排序")
            )
            CapsuleChip(
                selected = state.hideUnavailable,
                onClick = onHideUnavailableToggle,
                label = t("隐藏不可用")
            )
        }

        when {
            state.loading && state.groups.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            state.visibleGroups.isEmpty() -> {
                EmptyCard(
                    when {
                        state.query.isNotBlank() -> t("没有匹配的节点")
                        state.hideUnavailable -> t("没有可用节点")
                        else -> t("内核未返回策略组")
                    }
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(AirTokens.Space.inlineGap),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        bottom = AirTokens.Space.floatingBarInset
                    )
                ) {
                    items(state.visibleGroups, key = { it.name }) { group ->
                        GroupCard(
                            group = group,
                            expanded = group.name in state.expanded,
                            testing = group.name in state.testingGroups,
                            onToggle = { onGroupToggle(group.name) },
                            onTest = { onTestGroup(group.name) },
                            onSelectNode = { node -> onSelectNode(group.name, node) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RegionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    CapsuleChip(
        selected = selected,
        onClick = onClick,
        label = label
    )
}

@Composable
private fun GroupCard(
    group: ProxyGroupUi,
    expanded: Boolean,
    testing: Boolean,
    onToggle: () -> Unit,
    onTest: () -> Unit,
    onSelectNode: (String) -> Unit
) {
    ContentCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(
                        horizontal = AirTokens.Space.panelPad,
                        vertical = AirTokens.Space.rowPad
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                group.icon?.let { url ->
                    RemoteIcon(
                        url = url,
                        modifier = Modifier.padding(end = AirTokens.Space.inlineGap)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(AirTokens.Space.inlineGap))
                        TypeBadge(group.type)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (group.isAutomatic) {
                            t("自动选择 · %s", group.current.ifEmpty { t("待定") })
                        } else {
                            group.current.ifEmpty { t("未选择节点") }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                DelayBadge(group.delay)

                IconButton(onClick = onTest, enabled = !testing) {
                    if (testing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Speed,
                            contentDescription = t("测速 %s", group.name),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) t("收起") else t("展开"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                group.nodes.forEach { node ->
                    NodeRow(
                        node = node,
                        selectable = group.isSelector,
                        onClick = { onSelectNode(node.name) }
                    )
                }
                if (!group.isSelector) {
                    Text(
                        text = t("该策略组由内核自动维护，不能手动选择"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            start = AirTokens.Space.panelPad,
                            end = AirTokens.Space.panelPad,
                            bottom = AirTokens.Space.panelPad
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun NodeRow(node: ProxyNodeUi, selectable: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = selectable, onClick = onClick)
            .padding(horizontal = AirTokens.Space.panelPad, vertical = AirTokens.Space.rowPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RegionLabel(Regions.infer(node.name))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = AirTokens.Space.inlineGap)
        ) {
            Text(
                text = node.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = if (node.selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (node.type.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                TypeBadge(node.type)
            }
        }
        if (!node.alive) {
            Text(
                text = t("不可用"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = AirTokens.Space.inlineGap)
            )
        }
        DelayBadge(node.delay)
        if (node.selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = t("当前节点"),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(start = AirTokens.Space.inlineGap)
                    .size(18.dp)
            )
        }
    }
}

@Composable
private fun RegionLabel(region: String?) {
    if (region == null) return
    Text(
        text = t(region),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(AirTokens.Radius.ribbon))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun TypeBadge(type: String) {
    Text(
        text = type,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(AirTokens.Radius.ribbon))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/**
 * Latency readout in three semantic tiers: jade under 200 ms, titanium under
 * 500 ms, ember beyond. Colour is a data signal here, never decoration.
 */
@Composable
private fun DelayBadge(delay: Int?) {
    val color = when {
        delay == null -> MaterialTheme.colorScheme.onSurfaceVariant
        delay < 200 -> successColor()
        delay < 500 -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.error
    }
    Text(
        text = delay?.let { "$it ms" } ?: "—",
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = Modifier.padding(horizontal = AirTokens.Space.inlineGap)
    )
}

@Composable
private fun EmptyCard(text: String) {
    ContentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AirTokens.Space.panelGap),
        shape = MaterialTheme.shapes.large
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(AirTokens.Space.panelPad)
        )
    }
}
