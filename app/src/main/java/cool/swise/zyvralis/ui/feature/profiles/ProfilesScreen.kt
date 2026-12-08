@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package cool.swise.zyvralis.ui.feature.profiles

import cool.swise.zyvralis.common.formatBytes
import cool.swise.zyvralis.common.formatDate
import cool.swise.zyvralis.common.formatDateTime
import cool.swise.zyvralis.mihomo.displayName
import cool.swise.zyvralis.i18n.t

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.data.repository.ProfileItem
import cool.swise.zyvralis.design.component.GlassCard
import cool.swise.zyvralis.design.component.NativeFilterChip
import cool.swise.zyvralis.design.theme.fluidPressable
import cool.swise.zyvralis.design.theme.NativeTokens
import cool.swise.zyvralis.design.theme.snackbarAboveFloatingBar
import cool.swise.zyvralis.mihomo.Profile
import cool.swise.zyvralis.mihomo.ProfileSourceType

@Composable
fun ProfilesScreen(
    state: ProfilesUiState,
    onImportUrl: (name: String, url: String, ageSecretKey: String?) -> Unit,
    onImportFile: (android.net.Uri) -> Unit,
    onSelect: (Profile) -> Unit,
    onUpdate: (Profile) -> Unit,
    onUpdateSubscription: (Profile, String, String?) -> Unit,
    onDelete: (Profile) -> Unit,
    onRename: (Profile, String) -> Unit,
    onValidate: (Profile) -> Unit,
    onEdit: (Profile) -> Unit,
    onOverride: (Profile) -> Unit,
    onDuplicate: (Profile) -> Unit,
    onSetAutoUpdate: (Profile, Int?) -> Unit,
    onImportClipboard: (String?, String?) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportFile(uri)
    }
    // Reads the primary clip when the user asks, so no clipboard permission is needed.
    fun clipboardText(): String? = runCatching {
        val manager = context.getSystemService(android.content.ClipboardManager::class.java)
        manager?.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)?.text?.toString()
    }.getOrNull()

    var showUrlDialog by remember { mutableStateOf(false) }
    var urlName by remember { mutableStateOf("") }
    var urlValue by remember { mutableStateOf("") }
    var urlAgeKey by remember { mutableStateOf("") }
    var subscriptionTarget by remember { mutableStateOf<Profile?>(null) }
    var subscriptionUrl by remember { mutableStateOf("") }
    var subscriptionAgeKey by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<Profile?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<Profile?>(null) }
    var switchTarget by remember { mutableStateOf<Profile?>(null) }
    var autoUpdateTarget by remember { mutableStateOf<Profile?>(null) }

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
                    text = t("配置文件"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                if (state.importing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = NativeTokens.Space.inlineGap),
                horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap)
            ) {
                Button(
                    onClick = { showUrlDialog = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(NativeTokens.Space.iconGap))
                    Text(
                        text = t("从 URL 导入"),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = {
                        filePicker.launch(
                            arrayOf("text/*", "application/octet-stream", "application/x-yaml", "application/yaml")
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(NativeTokens.Space.iconGap))
                    Text(
                        text = t("从文件导入"),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (state.loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (state.items.isEmpty()) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = NativeTokens.Space.panelGap),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(
                        text = t("还没有配置，从 URL 或本地文件导入一份 YAML。"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(NativeTokens.Space.panelPad)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        top = NativeTokens.Space.inlineGap,
                        bottom = NativeTokens.Space.floatingBarInset
                    )
                ) {
                    items(state.items, key = { it.profile.id }) { item ->
                        ProfileCard(
                            item = item,
                            busy = item.profile.id in state.busyIds,
                            onSelect = {
                                if (!item.selected) {
                                    if (state.connected) switchTarget = item.profile
                                    else onSelect(item.profile)
                                }
                            },
                            onUpdate = { onUpdate(item.profile) },
                            onUpdateSubscription = {
                                subscriptionTarget = item.profile
                                subscriptionUrl = item.profile.source.location
                                subscriptionAgeKey = item.profile.ageSecretKey.orEmpty()
                            },
                            onDelete = { deleteTarget = item.profile },
                            onRename = {
                                renameTarget = item.profile
                                renameValue = item.profile.displayName()
                            },
                            onValidate = { onValidate(item.profile) },
                            onEdit = { onEdit(item.profile) },
                            onOverride = { onOverride(item.profile) },
                            onDuplicate = { onDuplicate(item.profile) },
                            onAutoUpdate = { autoUpdateTarget = item.profile }
                        )
                    }
                }
            }
        }
    }

    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text(t("从 URL 导入")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap)) {
                    OutlinedTextField(
                        value = urlName,
                        onValueChange = { urlName = it },
                        label = { Text(t("名称（可选）")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = urlValue,
                        onValueChange = { urlValue = it },
                        label = { Text(t("订阅地址")) },
                        placeholder = { Text("https://example.com/sub.yaml") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = urlAgeKey,
                        onValueChange = { urlAgeKey = it },
                        label = { Text(t("Age 私钥（可选）")) },
                        placeholder = { Text(t("留空使用设置中的 Age 密钥")) },
                        singleLine = true
                    )
                    TextButton(
                        onClick = {
                            onImportClipboard(
                                clipboardText(),
                                urlAgeKey.trim().ifBlank { null }
                            )
                            showUrlDialog = false
                        }
                    ) { Text(t("从剪贴板导入")) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportUrl(urlName.trim(), urlValue.trim(), urlAgeKey.trim().ifBlank { null })
                        showUrlDialog = false
                        urlName = ""
                        urlValue = ""
                        urlAgeKey = ""
                    },
                    enabled = urlValue.isNotBlank()
                ) { Text(t("导入")) }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) { Text(t("取消")) }
            }
        )
    }

    subscriptionTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { subscriptionTarget = null },
            title = { Text(t("编辑订阅")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap)) {
                    OutlinedTextField(
                        value = subscriptionUrl,
                        onValueChange = { subscriptionUrl = it },
                        label = { Text(t("订阅地址")) },
                        placeholder = { Text("https://example.com/sub.yaml") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = subscriptionAgeKey,
                        onValueChange = { subscriptionAgeKey = it },
                        label = { Text(t("Age 私钥（可选）")) },
                        placeholder = { Text(t("留空使用设置中的 Age 密钥")) },
                        singleLine = true
                    )
                    Text(
                        text = t("保存后会重新下载订阅；失败时保留原有地址、密钥与内容。"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateSubscription(
                            target,
                            subscriptionUrl.trim(),
                            subscriptionAgeKey.trim().ifBlank { null }
                        )
                        subscriptionTarget = null
                    },
                    enabled = subscriptionUrl.isNotBlank()
                ) { Text(t("保存")) }
            },
            dismissButton = {
                TextButton(onClick = { subscriptionTarget = null }) { Text(t("取消")) }
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(t("重命名")) },
            text = {
                OutlinedTextField(
                    value = renameValue,
                    onValueChange = { renameValue = it },
                    label = { Text(t("名称")) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRename(target, renameValue)
                        renameTarget = null
                    },
                    enabled = renameValue.isNotBlank()
                ) { Text(t("保存")) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(t("取消")) }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(t("删除配置")) },
            text = { Text(t("确定删除「%s」？原始文件会一并删除。", target.displayName())) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target)
                        deleteTarget = null
                    }
                ) { Text(t("删除"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(t("取消")) }
            }
        )
    }

    switchTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { switchTarget = null },
            title = { Text(t("切换配置")) },
            text = { Text(t("VPN 正在运行，切换到「%s」会重新加载内核配置。", target.displayName())) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSelect(target)
                        switchTarget = null
                    }
                ) { Text(t("切换")) }
            },
            dismissButton = {
                TextButton(onClick = { switchTarget = null }) { Text(t("取消")) }
            }
        )
    }

    autoUpdateTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { autoUpdateTarget = null },
            title = { Text(t("自动更新")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap)) {
                    Text(
                        text = t("选择「%s」的刷新周期；「跟随全局」使用设置页的默认周期。", target.displayName()),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AutoUpdateOptions.forEach { (value, label) ->
                            NativeFilterChip(
                                selected = target.autoUpdateHours == value,
                                onClick = {
                                    onSetAutoUpdate(target, value)
                                    autoUpdateTarget = null
                                },
                                label = t(label)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { autoUpdateTarget = null }) { Text(t("取消")) }
            }
        )
    }
}

