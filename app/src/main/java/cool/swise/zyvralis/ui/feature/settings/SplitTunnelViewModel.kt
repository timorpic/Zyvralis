package cool.swise.zyvralis.ui.feature.settings

import cool.swise.zyvralis.i18n.t

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.zyvralis.data.repository.SettingsRepository
import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.common.SplitTunnelMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppItem(
    val packageName: String,
    val label: String,
    val selected: Boolean,
    val system: Boolean = false
)

data class SplitTunnelUiState(
    val loading: Boolean = true,
    val mode: String = SplitTunnelMode.Off,
    val apps: List<AppItem> = emptyList(),
    val query: String = "",
    val showSystem: Boolean = false,
    val message: String? = null
) {
    val visibleApps: List<AppItem>
        get() {
            val text = query.trim()
            return apps.filter { app ->
                (showSystem || !app.system) &&
                    (text.isEmpty() ||
                        app.label.contains(text, true) ||
                        app.packageName.contains(text, true))
            }
        }

    val selectedCount: Int
        get() = apps.count { it.selected }
}

@HiltViewModel
class SplitTunnelViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val settings: SettingsStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(SplitTunnelUiState())
    val uiState: StateFlow<SplitTunnelUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) { repository.installedApps() }
            val selected = settings.splitTunnelApps.first()
            val mode = settings.splitTunnelMode.first()
            _uiState.update {
                it.copy(
                    loading = false,
                    mode = mode,
                    apps = apps.map { app ->
                        AppItem(app.packageName, app.label, app.packageName in selected, app.system)
                    }
                )
            }
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun toggleSystemApps() {
        _uiState.update { it.copy(showSystem = !it.showSystem) }
    }

    fun setMode(mode: String) {
        val state = _uiState.value
        if (mode == SplitTunnelMode.Only && state.selectedCount == 0) {
            _uiState.update { it.copy(message = t("请先选择要代理的应用")) }
            return
        }
        _uiState.update { it.copy(mode = mode) }
        persist()
    }

    fun toggleApp(packageName: String) {
        _uiState.update { state ->
            state.copy(
                apps = state.apps.map {
                    if (it.packageName == packageName) it.copy(selected = !it.selected) else it
                }
            )
        }
        val state = _uiState.value
        if (state.mode == SplitTunnelMode.Only && state.selectedCount == 0) {
            _uiState.update { it.copy(mode = SplitTunnelMode.Off) }
        }
        persist()
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun persist() {
        val state = _uiState.value
        val packages = state.apps.filter { it.selected }.map { it.packageName }.toSet()
        viewModelScope.launch {
            repository.setSplitTunnel(state.mode, packages)
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("保存失败")) } }
        }
    }
}
