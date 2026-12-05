package cool.swise.hoplink.ui.feature.home

import cool.swise.hoplink.i18n.t

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.hoplink.data.repository.KernelSnapshot
import cool.swise.hoplink.data.settings.SessionSummary
import cool.swise.hoplink.data.repository.ProxyRepository
import cool.swise.hoplink.service.ProxyVpnService
import cool.swise.hoplink.service.VpnState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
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

    /** Previous cumulative totals and their timestamp, for rate calculation. */
    private var lastTotals: Pair<Long, Long>? = null
    private var lastTotalsAt = 0L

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
        val now = System.currentTimeMillis()
        val connected = snapshot.state == VpnState.Connected
        var uploadRate = 0L
        var downloadRate = 0L
        val previous = lastTotals
        if (connected && previous != null) {
            val elapsed = now - lastTotalsAt
            if (elapsed > 0) {
                uploadRate = (snapshot.uploadTotal - previous.first).coerceAtLeast(0) * 1000 / elapsed
                downloadRate =
                    (snapshot.downloadTotal - previous.second).coerceAtLeast(0) * 1000 / elapsed
            }
        }
        if (connected) {
            lastTotals = snapshot.uploadTotal to snapshot.downloadTotal
            lastTotalsAt = now
        } else {
            lastTotals = null
            lastTotalsAt = 0
        }
        _uiState.update {
            it.copy(
                snapshot = snapshot,
                uploadRate = uploadRate,
                downloadRate = downloadRate,
                rateHistory = if (connected) {
                    (it.rateHistory + (downloadRate to uploadRate)).takeLast(HISTORY_SIZE)
                } else {
                    emptyList()
                },
                isRefreshing = false
            )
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

    fun onModeSelected(mode: String) {
        viewModelScope.launch {
            repository.setMode(mode)
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("切换模式失败")) } }
            refresh()
        }
    }

    fun onUpdateSubscription() {
        viewModelScope.launch {
            repository.reloadProfile()
                .onSuccess { _uiState.update { it.copy(message = t("配置已重新加载")) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message ?: t("重载失败")) } }
            refresh()
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            var tick = 0
            while (true) {
                // Rates only need the cumulative totals; the full snapshot is
                // heavier, so it runs every third second.
                if (tick % FULL_REFRESH_TICKS == 0) refreshNow() else refreshTraffic()
                tick++
                if (_uiState.value.snapshot.state != VpnState.Connected) break
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    /** Samples totals only, keeping the rate rows fresh without re-reading everything. */
    private suspend fun refreshTraffic() {
        val totals = repository.trafficTotals() ?: return
        val now = System.currentTimeMillis()
        val previous = lastTotals
        var uploadRate = 0L
        var downloadRate = 0L
        if (previous != null) {
            val elapsed = now - lastTotalsAt
            if (elapsed > 0) {
                uploadRate = (totals.first - previous.first).coerceAtLeast(0) * 1000 / elapsed
                downloadRate = (totals.second - previous.second).coerceAtLeast(0) * 1000 / elapsed
            }
        }
        lastTotals = totals
        lastTotalsAt = now
        _uiState.update {
            it.copy(
                snapshot = it.snapshot.copy(
                    uploadTotal = totals.first,
                    downloadTotal = totals.second,
                    sessionStartedAt = ProxyVpnService.sessionStartedAt.value
                ),
                uploadRate = uploadRate,
                downloadRate = downloadRate,
                rateHistory = (it.rateHistory + (downloadRate to uploadRate))
                    .takeLast(HISTORY_SIZE)
            )
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
        // Paused sampling must not count as elapsed time on resume.
        lastTotals = null
        lastTotalsAt = 0
    }

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }

    private companion object {
        const val POLL_INTERVAL_MS = 1_000L
        const val FULL_REFRESH_TICKS = 3
        const val HISTORY_SIZE = 60
    }
}
