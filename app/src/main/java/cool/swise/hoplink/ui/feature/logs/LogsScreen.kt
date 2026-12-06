@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cool.swise.hoplink.ui.feature.logs

import cool.swise.hoplink.i18n.t

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import cool.swise.hoplink.data.repository.LogEntry
import cool.swise.hoplink.design.component.NativeFilterChip
import cool.swise.hoplink.design.theme.Dimens
import cool.swise.hoplink.design.theme.snackbarAboveFloatingBar
import cool.swise.hoplink.design.theme.successColor
import cool.swise.hoplink.design.theme.warningColor
import cool.swise.hoplink.common.formatClock
import kotlinx.coroutines.launch

private val Levels = listOf(
    "debug" to "调试",
    "info" to "信息",
    "warning" to "警告",
    "error" to "错误"
)

@Composable
fun LogsScreen(
    state: LogsUiState,
    onLevelChange: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleStreaming: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    onClear: () -> Unit,
    onExport: suspend () -> Result<android.net.Uri>,
    onVisibleChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LifecycleResumeEffect(Unit) {
        onVisibleChange(true)
        onPauseOrDispose { onVisibleChange(false) }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    var actionsExpanded by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val lastEntryId = state.visibleEntries.lastOrNull()?.id
    LaunchedEffect(lastEntryId, state.autoScroll) {
        if (state.autoScroll && lastEntryId != null) {
            // The list can shrink between recomposition and this effect; an index
            // past the item count makes scrollToItem throw.
            val target = state.visibleEntries.lastIndex
            if (target in 0 until listState.layoutInfo.totalItemsCount) {
                listState.scrollToItem(target)
            }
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
                .padding(horizontal = Dimens.ScreenPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Dimens.ItemSpacing),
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
                    text = t("日志"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.padding(start = Dimens.SmallSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (state.streaming) successColor() else MaterialTheme.colorScheme.outline,
                                CircleShape
                            )
                    )
                    Text(
                        text = when {
                            !state.streamEnabled -> t("已关闭")
                            state.streaming -> t("实时")
                            state.connected -> t("连接中")
                            else -> t("未连接")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                Box(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = onToggleStreaming,
                    enabled = state.connected || state.streamEnabled
                ) {
                    Icon(
                        imageVector = if (state.streamEnabled) {
                            Icons.Filled.Pause
                        } else {
                            Icons.Filled.PlayArrow
                        },
                        contentDescription = if (state.streamEnabled) t("关闭日志") else t("开启日志"),
                        tint = if (state.streamEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(onClick = onToggleAutoScroll) {
                    Icon(
                        imageVector = Icons.Filled.VerticalAlignBottom,
                        contentDescription = t("自动滚动"),
                        tint = if (state.autoScroll) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(onClick = { actionsExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = t("更多操作"))
                    }
                    DropdownMenu(
                        expanded = actionsExpanded,
                        onDismissRequest = { actionsExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(t("复制日志")) },
                            leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                            onClick = {
                                actionsExpanded = false
                                if (state.entries.isEmpty()) return@DropdownMenuItem
                                clipboard.setText(
                                    AnnotatedString(
                                        state.visibleEntries.joinToString("\n") {
                                            "${formatClock(it.receivedAt)} [${it.level}] ${it.payload}"
                                        }
                                    )
                                )
                                scope.launch { snackbarHostState.showSnackbar(t("已复制当前日志")) }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(t("导出日志")) },
                            leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                            onClick = {
                                actionsExpanded = false
                                scope.launch {
                                    onExport()
                                        .onSuccess { uri ->
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(intent, t("导出日志"))
                                            )
                                        }
                                        .onFailure { e ->
                                            snackbarHostState.showSnackbar(
                                                e.message ?: t("导出失败")
                                            )
                                        }
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    t("清空日志"),
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                actionsExpanded = false
                                onClear()
                            }
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Dimens.SmallSpacing),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Levels.forEach { (value, label) ->
                    NativeFilterChip(
                        selected = state.level == value,
                        onClick = { onLevelChange(value) },
                        label = t(label)
                    )
                }
            }

            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(t("搜索日志")) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            when {
                state.visibleEntries.isEmpty() && !state.connected -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = t("连接 VPN 后显示内核日志"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                state.visibleEntries.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = when {
                                !state.streamEnabled -> t("日志流已关闭")
                                state.query.isBlank() -> t("暂无日志")
                                else -> t("没有匹配的日志")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            top = Dimens.SmallSpacing,
                            bottom = Dimens.FloatingBarContentPadding
                        )
                    ) {
                        items(state.visibleEntries, key = { it.id }) { entry ->
                            LogRow(entry)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogRow(entry: LogEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.RowSpacing),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = formatClock(entry.receivedAt),
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = levelLabel(entry.level),
            style = MaterialTheme.typography.labelMedium,
            color = levelColor(entry.level),
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .background(levelColor(entry.level).copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                .padding(horizontal = 4.dp, vertical = 1.dp)
        )
        Text(
            text = entry.payload,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun levelLabel(level: String): String = when (level.lowercase()) {
    "debug" -> "DBG"
    "warning" -> "WRN"
    "error" -> "ERR"
    else -> "INF"
}

@Composable
private fun levelColor(level: String): Color = when (level.lowercase()) {
    "warning" -> warningColor()
    "error" -> MaterialTheme.colorScheme.error
    "info" -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}
