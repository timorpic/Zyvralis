package cool.swise.hoplink.ui.feature.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.hoplink.data.repository.ProfileRepository
import cool.swise.hoplink.mihomo.Profile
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
    val text: String = "",
    val dirty: Boolean = false,
    val query: String = "",
    val matchCount: Int = 0,
    val validating: Boolean = false,
    val saving: Boolean = false,
    val check: EditorCheck? = null,
    val message: String? = null
)

@HiltViewModel
class YamlEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ProfileRepository
) : ViewModel() {

    private val profileId: String = savedStateHandle.get<String>("profileId").orEmpty()
    private var profile: Profile? = null
    private var original: String = ""

    private val _uiState = MutableStateFlow(YamlEditorUiState())
    val uiState: StateFlow<YamlEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val target = repository.profile(profileId)
                target to target?.let { repository.readContent(it) }
            }
            val target = loaded.first
            val content = loaded.second
            if (target == null || content == null) {
                _uiState.update {
                    it.copy(loading = false, message = "配置文件不存在")
                }
                return@launch
            }
            profile = target
            original = content
            _uiState.update {
                it.copy(
                    loading = false,
                    profileName = target.name,
                    isSubscription = target.source.type ==
                        cool.swise.hoplink.mihomo.ProfileSourceType.Url,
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
                matchCount = countMatches(value, it.query)
            )
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update {
            it.copy(query = value, matchCount = countMatches(it.text, value))
        }
    }

    fun validate() {
        val state = _uiState.value
        val target = profile ?: return
        if (state.validating) return
        viewModelScope.launch {
            _uiState.update { it.copy(validating = true, check = null) }
            val result = repository.validateContent(target, state.text)
            _uiState.update {
                it.copy(
                    validating = false,
                    check = result.fold(
                        onSuccess = { EditorCheck(true, "配置有效，内核已通过校验") },
                        onFailure = { e -> EditorCheck(false, e.message ?: "校验失败") }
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
            val result = repository.saveContent(target, state.text)
            result
                .onSuccess {
                    original = state.text
                    _uiState.update {
                        it.copy(
                            saving = false,
                            dirty = false,
                            check = EditorCheck(true, "已保存"),
                            message = "已保存"
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(saving = false, message = e.message ?: "保存失败")
                    }
                }
        }
    }

    fun restoreBackup() {
        val target = profile ?: return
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
                                check = EditorCheck(true, "已恢复上次保存前的版本"),
                                message = "已恢复备份"
                            )
                        }
                    } else {
                        _uiState.update { it.copy(saving = false, message = "读取配置失败") }
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(saving = false, message = e.message ?: "恢复失败")
                    }
                }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun countMatches(text: String, query: String): Int {
        val needle = query.trim()
        if (needle.isEmpty()) return 0
        var count = 0
        var index = text.indexOf(needle, ignoreCase = true)
        while (index >= 0) {
            count++
            index = text.indexOf(needle, index + needle.length, ignoreCase = true)
        }
        return count
    }
}
