package cool.swise.hoplink.ui.feature.logs

import cool.swise.hoplink.i18n.t

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cool.swise.hoplink.data.repository.LogEntry
import cool.swise.hoplink.data.repository.LogRepository
import cool.swise.hoplink.service.ProxyVpnService
import cool.swise.hoplink.service.VpnState
import cool.swise.hoplink.ui.common.formatClock
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LogsUiState(
    val connected: Boolean = false,
    val streaming: Boolean = false,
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
    private val repository: LogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LogsUiState())
    val uiState: StateFlow<LogsUiState> = _uiState.asStateFlow()

    /** The stream only runs while the screen is resumed. */
    private var visible = false

    init {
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
                val connected = state == VpnState.Connected
                _uiState.update { it.copy(connected = connected) }
                if (connected && visible) {
                    repository.start(_uiState.value.level)
                } else {
                    repository.stop()
                }
            }
        }
    }

    fun setVisible(value: Boolean) {
        if (visible == value) return
        visible = value
        if (value && _uiState.value.connected) {
            repository.start(_uiState.value.level)
        } else if (!value) {
            repository.stop()
        }
    }

    fun setLevel(level: String) {
        if (_uiState.value.level == level) return
        _uiState.update { it.copy(level = level) }
        if (_uiState.value.connected && visible) {
            repository.start(level)
        }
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
            val file = File(dir, "hoplink-log-${System.currentTimeMillis()}.txt")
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
