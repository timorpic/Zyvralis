package cool.swise.zyvralis.ui.feature.providers

import cool.swise.zyvralis.i18n.t

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.zyvralis.data.repository.ProviderItem
import cool.swise.zyvralis.data.repository.ProvidersRepository
import cool.swise.zyvralis.data.repository.busyKey
import cool.swise.zyvralis.service.ProxyVpnService
import cool.swise.zyvralis.service.VpnState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProvidersUiState(
    val loading: Boolean = true,
    val connected: Boolean = false,
    val proxyProviders: List<ProviderItem> = emptyList(),
    val ruleProviders: List<ProviderItem> = emptyList(),
    val busyNames: Set<String> = emptySet(),
    val message: String? = null
)

@HiltViewModel
class ProvidersViewModel @Inject constructor(
    private val repository: ProvidersRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProvidersUiState())
    val uiState: StateFlow<ProvidersUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            ProxyVpnService.state.collect { state ->
                val connected = state == VpnState.Connected
                val wasConnected = _uiState.value.connected
                _uiState.update {
                    it.copy(
                        connected = connected,
                        loading = connected && it.proxyProviders.isEmpty() && it.ruleProviders.isEmpty()
                    )
                }
                if (connected && !wasConnected) refresh()
                if (!connected) {
                    _uiState.update {
                        it.copy(proxyProviders = emptyList(), ruleProviders = emptyList())
                    }
                }
            }
        }
    }

    fun refresh() {
        val connected = ProxyVpnService.state.value == VpnState.Connected
        _uiState.update { it.copy(connected = connected, loading = connected) }
        if (!connected) return
        viewModelScope.launch {
            runCatching { repository.load() }
                .onSuccess { snapshot ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            proxyProviders = snapshot.proxyProviders,
                            ruleProviders = snapshot.ruleProviders
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(loading = false, message = error.message ?: t("读取提供者失败"))
                    }
                }
        }
    }

    fun update(item: ProviderItem) {
        if (item.busyKey in _uiState.value.busyNames) return
        markBusy(item, true)
        viewModelScope.launch {
            runCatching { repository.update(item) }
                .onSuccess { refresh() }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("提供者更新失败")) }
                }
                .also { markBusy(item, false) }
        }
    }

    fun healthCheck(item: ProviderItem) {
        if (item.isRule || item.busyKey in _uiState.value.busyNames) return
        markBusy(item, true)
        viewModelScope.launch {
            runCatching { repository.healthCheck(item) }
                .onSuccess { _uiState.update { it.copy(message = t("提供者测速完成")) } }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: t("测速失败")) }
                }
                .also { markBusy(item, false) }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun markBusy(item: ProviderItem, busy: Boolean) {
        _uiState.update {
            it.copy(
                busyNames = if (busy) {
                    it.busyNames + item.busyKey
                } else {
                    it.busyNames - item.busyKey
                }
            )
        }
    }
}
