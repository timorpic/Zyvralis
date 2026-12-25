package cool.swise.zyvralis.ui.feature.connections

import cool.swise.zyvralis.i18n.t

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.zyvralis.data.repository.ConnectionRepository
import cool.swise.zyvralis.data.repository.ConnectionUi
import cool.swise.zyvralis.service.ProxyVpnService
import cool.swise.zyvralis.service.VpnState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ConnectionSort(val label: String) {
    Started("连接时间"),
    Download("下载"),
    Upload("上传")
}

data class ConnectionsUiState(
    val connected: Boolean = false,
    val loading: Boolean = true,
    val items: List<ConnectionUi> = emptyList(),
    val query: String = "",
    val appFilter: String? = null,
    val ruleFilter: String? = null,
    val chainFilter: String? = null,
    val sort: ConnectionSort = ConnectionSort.Started,
    val now: Long = System.currentTimeMillis(),
    val detail: ConnectionUi? = null,
    val message: String? = null
) {
    val apps: List<String>
        get() = items.map { it.appLabel }.distinct().sorted()

    val rules: List<String>
        get() = items.map { it.ruleLabel }.distinct().sorted()

    val chains: List<String>
        get() = items.flatMap { it.chains }.distinct().sorted()

    val visibleItems: List<ConnectionUi>
        get() {
            val text = query.trim()
            val filtered = items.filter { item ->
                (text.isEmpty() ||
                    item.host.contains(text, true) ||
                    item.destinationIp.contains(text, true) ||
                    item.appLabel.contains(text, true) ||
                    item.ruleLabel.contains(text, true)) &&
                    (appFilter == null || item.appLabel == appFilter) &&
                    (ruleFilter == null || item.ruleLabel == ruleFilter) &&
                    (chainFilter == null || item.chains.contains(chainFilter))
            }
            return when (sort) {
                ConnectionSort.Started -> filtered.sortedByDescending { it.startedAt }
                ConnectionSort.Download -> filtered.sortedByDescending { it.download }
                ConnectionSort.Upload -> filtered.sortedByDescending { it.upload }
            }
        }
}

@HiltViewModel
class ConnectionsViewModel @Inject constructor(
    private val repository: ConnectionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConnectionsUiState())
    val uiState: StateFlow<ConnectionsUiState> = _uiState.asStateFlow()

    private var pollJob: Job? = null

    init {
        viewModelScope.launch {
            ProxyVpnService.state.collect { state ->
                val connected = state == VpnState.Connected
                _uiState.update {
                    it.copy(
                        connected = connected,
                        items = if (connected) it.items else emptyList(),
                        loading = if (connected) it.loading else false
                    )
                }
                if (!connected) stopPolling()
            }
        }
    }

    fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (true) {
                if (_uiState.value.connected) {
                    try {
                        repository.connectionsStream(STREAM_INTERVAL_MS).collect { items ->
                            _uiState.update { state ->
                                state.copy(
                                    items = items,
                                    loading = false,
                                    now = System.currentTimeMillis()
                                )
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.update {
                            it.copy(
                                loading = false,
                                message = e.message ?: t("读取连接失败")
                            )
                        }
                    }
                }
                delay(RECONNECT_DELAY_MS)
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    fun refresh() {
        viewModelScope.launch { refreshNow() }
    }

    private suspend fun refreshNow() {
        repository.load()
            .onSuccess { items ->
                _uiState.update { state ->
                    state.copy(
                        items = items,
                        loading = false,
                        now = System.currentTimeMillis()
                    )
                }
            }
            .onFailure { error ->
                _uiState.update {
                    it.copy(
                        loading = false,
                        message = error.message ?: t("读取连接失败")
                    )
                }
            }
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun setAppFilter(value: String?) {
        _uiState.update { it.copy(appFilter = value) }
    }

    fun setRuleFilter(value: String?) {
        _uiState.update { it.copy(ruleFilter = value) }
    }

    fun setChainFilter(value: String?) {
        _uiState.update { it.copy(chainFilter = value) }
    }

    fun setSort(value: ConnectionSort) {
        _uiState.update { it.copy(sort = value) }
    }

    fun showDetail(item: ConnectionUi) {
        _uiState.update { it.copy(detail = item) }
    }

    fun dismissDetail() {
        _uiState.update { it.copy(detail = null) }
    }

    fun close(id: String) {
        viewModelScope.launch {
            repository.close(id)
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("关闭连接失败")) } }
            refresh()
        }
    }

    fun closeAll() {
        viewModelScope.launch {
            repository.closeAll()
                .onSuccess { _uiState.update { it.copy(message = t("已关闭全部连接")) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("关闭连接失败")) } }
            refresh()
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }

    private companion object {
        const val STREAM_INTERVAL_MS = 1000L
        const val RECONNECT_DELAY_MS = 2000L
    }
}
