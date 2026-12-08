package cool.swise.zyvralis.ui.feature.rules

import cool.swise.zyvralis.i18n.t

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.zyvralis.data.repository.RuleUi
import cool.swise.zyvralis.data.repository.RulesRepository
import cool.swise.zyvralis.service.ProxyVpnService
import cool.swise.zyvralis.service.VpnState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val RuleTypes = listOf(
    "DOMAIN", "DOMAIN-SUFFIX", "DOMAIN-KEYWORD", "IP-CIDR", "IP-CIDR6",
    "GEOIP", "GEOSITE", "PROCESS-NAME", "MATCH"
)

data class RulesUiState(
    val connected: Boolean = false,
    val loading: Boolean = true,
    val rules: List<RuleUi> = emptyList(),
    val query: String = "",
    val type: String? = null,
    val toggling: Set<Int> = emptySet(),
    val message: String? = null
) {
    val types: List<String>
        get() {
            val present = rules.map { it.type }.distinct()
            val ordered = RuleTypes.filter { known -> present.any { it.equals(known, true) } }
            val extra = present.filterNot { type -> RuleTypes.any { it.equals(type, true) } }
            return ordered + extra
        }

    val visibleRules: List<RuleUi>
        get() {
            val text = query.trim()
            return rules.filter { rule ->
                (text.isEmpty() ||
                    rule.payload.contains(text, true) ||
                    rule.proxy.contains(text, true) ||
                    rule.type.contains(text, true)) &&
                    (type == null || rule.type.equals(type, true))
            }
        }
}

@HiltViewModel
class RulesViewModel @Inject constructor(
    private val repository: RulesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RulesUiState())
    val uiState: StateFlow<RulesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            ProxyVpnService.state.collect { state ->
                val connected = state == VpnState.Connected
                _uiState.update {
                    it.copy(connected = connected, rules = if (connected) it.rules else emptyList())
                }
                if (connected) load() else _uiState.update { it.copy(loading = false) }
            }
        }
    }

    fun load() {
        if (!_uiState.value.connected) return
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            repository.load()
                .onSuccess { rules ->
                    _uiState.update { it.copy(rules = rules, loading = false) }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(loading = false, message = e.message ?: t("读取规则失败"))
                    }
                }
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun onTypeChange(value: String?) {
        _uiState.update { it.copy(type = value) }
    }

    fun setDisabled(rule: RuleUi, disabled: Boolean) {
        if (rule.index in _uiState.value.toggling) return
        viewModelScope.launch {
            _uiState.update { it.copy(toggling = it.toggling + rule.index) }
            repository.setDisabled(rule.index, disabled)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            rules = state.rules.map {
                                if (it.index == rule.index) it.copy(disabled = disabled) else it
                            }
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(message = e.message ?: t("切换规则失败")) }
                }
            _uiState.update { it.copy(toggling = it.toggling - rule.index) }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