private val AutoUpdateOptions: List<Pair<Int?, String>> = listOf(
    null to "跟随全局",
    0 to "关闭",
    1 to "每 1 小时",
    6 to "每 6 小时",
    12 to "每 12 小时",
    24 to "每 24 小时"
)

@Composable
private fun ProfileCard(
    item: ProfileItem,
    busy: Boolean,
    onSelect: () -> Unit,
    onUpdate: () -> Unit,
    onUpdateSubscription: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onValidate: () -> Unit,
    onEdit: () -> Unit,
    onOverride: () -> Unit,
    onDuplicate: () -> Unit,
    onAutoUpdate: () -> Unit
) {
    val profile = item.profile
    val selected = item.selected
    var actionsExpanded by remember { mutableStateOf(false) }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryColor = if (selected) {
        contentColor.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    GlassCard(
        modifier = Modifier.fillMaxWidth().fluidPressable { onSelect() },
        shape = MaterialTheme.shapes.large,
        tint = if (selected) MaterialTheme.colorScheme.secondaryContainer else null,
        contentColor = contentColor
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(NativeTokens.Space.panelPad)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = profile.displayName(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Text(
                        text = t("使用中"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(NativeTokens.Radius.ribbon))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(start = NativeTokens.Space.inlineGap)
                            .size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Box {
                        IconButton(onClick = { actionsExpanded = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = t("更多操作"),
                                tint = contentColor
                            )
                        }
                        DropdownMenu(
                            expanded = actionsExpanded,
                            onDismissRequest = { actionsExpanded = false }
                        ) {
                            if (profile.source.type == ProfileSourceType.Url) {
                                MenuAction(t("更新订阅")) {
                                    actionsExpanded = false
                                    onUpdate()
                                }
                                MenuAction(t("编辑订阅")) {
                                    actionsExpanded = false
                                    onUpdateSubscription()
                                }
                                MenuAction(t("自动更新")) {
                                    actionsExpanded = false
                                    onAutoUpdate()
                                }
                            }
                            MenuAction(t("编辑配置")) {
                                actionsExpanded = false
                                onEdit()
                            }
                            MenuAction(t("覆写配置")) {
                                actionsExpanded = false
                                onOverride()
                            }
                            MenuAction(t("校验配置")) {
                                actionsExpanded = false
                                onValidate()
                            }
                            MenuAction(t("创建副本")) {
                                actionsExpanded = false
                                onDuplicate()
                            }
                            MenuAction(t("重命名")) {
                                actionsExpanded = false
                                onRename()
                            }
                            MenuAction(t("删除"), destructive = true) {
                                actionsExpanded = false
                                onDelete()
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = if (profile.source.type == ProfileSourceType.Url) {
                    t("远程订阅 · %s", profile.source.location)
                } else {
                    t("本地文件")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val updated = t(
                "更新于 %s",
                if (profile.updatedAt > 0) formatDateTime(profile.updatedAt) else t("未知")
            )
            val autoUpdate = when (val hours = profile.autoUpdateHours) {
                null -> t("自动更新：跟随全局")
                0 -> t("自动更新：关闭")
                else -> t("自动更新：每 %d 小时", hours)
            }
            Text(
                text = if (profile.source.type == ProfileSourceType.Url) {
                    val ageMark = if (profile.ageSecretKey.isNullOrBlank()) "" else " · " + t("独立 Age 密钥")
                    "$updated · $autoUpdate$ageMark"
                } else {
                    updated
                },
                style = MaterialTheme.typography.labelMedium,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            profile.subscription?.let { info ->
                val usage = if (info.total > 0) {
                    t("流量 %s / %s", formatBytes(info.used), formatBytes(info.total))
                } else {
                    t("已用流量 %s", formatBytes(info.used))
                }
                val expiry = if (info.expire > 0) {
                    " · " + t("到期 %s", formatDate(info.expire * 1000))
                } else {
                    ""
                }
                Text(
                    text = usage + expiry,
                    style = MaterialTheme.typography.labelMedium,
                    color = secondaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            profile.lastError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

        }
    }
}

@Composable
private fun MenuAction(
    label: String,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                color = if (destructive) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        },
        onClick = onClick
    )
}

