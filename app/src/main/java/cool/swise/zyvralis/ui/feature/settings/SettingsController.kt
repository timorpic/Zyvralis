package cool.swise.zyvralis.ui.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.data.repository.MetaField
import cool.swise.zyvralis.data.repository.MetaFields
import cool.swise.zyvralis.design.theme.NativeTokens
import cool.swise.zyvralis.i18n.t

@Composable
internal fun AgeKeyContent(
    state: SettingsUiState,
    secret: String,
    onSecretChange: (String) -> Unit,
    onGenerate: (Boolean) -> Unit,
    onSave: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    var viewedKey by remember { mutableStateOf<Pair<String, String>?>(null) }

    Text(
        text = t("用于解密 age 加密的配置与提供者；私钥只保存在本机。"),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    FilledTonalButton(
        onClick = { onGenerate(false) },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.filledTonalButtonColors()
    ) { Text(t("生成 X25519")) }
    Spacer(Modifier.height(4.dp))
    FilledTonalButton(
        onClick = { onGenerate(true) },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.filledTonalButtonColors()
    ) { Text(t("生成 MLKEM768-X25519")) }
    state.ageKeyPair?.let { pair ->
        Spacer(Modifier.height(NativeTokens.Space.inlineGap))
        AgeKeyRow(t("私钥"), pair.secretKey, clipboard) {
            viewedKey = t("私钥") to pair.secretKey
        }
        AgeKeyRow(t("公钥"), pair.publicKey, clipboard) {
            viewedKey = t("公钥") to pair.publicKey
        }
    }
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    OutlinedTextField(
        value = secret,
        onValueChange = onSecretChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(t("age-secret-key")) },
        minLines = 2,
        shape = MaterialTheme.shapes.medium
    )
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    Button(
        onClick = { onSave(secret) },
        modifier = Modifier.fillMaxWidth(),
        enabled = secret.trim() != state.ageSecretKey
    ) { Text(t("保存密钥")) }

    viewedKey?.let { (title, value) ->
        TextValueDialog(
            title = title,
            value = value,
            clipboard = clipboard,
            onDismiss = { viewedKey = null }
        )
    }
}

@Composable
private fun AgeKeyRow(
    title: String,
    value: String,
    clipboard: ClipboardManager?,
    onView: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onView) { Text(t("查看")) }
        IconButton(
            onClick = { clipboard?.setPrimaryClip(ClipData.newPlainText(title, value)) }
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = t("复制"),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** Shows a long value on one line that can be dragged sideways and selected. */
@Composable
private fun TextValueDialog(
    title: String,
    value: String,
    clipboard: ClipboardManager?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                SelectionContainer {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    clipboard?.setPrimaryClip(ClipData.newPlainText(title, value))
                    onDismiss()
                }
            ) { Text(t("复制")) }
            TextButton(onClick = onDismiss) { Text(t("关闭弹窗")) }
        }
    )
}

@Composable
internal fun ControllerTlsContent(
    state: SettingsUiState,
    draft: Map<String, String>,
    portText: String,
    onPortTextChange: (String) -> Unit,
    onDraftChange: (Map<String, String>) -> Unit,
    onSavePort: (Int) -> Unit,
    onImport: (Uri, Boolean) -> Unit,
    onEditLong: (MetaField) -> Unit
) {
    val certPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { onImport(it, false) } }
    val keyPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { onImport(it, true) } }

    Text(
        text = t("在明文控制器之外额外监听一个 TLS 端口；证书和私钥保存在本机。"),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(4.dp))
    StatusRow(
        title = t("证书"),
        value = if (state.controllerTlsCertificate) t("已导入") else t("未导入"),
        valueColor = if (state.controllerTlsCertificate) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.error
        }
    )
    StatusRow(
        title = t("私钥"),
        value = if (state.controllerTlsPrivateKey) t("已导入") else t("未导入"),
        valueColor = if (state.controllerTlsPrivateKey) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.error
        }
    )
    if (state.controllerTlsCertificate && state.controllerTlsPrivateKey) {
        StatusRow(
            title = t("证书与私钥"),
            value = if (state.controllerTlsValid) t("匹配") else t("不匹配"),
            valueColor = if (state.controllerTlsValid) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            }
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap)) {
        FilledTonalButton(
            onClick = { certPicker.launch(arrayOf("*/*")) },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.filledTonalButtonColors()
        ) { Text(t("导入证书")) }
        FilledTonalButton(
            onClick = { keyPicker.launch(arrayOf("*/*")) },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.filledTonalButtonColors()
        ) { Text(t("导入私钥")) }
    }
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    OutlinedTextField(
        value = portText,
        onValueChange = { value -> onPortTextChange(value.filter { it.isDigit() }.take(5)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(t("TLS 端口（留空关闭）")) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    Button(
        onClick = { onSavePort(portText.toIntOrNull() ?: 0) },
        modifier = Modifier.fillMaxWidth(),
        enabled = (portText.isBlank() || portText.toIntOrNull()?.let { it in 1024..65535 } == true) &&
            (portText.toIntOrNull() ?: 0) != state.controllerTlsPort
    ) { Text(t("保存 TLS 端口")) }
    Spacer(Modifier.height(2.dp))
    Text(
        text = t("端口与证书在下次连接生效；明文控制器仍按现有设置监听。"),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    HorizontalDivider(
        modifier = Modifier.padding(vertical = NativeTokens.Space.inlineGap),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
    Text(
        text = t("控制器 CORS"),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(Modifier.height(NativeTokens.Space.inlineGap))
    MetaFieldList(
        fields = ControllerCorsIds.mapNotNull { id -> MetaFields.all.firstOrNull { it.id == id } },
        draft = draft,
        onDraftChange = onDraftChange,
        onEditLong = onEditLong
    )
}
