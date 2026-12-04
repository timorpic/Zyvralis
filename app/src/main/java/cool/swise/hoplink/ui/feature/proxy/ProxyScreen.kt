package cool.swise.hoplink.ui.feature.proxy

import cool.swise.hoplink.i18n.t

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cool.swise.hoplink.data.repository.ProxyGroupUi
import cool.swise.hoplink.data.repository.ProxyNodeUi
import cool.swise.hoplink.design.theme.BabyBluePalette
import cool.swise.hoplink.design.theme.Dimens

@Composable
fun ProxyScreen(
    state: ProxyUiState,
    onQueryChange: (String) -> Unit,
    onRegionChange: (String?) -> Unit,
    onSortToggle: () -> Unit,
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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Dimens.ScreenPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Dimens.ItemSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t("代理"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onTestAll,
                    enabled = state.connected && !state.testingAll && state.groups.isNotEmpty()
                ) {
                    if (state.testingAll) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Speed,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(t("全部测速"))
                }
                IconButton(onClick = onProvidersClick) {
                    Icon(
                        imageVector = Icons.Filled.Layers,
                        contentDescription = t("提供者"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onRefresh, enabled = state.connected) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = t("刷新"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (!state.connected) {
                EmptyCard(t("连接 VPN 后加载策略组"))
            } else {
                ConnectedContent(
                    state = state,
                    onQueryChange = onQueryChange,
                    onRegionChange = onRegionChange,
                    onSortToggle = onSortToggle,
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
    onGroupToggle: (String) -> Unit,
    onSelectNode: (String, String) -> Unit,
    onTestGroup: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Dimens.SmallSpacing),
            placeholder = { Text(t("搜索策略组或节点")) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null)
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = Dimens.SmallSpacing),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
        ) {
            RegionChip(t("全部"), state.region == null) { onRegionChange(null) }
            state.knownRegions.forEach { region ->
                RegionChip(t(region), state.region == region) { onRegionChange(region) }
            }
            FilterChip(
                selected = state.sortByDelay,
                onClick = onSortToggle,
                label = { Text(t("按延迟排序")) }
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
                EmptyCard(if (state.query.isBlank()) t("内核未返回策略组") else t("没有匹配的节点"))
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        bottom = Dimens.SectionSpacing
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
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(Dimens.CardPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(Dimens.SmallSpacing))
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
                            start = Dimens.CardPadding,
                            end = Dimens.CardPadding,
                            bottom = Dimens.ItemSpacing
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
            .padding(horizontal = Dimens.CardPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RegionLabel(Regions.infer(node.name))
        Text(
            text = node.name,
            style = MaterialTheme.typography.bodyMedium,
            color = if (node.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (node.selected) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = Dimens.SmallSpacing)
        )
        if (!node.alive) {
            Text(
                text = t("不可用"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = Dimens.SmallSpacing)
            )
        }
        DelayBadge(node.delay)
        if (node.selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = t("当前节点"),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(start = Dimens.SmallSpacing)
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
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun TypeBadge(type: String) {
    Text(
        text = type,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun DelayBadge(delay: Int?) {
    val color = when {
        delay == null -> MaterialTheme.colorScheme.onSurfaceVariant
        delay < 200 -> MaterialTheme.colorScheme.primary
        delay < 500 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.error
    }
    Text(
        text = delay?.let { "$it ms" } ?: "—",
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = Modifier.padding(horizontal = Dimens.SmallSpacing)
    )
}

@Composable
private fun EmptyCard(text: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Dimens.SectionSpacing),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(Dimens.CardPadding)
        )
    }
}
