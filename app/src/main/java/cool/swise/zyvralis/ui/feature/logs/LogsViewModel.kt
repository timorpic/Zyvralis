package cool.swise.zyvralis.ui.feature.logs

import cool.swise.zyvralis.i18n.t

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.zyvralis.data.repository.LogEntry
import cool.swise.zyvralis.data.repository.LogRepository
import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.service.ProxyVpnService
import cool.swise.zyvralis.service.VpnState
import cool.swise.zyvralis.common.formatClock
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LogsUiState(
    val connected: Boolean = false,
    val streaming: Boolean = false,
    /** User intent for the stream while the page is open. */
    val streamEnabled: Boolean = true,
    val level: String = "info",
    val query: String = "",
    val entries: List<LogEntry> = emptyList(),
    val autoScroll: Boolean = true,
    val message: String? = null
) {
    val visibleEntries: List<LogEntry>
        get() {
            val text = query.trim()
            return if (text.isEmpty()) entries
            else entries.filter { it.payload.contains(text, ignoreCase = true) }
        }
}

@HiltViewModel
class LogsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: LogRepository,
    private val settings: SettingsStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(LogsUiState())
    val uiState: StateFlow<LogsUiState> = _uiState.asStateFlow()

    /** The stream only runs while the page is resumed and enabled. */
    private var visible = false

    /** The level filter must match the kernel's configured level before streaming. */
    private var levelReady = false

    init {
        viewModelScope.launch {
            val level = settings.logLevel.first()
            _uiState.update { it.copy(level = level) }
            levelReady = true
            syncStream()
        }
        viewModelScope.launch {
            repository.logs.collect { entries ->
                _uiState.update { it.copy(entries = entries) }
            }
        }
        viewModelScope.launch {
            repository.connected.collect { streaming ->
                _uiState.update { it.copy(streaming = streaming) }
            }
        }
        viewModelScope.launch {
            ProxyVpnService.state.collect { state ->
                _uiState.update { it.copy(connected = state == VpnState.Connected) }
                syncStream()
            }
        }
    }

    fun setVisible(value: Boolean) {
        if (visible == value) return
        visible = value
        syncStream()
    }

    fun toggleStreaming() {
        _uiState.update { it.copy(streamEnabled = !it.streamEnabled) }
        syncStream()
    }

    private fun syncStream() {
        if (!levelReady) return
        val state = _uiState.value
        if (visible && state.connected && state.streamEnabled) {
            repository.start(state.level)
        } else {
            repository.stop()
        }
    }

    fun setLevel(level: String) {
        if (_uiState.value.level == level) return
        _uiState.update { it.copy(level = level) }
        syncStream()
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun toggleAutoScroll() {
        _uiState.update { it.copy(autoScroll = !it.autoScroll) }
    }

    fun clear() {
        repository.clear()
    }

    /** Writes the current buffer to a shareable file. */
    suspend fun export(): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val entries = _uiState.value.entries
            if (entries.isEmpty()) error(t("暂无日志可导出"))
            val dir = File(context.filesDir, "exports").apply { mkdirs() }
            val file = File(dir, "zyvralis-log-${System.currentTimeMillis()}.txt")
            file.writeText(
                entries.joinToString("\n") { entry ->
                    "${formatClock(entry.receivedAt)} [${entry.level}] ${entry.payload}"
                }
            )
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    override fun onCleared() {
        repository.stop()
        super.onCleared()
    }
}
