package cool.swise.zyvralis.ui.feature.home

import cool.swise.zyvralis.i18n.t

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.zyvralis.data.repository.KernelSnapshot
import cool.swise.zyvralis.data.settings.SessionSummary
import cool.swise.zyvralis.data.repository.ProxyRepository
import cool.swise.zyvralis.mihomo.TrafficResponse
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

data class HomeUiState(
    val snapshot: KernelSnapshot = KernelSnapshot(),
    val lastSession: SessionSummary? = null,
    val uploadRate: Long = 0,
    val downloadRate: Long = 0,
    /** Per-second (download, upload) samples for the activity chart, oldest first. */
    val rateHistory: List<Pair<Long, Long>> = emptyList(),
    val isRefreshing: Boolean = false,
    val pendingPermission: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: ProxyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var pollJob: Job? = null

    /** Polling runs only while the screen is resumed. */
    private var visible = false

    init {
        viewModelScope.launch {
            repository.state.collect { state ->
                val previous = _uiState.value.snapshot.state
                val last = _uiState.value.snapshot
                if ((state == VpnState.Stopped || state == VpnState.Failed) &&
                    previous == VpnState.Connected
                ) {
                    repository.recordLastSession(last)
                }
                refresh()
                if (state == VpnState.Connected && visible) startPolling() else stopPolling()
            }
        }
        viewModelScope.launch {
            repository.lastSession.collect { summary ->
                _uiState.update { it.copy(lastSession = summary) }
            }
        }
        viewModelScope.launch {
            repository.lastError.collect { error ->
                if (error != null) _uiState.update { it.copy(message = error) }
            }
        }
        viewModelScope.launch {
            runCatching { repository.ensureBootstrapProfile() }
                .onFailure { e ->
                    _uiState.update { it.copy(message = e.message ?: t("读取配置失败")) }
                }
            refreshNow()
        }
    }

    fun setVisible(value: Boolean) {
        if (visible == value) return
        visible = value
        if (value) {
            refresh()
            startPolling()
        } else {
            stopPolling()
        }
    }

    fun refresh() {
        viewModelScope.launch { refreshNow() }
    }

    private suspend fun refreshNow() {
        _uiState.update { it.copy(isRefreshing = true) }
        val snapshot = repository.snapshot()
        _uiState.update { state ->
            if (snapshot.state == VpnState.Connected) {
                state.copy(snapshot = snapshot, isRefreshing = false)
            } else {
                state.copy(
                    snapshot = snapshot,
                    uploadRate = 0,
                    downloadRate = 0,
                    rateHistory = emptyList(),
                    isRefreshing = false
                )
            }
        }
    }

    fun onToggle() {
        val state = _uiState.value.snapshot.state
        when (state) {
            VpnState.Stopped, VpnState.Failed -> requestStart()
            VpnState.Connected -> repository.stop()
            VpnState.Starting, VpnState.Stopping -> Unit
        }
    }

    private fun requestStart() {
        if (repository.vpnPermissionIntent() != null) {
            _uiState.update { it.copy(pendingPermission = true) }
            return
        }
        startNow()
    }

    /** Called after the user answers the system VPN consent dialog. */
    fun onPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(pendingPermission = false) }
        if (granted) {
            startNow()
        } else {
            _uiState.update { it.copy(message = t("未授予 VPN 权限")) }
        }
    }

    private fun startNow() {
        viewModelScope.launch {
            repository.start()
                .onFailure { e ->
                    _uiState.update { it.copy(message = e.message ?: t("启动失败")) }
                }
            refresh()
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun isConnected(): Boolean = ProxyVpnService.state.value == VpnState.Connected

    private fun startPolling() {
        if (!isConnected() || pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            launch { collectTraffic() }
            launch {
                while (isConnected()) {
                    delay(SNAPSHOT_INTERVAL_MS)
                    if (!isConnected()) break
                    refreshNow()
                }
            }
        }
    }

    /** Collects the core's per-second traffic stream, reconnecting after failures. */
    private suspend fun collectTraffic() {
        while (isConnected()) {
            try {
                repository.trafficStream().collect { traffic -> applyTraffic(traffic) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The core may still be starting or restarting; retry below.
            }
            if (!isConnected()) return
            delay(RECONNECT_DELAY_MS)
        }
    }

    private fun applyTraffic(traffic: TrafficResponse) {
        _uiState.update { state ->
            state.copy(
                snapshot = state.snapshot.copy(
                    uploadTotal = traffic.upTotal,
                    downloadTotal = traffic.downTotal,
                    sessionStartedAt = ProxyVpnService.sessionStartedAt.value
                ),
                uploadRate = traffic.up,
                downloadRate = traffic.down,
                rateHistory = (state.rateHistory + (traffic.down to traffic.up))
                    .takeLast(HISTORY_SIZE)
            )
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }

    private companion object {
        const val SNAPSHOT_INTERVAL_MS = 15_000L
        const val RECONNECT_DELAY_MS = 2_000L
        const val HISTORY_SIZE = 60
    }
}
