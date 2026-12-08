package cool.swise.zyvralis.ui.feature.editor

import cool.swise.zyvralis.design.theme.NativeTokens
import cool.swise.zyvralis.i18n.t

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cool.swise.zyvralis.design.theme.snackbarAboveFloatingBar
import cool.swise.zyvralis.design.theme.successColor
import cool.swise.zyvralis.design.theme.syntaxLiteralColor
import cool.swise.zyvralis.design.theme.syntaxStringColor
import cool.swise.zyvralis.design.theme.warningColor

private val EditorTextStyle: TextStyle = NativeTokens.Type.caption.copy(
    fontFamily = FontFamily.Monospace,
    lineHeight = 20.sp
)

private val KeyPattern = Regex("^(\\s*(?:-\\s+)?)([A-Za-z0-9_.\\-]+)(\\s*:)")
private val QuotedPattern = Regex("\"[^\"]*\"|'[^']*'")
private val LiteralPattern = Regex("\\b(true|false|null|\\d+(?:\\.\\d+)?)\\b")

@Composable
fun YamlEditorScreen(
    state: YamlEditorUiState,
    onTextChange: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onNextMatch: () -> Unit,
    onPreviousMatch: () -> Unit,
    onValidate: () -> Unit,
    onSave: () -> Unit,
    onRestoreBackup: () -> Unit,
    onMessageShown: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var fieldValue by remember { mutableStateOf(TextFieldValue(state.text)) }
    val scrollState = rememberScrollState()
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    LaunchedEffect(state.text) {
        if (fieldValue.text != state.text) {
            fieldValue = TextFieldValue(state.text, TextFieldValue(state.text).selection)
        }
    }

    LaunchedEffect(state.navigationTick) {
        if (state.navigationTick == 0) return@LaunchedEffect
        val rawOffset = state.matchOffsets.getOrNull(state.currentMatch) ?: return@LaunchedEffect
        val offset = rawOffset.coerceAtMost(fieldValue.text.length)
        val length = state.query.trim().length
        val end = (offset + length).coerceAtMost(fieldValue.text.length)
        fieldValue = fieldValue.copy(selection = TextRange(offset, end))
        layoutResult?.let { layout ->
            val line = layout.getLineForOffset(offset)
            scrollState.animateScrollTo(layout.getLineTop(line).toInt())
        }
    }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    val keyColor = MaterialTheme.colorScheme.primary
    val commentColor = MaterialTheme.colorScheme.onSurfaceVariant
    val stringColor = syntaxStringColor()
    val literalColor = syntaxLiteralColor()
    val matchBackground = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
    val highlighter = remember(state.query, keyColor, commentColor, stringColor, literalColor, matchBackground) {
        YamlHighlighter(
            query = state.query,
            keyColor = keyColor,
            commentColor = commentColor,
            stringColor = stringColor,
            literalColor = literalColor,
            matchBackground = matchBackground
        )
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
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NativeTokens.Space.inlineGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = t("返回"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.isOverride) {
                            t("覆写 · %s", state.profileName)
                        } else {
                            state.profileName.ifEmpty { t("YAML 编辑器") }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (state.dirty) t("有未保存的修改") else t("已与文件同步"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.dirty) {
                            warningColor()
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                if (state.validating || state.saving) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(horizontal = NativeTokens.Space.inlineGap)
                            .size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    IconButton(onClick = onValidate, enabled = !state.loading) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = t("校验配置"),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onRestoreBackup, enabled = !state.loading) {
                        Icon(
                            imageVector = if (state.isOverride) Icons.Filled.Refresh else Icons.Filled.Restore,
                            contentDescription = if (state.isOverride) t("重新载入") else t("恢复备份"),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onSave, enabled = !state.loading && state.dirty) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = t("保存"),
                            tint = if (state.dirty) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        )
                    }
                }
            }

            if (state.isSubscription && !state.isOverride) {
                Text(
                    text = t("该配置来自订阅，下次订阅更新会覆盖这里的修改。"),
                    style = MaterialTheme.typography.labelMedium,
                    color = warningColor(),
                    modifier = Modifier.padding(horizontal = NativeTokens.Space.page)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NativeTokens.Space.page),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(t("查找")) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
                Text(
                    text = if (state.matchCount == 0) {
                        ""
                    } else {
                        "${state.currentMatch + 1} / ${state.matchCount}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = NativeTokens.Space.inlineGap)
                )
                IconButton(onClick = onPreviousMatch, enabled = state.matchCount > 0) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = t("上一处"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onNextMatch, enabled = state.matchCount > 0) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = t("下一处"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.padding(horizontal = NativeTokens.Space.inlineGap),
                horizontalArrangement = Arrangement.spacedBy(NativeTokens.Space.inlineGap)
            ) {
                TextButton(onClick = {
                    fieldValue = applyIndent(fieldValue)
                    onTextChange(fieldValue.text)
                }) { Text(t("缩进")) }
                TextButton(onClick = {
                    fieldValue = applyUnindent(fieldValue)
                    onTextChange(fieldValue.text)
                }) { Text(t("取消缩进")) }
            }

            state.check?.let { check ->
                Text(
                    text = check.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (check.ok) successColor() else MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NativeTokens.Space.page, vertical = 4.dp)
                        .background(
                            if (check.ok) {
                                successColor().copy(alpha = 0.10f)
                            } else {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.10f)
                            },
                            MaterialTheme.shapes.small
                        )
                        .padding(NativeTokens.Space.inlineGap)
                )
            }

            if (state.loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = NativeTokens.Space.inlineGap, vertical = NativeTokens.Space.inlineGap)
                        .padding(bottom = NativeTokens.Space.floatingBarInset)
                ) {
                    LineNumbers(fieldValue.text)
                    BasicTextField(
                        value = fieldValue,
                        onValueChange = { updated ->
                            fieldValue = updated
                            onTextChange(updated.text)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = NativeTokens.Space.inlineGap),
                        textStyle = EditorTextStyle.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        visualTransformation = highlighter,
                        onTextLayout = { layoutResult = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun LineNumbers(text: String) {
    val lines = text.count { it == '\n' } + 1
    // Thousands of Text nodes would re-measure on every keystroke; large
    // configs get the plain editor without a gutter.
    if (lines > MAX_LINE_NUMBERS) return
    Column {
        repeat(lines) { index ->
            Text(
                text = "${index + 1}",
                style = EditorTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

private fun applyIndent(value: TextFieldValue): TextFieldValue {
    val edit = indentLines(value.text, value.selection.start, value.selection.end)
    return TextFieldValue(edit.text, TextRange(edit.selectionStart, edit.selectionEnd))
}

private fun applyUnindent(value: TextFieldValue): TextFieldValue {
    val edit = unindentLines(value.text, value.selection.start, value.selection.end)
    return TextFieldValue(edit.text, TextRange(edit.selectionStart, edit.selectionEnd))
}

private const val MAX_LINE_NUMBERS = 2_000

private class YamlHighlighter(
    private val query: String,
    private val keyColor: Color,
    private val commentColor: Color,
    private val stringColor: Color,
    private val literalColor: Color,
    private val matchBackground: Color
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val builder = AnnotatedString.Builder(text)
        // Regex styling on very large subscriptions would run on every keystroke;
        // past this size only search matches are highlighted.
        if (text.length <= MAX_STYLED_LENGTH) {
            var lineStart = 0
            while (lineStart <= text.length) {
                val newline = text.text.indexOf('\n', lineStart)
                val lineEnd = if (newline < 0) text.length else newline
                styleLine(builder, text.text, lineStart, lineEnd)
                if (newline < 0) break
                lineStart = newline + 1
            }
        }
        highlightMatches(builder, text.text)
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }

    private fun styleLine(
        builder: AnnotatedString.Builder,
        text: String,
        lineStart: Int,
        lineEnd: Int
    ) {
        val line = text.substring(lineStart, lineEnd)
        val trimmed = line.trimStart()
        if (trimmed.startsWith("#")) {
            builder.addStyle(
                SpanStyle(color = commentColor, fontStyle = FontStyle.Italic),
                lineStart,
                lineEnd
            )
            return
        }
        val commentIndex = line.indexOf(" #")
        val contentEnd = if (commentIndex >= 0) lineStart + commentIndex else lineEnd
        if (commentIndex >= 0) {
            builder.addStyle(
                SpanStyle(color = commentColor, fontStyle = FontStyle.Italic),
                lineStart + commentIndex,
                lineEnd
            )
        }
        KeyPattern.find(line)?.let { match ->
            val group = match.groups[2] ?: return@let
            builder.addStyle(
                SpanStyle(color = keyColor),
                lineStart + group.range.first,
                lineStart + group.range.last + 1
            )
        }
        QuotedPattern.findAll(line).forEach { match ->
            if (match.range.first < contentEnd - lineStart) {
                builder.addStyle(
                    SpanStyle(color = stringColor),
                    lineStart + match.range.first,
                    lineStart + match.range.last + 1
                )
            }
        }
        LiteralPattern.findAll(line).forEach { match ->
            if (match.range.first < contentEnd - lineStart) {
                builder.addStyle(
                    SpanStyle(color = literalColor),
                    lineStart + match.range.first,
                    lineStart + match.range.last + 1
                )
            }
        }
    }

    private companion object {
        const val MAX_STYLED_LENGTH = 200_000
    }

    private fun highlightMatches(builder: AnnotatedString.Builder, text: String) {
        val needle = query.trim()
        if (needle.isEmpty()) return
        var index = text.indexOf(needle, ignoreCase = true)
        while (index >= 0) {
            builder.addStyle(
                SpanStyle(background = matchBackground),
                index,
                index + needle.length
            )
            index = text.indexOf(needle, index + needle.length, ignoreCase = true)
        }
    }
}
