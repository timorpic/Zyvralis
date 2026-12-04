package cool.swise.hoplink.ui.feature.home

import cool.swise.hoplink.i18n.t

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.hoplink.data.repository.KernelSnapshot
import cool.swise.hoplink.data.settings.SessionSummary
import cool.swise.hoplink.data.repository.ProxyRepository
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
        _uiState.update { it.copy(snapshot = snapshot, isRefreshing = false) }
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
            while (true) {
                refreshNow()
                if (_uiState.value.snapshot.state != VpnState.Connected) break
                delay(POLL_INTERVAL_MS)
            }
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
        const val POLL_INTERVAL_MS = 3_000L
    }
}
