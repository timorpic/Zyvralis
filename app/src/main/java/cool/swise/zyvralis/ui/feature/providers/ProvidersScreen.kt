package cool.swise.zyvralis.ui.feature.providers

import cool.swise.zyvralis.common.formatShortDateTime
import cool.swise.zyvralis.design.theme.NativeTokens
import cool.swise.zyvralis.i18n.t

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.data.repository.ProviderItem
import cool.swise.zyvralis.data.repository.busyKey
import cool.swise.zyvralis.design.component.ScreenScaffold
import cool.swise.zyvralis.design.component.GlassCard
import cool.swise.zyvralis.design.theme.snackbarAboveFloatingBar
import cool.swise.zyvralis.ui.common.RemoteIcon

@Composable
fun ProvidersScreen(
    state: ProvidersUiState,
    onUpdate: (ProviderItem) -> Unit,
    onHealthCheck: (ProviderItem) -> Unit,
    onRefresh: () -> Unit,
    onMessageShown: () -> Unit,
    onBack: () -> Unit,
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
        ScreenScaffold(
            title = t("提供者"),
            modifier = Modifier.padding(padding),
            actions = {
                IconButton(onClick = onRefresh, enabled = state.connected) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = t("刷新"),
                        tint = MaterialTheme.colorScheme.primary
                    )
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
            when {
                !state.connected -> Notice(t("连接 VPN 后可查看提供者"))
                state.loading -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(NativeTokens.Space.panelGap))
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                state.proxyProviders.isEmpty() && state.ruleProviders.isEmpty() ->
                    Notice(t("没有提供者"))
                else -> {
                    if (state.proxyProviders.isNotEmpty()) {
                        ProviderGroup(
                            title = t("代理提供者"),
                            items = state.proxyProviders,
                            busyNames = state.busyNames,
                            onUpdate = onUpdate,
                            onHealthCheck = onHealthCheck
                        )
                        Spacer(Modifier.height(NativeTokens.Space.panelGap))
                    }
                    if (state.ruleProviders.isNotEmpty()) {
                        ProviderGroup(
                            title = t("规则提供者"),
                            items = state.ruleProviders,
                            busyNames = state.busyNames,
                            onUpdate = onUpdate,
                            onHealthCheck = onHealthCheck
                        )
                    }
                    Spacer(Modifier.height(NativeTokens.Space.panelGap))
                }
            }
        }
    }
}

@Composable
private fun Notice(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = NativeTokens.Space.panelGap)
    )
}

@Composable
private fun ProviderGroup(
    title: String,
    items: List<ProviderItem>,
    busyNames: Set<String>,
    onUpdate: (ProviderItem) -> Unit,
    onHealthCheck: (ProviderItem) -> Unit
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = NativeTokens.Space.inlineGap)
    )
    // Provider lists are short (a handful per profile), so a plain column keeps
    // this page scrollable together with its headers.
    Column(verticalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap)) {
        items.forEach { item ->
            ProviderCard(
                item = item,
                busy = item.busyKey in busyNames,
                onUpdate = { onUpdate(item) },
                onHealthCheck = { onHealthCheck(item) }
            )
        }
    }
}

@Composable
private fun ProviderCard(
    item: ProviderItem,
    busy: Boolean,
    onUpdate: () -> Unit,
    onHealthCheck: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NativeTokens.Space.panelPad, vertical = NativeTokens.Space.rowPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item.icon?.let { url ->
                RemoteIcon(
                    url = url,
                    modifier = Modifier.padding(end = NativeTokens.Space.inlineGap)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = buildString {
                        if (item.vehicleType.isNotEmpty()) {
                            append(item.vehicleType)
                            append(" · ")
                        }
                        append(
                            if (item.isRule) {
                                t("%d 条规则", item.ruleCount)
                            } else {
                                t("%d 个节点", item.proxyCount)
                            }
                        )
                        if (item.updatedAt > 0) {
                            append(" · ")
                            append(t("更新于 %s", formatShortDateTime(item.updatedAt)))
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                if (!item.isRule) {
                    IconButton(onClick = onHealthCheck) {
                        Icon(
                            imageVector = Icons.Filled.Speed,
                            contentDescription = t("测速"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(onClick = onUpdate) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = t("更新"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
