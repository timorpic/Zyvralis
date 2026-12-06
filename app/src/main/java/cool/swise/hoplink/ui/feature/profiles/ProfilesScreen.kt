package cool.swise.hoplink.ui.feature.profiles

import cool.swise.hoplink.common.formatDateTime
import cool.swise.hoplink.mihomo.displayName
import cool.swise.hoplink.i18n.t

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import cool.swise.hoplink.data.repository.ProfileItem
import cool.swise.hoplink.design.component.GlassCard
import cool.swise.hoplink.design.theme.fluidPressable
import cool.swise.hoplink.design.theme.Dimens
import cool.swise.hoplink.design.theme.snackbarAboveFloatingBar
import cool.swise.hoplink.mihomo.Profile
import cool.swise.hoplink.mihomo.ProfileSourceType

@Composable
fun ProfilesScreen(
    state: ProfilesUiState,
    onImportUrl: (name: String, url: String) -> Unit,
    onImportFile: (android.net.Uri) -> Unit,
    onSelect: (Profile) -> Unit,
    onUpdate: (Profile) -> Unit,
    onDelete: (Profile) -> Unit,
    onRename: (Profile, String) -> Unit,
    onValidate: (Profile) -> Unit,
    onEdit: (Profile) -> Unit,
    onOverride: (Profile) -> Unit,
    onDuplicate: (Profile) -> Unit,
    onImportClipboard: (String?) -> Unit,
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
    var renameTarget by remember { mutableStateOf<Profile?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<Profile?>(null) }
    var switchTarget by remember { mutableStateOf<Profile?>(null) }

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
                .padding(horizontal = Dimens.ScreenPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Dimens.ItemSpacing),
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
                    .padding(top = Dimens.SmallSpacing),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)
            ) {
                Button(
                    onClick = { showUrlDialog = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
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
                    Spacer(Modifier.width(6.dp))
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
                        .padding(top = Dimens.SectionSpacing),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(
                        text = t("还没有配置，从 URL 或本地文件导入一份 YAML。"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(Dimens.CardPadding)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        top = Dimens.SmallSpacing,
                        bottom = Dimens.FloatingBarContentPadding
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
                            onDelete = { deleteTarget = item.profile },
                            onRename = {
                                renameTarget = item.profile
                                renameValue = item.profile.displayName()
                            },
                            onValidate = { onValidate(item.profile) },
                            onEdit = { onEdit(item.profile) },
                            onOverride = { onOverride(item.profile) },
                            onDuplicate = { onDuplicate(item.profile) }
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
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.SmallSpacing)) {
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
                    TextButton(
                        onClick = {
                            onImportClipboard(clipboardText())
                            showUrlDialog = false
                        }
                    ) { Text(t("从剪贴板导入")) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportUrl(urlName.trim(), urlValue.trim())
                        showUrlDialog = false
                        urlName = ""
                        urlValue = ""
                    },
                    enabled = urlValue.isNotBlank()
                ) { Text(t("导入")) }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) { Text(t("取消")) }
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
}

@Composable
private fun ProfileCard(
    item: ProfileItem,
    busy: Boolean,
    onSelect: () -> Unit,
    onUpdate: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onValidate: () -> Unit,
    onEdit: () -> Unit,
    onOverride: () -> Unit,
    onDuplicate: () -> Unit
) {
    val profile = item.profile
    val selected = item.selected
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
    val actionColor = if (selected) contentColor else MaterialTheme.colorScheme.primary

    GlassCard(
        modifier = Modifier.fillMaxWidth().fluidPressable { onSelect() },
        shape = MaterialTheme.shapes.large,
        tint = if (selected) MaterialTheme.colorScheme.secondaryContainer else null,
        contentColor = contentColor
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Dimens.CardPadding)) {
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
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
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
            Text(
                text = t(
                    "更新于 %s",
                    if (profile.updatedAt > 0) formatDateTime(profile.updatedAt) else t("未知")
                ),
                style = MaterialTheme.typography.labelMedium,
                color = secondaryColor
            )

            profile.lastError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(Dimens.SmallSpacing))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(Dimens.SmallSpacing))
                } else {
                    if (profile.source.type == ProfileSourceType.Url) {
                        IconButton(onClick = onUpdate) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = t("更新订阅"),
                                tint = actionColor
                            )
                        }
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = t("编辑配置"),
                            tint = actionColor
                        )
                    }
                    IconButton(onClick = onValidate) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = t("校验配置"),
                            tint = actionColor
                        )
                    }
                    IconButton(onClick = onOverride) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = t("覆写配置"),
                            tint = actionColor
                        )
                    }
                    IconButton(onClick = onDuplicate) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = t("创建副本"),
                            tint = actionColor
                        )
                    }
                    IconButton(onClick = onRename) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = t("重命名"),
                            tint = actionColor
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = t("删除"),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

