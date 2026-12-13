@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cool.swise.zyvralis.ui.feature.settings

import cool.swise.zyvralis.design.theme.AirTokens
import cool.swise.zyvralis.design.theme.fluidPressable
import cool.swise.zyvralis.ui.common.SearchField
import cool.swise.zyvralis.i18n.t

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.common.SplitTunnelMode
import cool.swise.zyvralis.design.component.BackCircle
import cool.swise.zyvralis.design.component.CapsuleChip
import cool.swise.zyvralis.design.component.ContentCard
import cool.swise.zyvralis.design.theme.snackbarAboveFloatingBar

private val Modes = listOf(
    SplitTunnelMode.Off to "全部应用",
    SplitTunnelMode.Only to "仅代理所选",
    SplitTunnelMode.Bypass to "绕过所选"
)

@Composable
fun SplitTunnelScreen(
    state: SplitTunnelUiState,
    onModeChange: (String) -> Unit,
    onToggleSystemApps: () -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleApp: (String) -> Unit,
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
                .padding(horizontal = AirTokens.Space.page)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AirTokens.Space.panelGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BackCircle(onClick = onBack, contentDescription = t("返回"))
                Spacer(Modifier.width(AirTokens.Space.panelGap))
                Text(
                    text = t("应用分流"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = t("已选 %d", state.selectedCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = AirTokens.Space.inlineGap)
                )
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = AirTokens.Space.inlineGap),
                horizontalArrangement = Arrangement.spacedBy(AirTokens.Space.inlineGap),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Modes.forEach { (value, label) ->
                    CapsuleChip(
                        selected = state.mode == value,
                        onClick = { onModeChange(value) },
                        label = t(label)
                    )
                }
                CapsuleChip(
                    selected = state.showSystem,
                    onClick = onToggleSystemApps,
                    label = t("系统应用")
                )
            }

            SearchField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = t("搜索应用")
            )

            when {
                state.loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                state.visibleApps.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = t("没有匹配的应用"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(AirTokens.Space.inlineGap),
                        contentPadding = PaddingValues(
                            top = AirTokens.Space.inlineGap,
                            bottom = AirTokens.Space.floatingBarInset
                        )
                    ) {
                        items(state.visibleApps, key = { it.packageName }) { app ->
                            AppRow(
                                app = app,
                                onToggle = { onToggleApp(app.packageName) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(app: AppItem, onToggle: () -> Unit) {
    ContentCard(
        modifier = Modifier
            .fillMaxWidth()
            .fluidPressable(onClick = onToggle),
        shape = MaterialTheme.shapes.large
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(AirTokens.Space.panelPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = app.selected,
            onCheckedChange = { onToggle() }
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = AirTokens.Space.inlineGap)
        ) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    }
}
