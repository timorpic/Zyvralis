package cool.swise.zyvralis.ui.feature.editor

import cool.swise.zyvralis.mihomo.displayName
import cool.swise.zyvralis.i18n.t

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.zyvralis.data.repository.ProfileRepository
import cool.swise.zyvralis.mihomo.Profile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EditorCheck(val ok: Boolean, val detail: String)

data class YamlEditorUiState(
    val loading: Boolean = true,
    val profileName: String = "",
    val isSubscription: Boolean = false,
    val isOverride: Boolean = false,
    val text: String = "",
    val dirty: Boolean = false,
    val query: String = "",
    val matchOffsets: List<Int> = emptyList(),
    val currentMatch: Int = 0,
    val navigationTick: Int = 0,
    val validating: Boolean = false,
    val saving: Boolean = false,
    val check: EditorCheck? = null,
    val message: String? = null
) {
    val matchCount: Int
        get() = matchOffsets.size
}

@HiltViewModel
class YamlEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ProfileRepository
) : ViewModel() {

    private val profileId: String = savedStateHandle.get<String>("profileId").orEmpty()
    private val overrideMode: Boolean =
        savedStateHandle.get<String>("override")?.toBoolean() ?: false
    private var profile: Profile? = null
    private var original: String = ""

    private val _uiState = MutableStateFlow(YamlEditorUiState())
    val uiState: StateFlow<YamlEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val target = repository.profile(profileId)
                val base = target?.let { repository.readContent(it) }
                val content = if (overrideMode) {
                    target?.let { repository.readOverride(it) }.orEmpty()
                } else {
                    base
                }
                Triple(target, content, base != null)
            }
            val target = loaded.first
            val content = loaded.second
            val baseExists = loaded.third
            if (target == null || content == null || !baseExists) {
                _uiState.update {
                    it.copy(loading = false, message = t("配置文件不存在"))
                }
                return@launch
            }
            profile = target
            original = content
            _uiState.update {
                it.copy(
                    loading = false,
                    profileName = target.displayName(),
                    isSubscription = target.source.type ==
                        cool.swise.zyvralis.mihomo.ProfileSourceType.Url,
                    isOverride = overrideMode,
                    text = content,
                    dirty = false
                )
            }
        }
    }

    fun onTextChange(value: String) {
        _uiState.update {
            it.copy(
                text = value,
                dirty = value != original,
                matchOffsets = findMatches(value, it.query),
                currentMatch = 0,
                navigationTick = 0
            )
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update {
            it.copy(
                query = value,
                matchOffsets = findMatches(it.text, value),
                currentMatch = 0,
                navigationTick = 0
            )
        }
    }

    fun nextMatch() {
        val state = _uiState.value
        if (state.matchOffsets.isEmpty()) return
        _uiState.update {
            // The first press selects the current match, later presses advance.
            val next = if (it.navigationTick == 0) {
                it.currentMatch
            } else {
                (it.currentMatch + 1) % it.matchOffsets.size
            }
            it.copy(currentMatch = next, navigationTick = it.navigationTick + 1)
        }
    }

    fun previousMatch() {
        val state = _uiState.value
        if (state.matchOffsets.isEmpty()) return
        _uiState.update {
            val next = (it.currentMatch - 1 + it.matchOffsets.size) % it.matchOffsets.size
            it.copy(currentMatch = next, navigationTick = it.navigationTick + 1)
        }
    }

    fun validate() {
        val state = _uiState.value
        val target = profile ?: return
        if (state.validating) return
        viewModelScope.launch {
            _uiState.update { it.copy(validating = true, check = null) }
            val result = if (overrideMode) {
                repository.validateOverride(target, state.text)
            } else {
                repository.validateContent(target, state.text)
            }
            _uiState.update {
                it.copy(
                    validating = false,
                    check = result.fold(
                        onSuccess = { EditorCheck(true, t("配置有效，内核已通过校验")) },
                        onFailure = { e -> EditorCheck(false, e.message ?: t("校验失败")) }
                    )
                )
            }
        }
    }

    fun save() {
        val state = _uiState.value
        val target = profile ?: return
        if (state.saving) return
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true) }
            val result = if (overrideMode) {
                repository.saveOverride(target, state.text)
            } else {
                repository.saveContent(target, state.text)
            }
            result
                .onSuccess {
                    original = state.text
                    _uiState.update {
                        it.copy(
                            saving = false,
                            dirty = false,
                            check = EditorCheck(true, t("已保存")),
                            message = t("已保存")
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(saving = false, message = e.message ?: t("保存失败"))
                    }
                }
        }
    }

    fun restoreBackup() {
        val target = profile ?: return
        if (overrideMode) {
            // Overrides have no backup file: discard unsaved edits by reloading.
            viewModelScope.launch {
                val content = withContext(Dispatchers.IO) { repository.readOverride(target).orEmpty() }
                original = content
                _uiState.update {
                    it.copy(
                        saving = false,
                        text = content,
                        dirty = false,
                        matchOffsets = findMatches(content, it.query),
                        currentMatch = 0,
                        navigationTick = 0,
                        check = null,
                        message = t("已重新载入覆写")
                    )
                }
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true) }
            val result = repository.restorePrevious(target)
            result
                .onSuccess {
                    val content = withContext(Dispatchers.IO) { repository.readContent(target) }
                    if (content != null) {
                        original = content
                        _uiState.update {
                            it.copy(
                                saving = false,
                                text = content,
                                dirty = false,
                                matchOffsets = findMatches(content, it.query),
                                currentMatch = 0,
                                navigationTick = 0,
                                check = EditorCheck(true, t("已恢复上次保存前的版本")),
                                message = t("已恢复备份")
                            )
                        }
                    } else {
                        _uiState.update { it.copy(saving = false, message = t("读取配置失败")) }
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(saving = false, message = e.message ?: t("恢复失败"))
                    }
                }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun findMatches(text: String, query: String): List<Int> {
        val needle = query.trim()
        if (needle.isEmpty()) return emptyList()
        val result = mutableListOf<Int>()
        var index = text.indexOf(needle, ignoreCase = true)
        while (index >= 0) {
            result += index
            index = text.indexOf(needle, index + needle.length, ignoreCase = true)
        }
        return result
    }
}
