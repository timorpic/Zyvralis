package cool.swise.hoplink.mihomo

import android.util.Log
import cool.swise.hoplink.core.Core
import cool.swise.hoplink.core.CoreCallbacks

/**
 * Owns the in-process mihomo core.
 *
 * Every call here is a JNI crossing, so the surface is deliberately small:
 * lifecycle and configuration only. Proxies, connections and logs are read
 * through [MihomoApiClient] over the External Controller.
 */
object MihomoCore {

    private const val TAG = "MihomoCore"

    @Volatile
    private var started = false

    fun version(): String = runCatching { Core.version() }
        .getOrElse {
            Log.w(TAG, "read core version failed", it)
            ""
        }

    /**
     * Starts the core against an established TUN file descriptor.
     *
     * @return null on success, otherwise a message describing the failure.
     */
    fun start(
        fd: Int,
        configPath: String,
        controllerAddress: String,
        controllerSecret: String,
        protect: (Int) -> Boolean
    ): String? {
        val callbacks = object : CoreCallbacks {
            override fun protect(fd: Int): Boolean = protect(fd)
        }
        val options = """
            {"stack":"gvisor","address":"172.19.0.1/30,fdfe:dcba:9876::1/126","dns":"172.19.0.2","mtu":9000}
        """.trimIndent()

        val error = Core.startTun(callbacks, fd.toLong(), configPath, options)
        if (error.isNullOrEmpty()) {
            Core.startController(controllerAddress, controllerSecret)
            started = true
            return null
        }
        Log.e(TAG, "start core failed: $error")
        return error
    }

    fun stop() {
        if (!started) return
        runCatching {
            Core.stopLogs()
            Core.stopTun()
            Core.shutdown()
        }.onFailure { Log.w(TAG, "stop core failed", it) }
        started = false
    }

    fun reloadConfig(configPath: String): String? =
        Core.reloadConfig(configPath).ifEmpty { null }

    fun validateConfig(configPath: String): String? =
        Core.validateConfig(configPath).ifEmpty { null }

    fun setMode(mode: String): String? = Core.setMode(mode).ifEmpty { null }

    fun subscribeLogs(onLog: (level: String, payload: String) -> Unit) {
        Core.subscribeLogs { level, payload -> onLog(level, payload) }
    }
}
