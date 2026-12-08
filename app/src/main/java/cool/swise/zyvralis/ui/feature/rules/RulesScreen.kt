@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cool.swise.zyvralis.ui.feature.rules

import cool.swise.zyvralis.i18n.t

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.data.repository.RuleUi
import cool.swise.zyvralis.design.component.GlassCard
import cool.swise.zyvralis.design.component.NativeFilterChip
import cool.swise.zyvralis.design.theme.NativeTokens
import cool.swise.zyvralis.design.theme.snackbarAboveFloatingBar

@Composable
fun RulesScreen(
    state: RulesUiState,
    onQueryChange: (String) -> Unit,
    onTypeChange: (String?) -> Unit,
    onToggleDisabled: (RuleUi, Boolean) -> Unit,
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
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = t("返回"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = t("规则"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${state.visibleRules.size} / ${state.rules.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = NativeTokens.Space.inlineGap)
                )
                Box(modifier = Modifier.weight(1f))
                IconButton(onClick = onRefresh, enabled = state.connected) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = t("刷新规则"),
                        tint = if (state.connected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    )
                }
            }

            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(t("搜索规则、目标或策略")) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            if (state.types.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = NativeTokens.Space.inlineGap),
                    horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NativeFilterChip(
                        selected = state.type == null,
                        onClick = { onTypeChange(null) },
                        label = t("全部")
                    )
                    state.types.forEach { type ->
                        NativeFilterChip(
                            selected = state.type == type,
                            onClick = { onTypeChange(type) },
                            label = type
                        )
                    }
                }
            }

            when {
                !state.connected -> {
                    CenteredHint(t("连接 VPN 后显示当前规则"))
                }
                state.loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                state.visibleRules.isEmpty() -> {
                    CenteredHint(if (state.rules.isEmpty()) t("当前配置没有规则") else t("没有匹配的规则"))
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(NativeTokens.Space.panelGap),
                        contentPadding = PaddingValues(
                            top = NativeTokens.Space.inlineGap,
                            bottom = NativeTokens.Space.floatingBarInset
                        )
                    ) {
                        items(state.visibleRules, key = { it.index }) { rule ->
                            RuleRow(
                                rule = rule,
                                toggling = rule.index in state.toggling,
                                onToggleDisabled = { disabled ->
                                    onToggleDisabled(rule, disabled)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CenteredHint(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RuleRow(
    rule: RuleUi,
    toggling: Boolean,
    onToggleDisabled: (Boolean) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(NativeTokens.Space.panelPad)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = rule.type,
                style = MaterialTheme.typography.labelMedium,
                color = if (rule.disabled) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(NativeTokens.Radius.ribbon))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Text(
                text = rule.payload,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = NativeTokens.Space.inlineGap)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "→ ${rule.proxy}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (rule.hitCount > 0) {
                Text(
                    text = t("命中 %d", rule.hitCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (rule.disabled) {
                Text(
                    text = t("已禁用"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = NativeTokens.Space.inlineGap)
                )
            }
            Switch(
                checked = !rule.disabled,
                onCheckedChange = { enabled -> onToggleDisabled(!enabled) },
                enabled = !toggling,
                modifier = Modifier
                    .padding(start = NativeTokens.Space.inlineGap)
                    .semantics { contentDescription = t("启用规则 %s", rule.payload) }
            )
        }
    }
}
}
