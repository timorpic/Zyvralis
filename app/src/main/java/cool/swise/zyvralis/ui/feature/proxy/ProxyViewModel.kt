package cool.swise.zyvralis.ui.feature.proxy

import cool.swise.zyvralis.i18n.t

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.zyvralis.data.repository.ProxyGroupUi
import cool.swise.zyvralis.data.repository.ProxyNodeUi
import cool.swise.zyvralis.data.repository.ProxyGroupRepository
import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.service.ProxyVpnService
import cool.swise.zyvralis.service.VpnState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProxyUiState(
    val connected: Boolean = false,
    val loading: Boolean = false,
    val groups: List<ProxyGroupUi> = emptyList(),
    val query: String = "",
    val region: String? = null,
    val sortByDelay: Boolean = false,
    val hideUnavailable: Boolean = false,
    val expanded: Set<String> = emptySet(),
    val testingGroups: Set<String> = emptySet(),
    val testingAll: Boolean = false,
    val message: String? = null
) {
    val knownRegions: List<String>
        get() = groups
            .flatMap { group -> group.nodes.mapNotNull { Regions.infer(it.name) } }
            .distinct()
            .sorted()

    val visibleGroups: List<ProxyGroupUi>
        get() {
            val trimmed = query.trim()
            val result = mutableListOf<ProxyGroupUi>()
            for (group in groups) {
                var candidate = if (trimmed.isEmpty() || group.name.contains(trimmed, true)) {
                    group
                } else {
                    group.copy(nodes = group.nodes.filter { it.name.contains(trimmed, true) })
                }

                region?.let { wanted ->
                    candidate = candidate.copy(
                        nodes = candidate.nodes.filter { Regions.infer(it.name) == wanted }
                    )
                }
                if (hideUnavailable) {
                    candidate = candidate.copy(nodes = candidate.nodes.filter { it.alive })
                }

                if (candidate.nodes.isEmpty()) continue
                if (sortByDelay) {
                    candidate = candidate.copy(nodes = sortNodes(candidate.nodes))
                }
                result.add(candidate)
            }
            return result
        }
}

private fun sortNodes(nodes: List<ProxyNodeUi>): List<ProxyNodeUi> =
    nodes.sortedWith(compareBy({ it.delay ?: Int.MAX_VALUE }, { it.name }))

@HiltViewModel
class ProxyViewModel @Inject constructor(
    private val repository: ProxyGroupRepository,
    private val settings: SettingsStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProxyUiState())
    val uiState: StateFlow<ProxyUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            ProxyVpnService.state.collect { state ->
                val connected = state == VpnState.Connected
                _uiState.update { it.copy(connected = connected, groups = if (connected) it.groups else emptyList()) }
                if (connected) load() else _uiState.update { it.copy(loading = false) }
            }
        }
        viewModelScope.launch {
            ProxyVpnService.lastError.collect { error ->
                if (error != null) _uiState.update { it.copy(message = error) }
            }
        }
        viewModelScope.launch {
            settings.hideUnavailableNodes.collect { hidden ->
                _uiState.update { it.copy(hideUnavailable = hidden) }
            }
        }
    }

    fun onHideUnavailableToggle() {
        viewModelScope.launch {
            settings.setHideUnavailableNodes(!_uiState.value.hideUnavailable)
        }
    }

    fun load() {
        if (!_uiState.value.connected) return
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            repository.loadProxyGroups()
                .onSuccess { groups ->
                    _uiState.update { it.copy(groups = groups, loading = false) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            message = error.message ?: t("读取策略组失败")
                        )
                    }
                }
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun onRegionChange(value: String?) {
        _uiState.update { it.copy(region = value) }
    }

    fun onSortToggle() {
        _uiState.update { it.copy(sortByDelay = !it.sortByDelay) }
    }

    fun onGroupToggle(name: String) {
        _uiState.update { state ->
            val expanded = state.expanded.toMutableSet()
            if (!expanded.add(name)) expanded.remove(name)
            state.copy(expanded = expanded)
        }
    }

    fun onSelectNode(group: String, node: String) {
        viewModelScope.launch {
            repository.selectNode(group, node)
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("切换节点失败")) }
                }
            load()
        }
    }

    fun onTestGroup(name: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(testingGroups = it.testingGroups + name) }
            repository.testGroup(name)
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("测速失败")) }
                }
            _uiState.update { it.copy(testingGroups = it.testingGroups - name) }
            load()
        }
    }

    fun onTestAll() {
        if (_uiState.value.testingAll) return
        viewModelScope.launch {
            _uiState.update { it.copy(testingAll = true) }
            repository.testAllGroups()
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("测速失败")) }
                }
            _uiState.update { it.copy(testingAll = false) }
            load()
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
