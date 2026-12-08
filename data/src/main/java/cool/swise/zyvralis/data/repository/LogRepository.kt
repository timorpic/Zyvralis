package cool.swise.zyvralis.data.repository

import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.mihomo.MihomoLogClient
import cool.swise.zyvralis.service.ProxyVpnService
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.WebSocket

data class LogEntry(
    val id: Long,
    val level: String,
    val payload: String,
    val receivedAt: Long
)

@Singleton
class LogRepository @Inject constructor(
    private val settings: SettingsStore
) {

    private val client = MihomoLogClient()
    // A failing stream must not reach the default handler: that kills the process.
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )
    private val sequence = AtomicLong(0)

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    @Volatile
    private var active = false

    @Volatile
    private var currentLevel = "info"

    private var job: Job? = null
    private var socket: WebSocket? = null

    /** Starts streaming at [level]; a running stream at another level is restarted. */
    fun start(level: String) {
        if (active && currentLevel == level) return
        stop()
        active = true
        currentLevel = level

        job = scope.launch {
            while (active) {
                val live = ProxyVpnService.controllerEndpoint.value
                val port = live?.port ?: settings.ensureControllerPort()
                val secret = live?.secret ?: settings.ensureControllerSecret()
                // Any stream failure reconnects; it must never reach the scope.
                runCatching { streamOnce(port, secret, level) }
                if (active) delay(RECONNECT_DELAY_MS)
            }
        }
    }

    fun stop() {
        active = false
        job?.cancel()
        job = null
        socket?.let { client.close(it) }
        socket = null
        _connected.value = false
    }

    fun clear() {
        _logs.value = emptyList()
    }

    private suspend fun streamOnce(port: Int, secret: String, level: String) {
        suspendCancellableCoroutine<Unit> { continuation ->
            val finished = java.util.concurrent.atomic.AtomicBoolean(false)
            val ws = client.connect(
                port = port,
                secret = secret,
                level = level,
                onOpen = { _connected.value = true },
                onFrame = { type, payload ->
                    val entry = LogEntry(
                        id = sequence.incrementAndGet(),
                        level = type.ifBlank { "info" },
                        payload = payload,
                        receivedAt = System.currentTimeMillis()
                    )
                    _logs.update { current ->
                        (current + entry).takeLast(MAX_ENTRIES)
                    }
                },
                onClosed = {
                    _connected.value = false
                    // OkHttp can report a failure and a close for one socket;
                    // resuming twice throws and used to crash the app.
                    if (finished.compareAndSet(false, true) && continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }
            )
            socket = ws
            continuation.invokeOnCancellation {
                client.close(ws)
                socket = null
            }
        }
    }

    private companion object {
        const val MAX_ENTRIES = 2000
        const val RECONNECT_DELAY_MS = 2000L
    }
}
