package cool.swise.hoplink.mihomo

import android.util.Log
import cool.swise.hoplink.bridge.core.AppResolver
import cool.swise.hoplink.bridge.core.Callbacks
import cool.swise.hoplink.bridge.core.Core
import cool.swise.hoplink.bridge.core.LogSink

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

    /** Resolves the owning package for a raw socket endpoint pair. */
    fun setAppResolver(resolver: (src: String, dst: String, network: String) -> String) {
        runCatching {
            Core.setAppResolver(object : AppResolver {
                override fun resolveApp(src: String, dst: String, network: String): String =
                    resolver(src, dst, network)
            })
        }.onFailure { Log.w(TAG, "set app resolver failed", it) }
    }

    /** The cmfa build has no system resolver; the app must supply Android's. */
    fun setSystemDns(servers: List<String>) {
        val json = servers.joinToString(prefix = "[", postfix = "]") { "\"$it\"" }
        runCatching { Core.setSystemDNS(json) }
            .onSuccess { error ->
                if (!error.isNullOrEmpty()) Log.w(TAG, "set system dns failed: $error")
            }
            .onFailure { Log.w(TAG, "set system dns failed", it) }
    }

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
        stack: String,
        dnsTargets: String,
        mtu: Int,
        udpTimeout: Int,
        protect: (Int) -> Boolean
    ): String? {
        val callbacks = object : Callbacks {
            // gobind maps Go int to Java long.
            override fun protect(fd: Long): Boolean = protect(fd.toInt())
        }
        val options = buildString {
            append('{')
            append("\"stack\":\"").append(stack).append("\",")
            append("\"address\":\"172.19.0.1/30,fdfe:dcba:9876::1/126\",")
            append("\"dns\":\"").append(dnsTargets).append("\",")
            append("\"mtu\":").append(mtu).append(',')
            append("\"udpTimeout\":").append(udpTimeout)
            append('}')
        }

        val error = Core.startTun(callbacks, fd.toLong(), configPath, options)
        if (!error.isNullOrEmpty()) {
            Log.e(TAG, "start core failed: $error")
            runCatching {
                Core.stopTun()
                Core.shutdown()
            }
            return error
        }

        val controllerError = Core.startController(controllerAddress, controllerSecret)
        if (!controllerError.isNullOrEmpty()) {
            Log.e(TAG, "start controller failed: $controllerError")
            runCatching {
                Core.stopTun()
                Core.shutdown()
            }
            return controllerError
        }

        started = true
        return null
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
        val sink = object : LogSink {
            override fun onLog(level: String, payload: String) = onLog(level, payload)
        }
        Core.subscribeLogs(sink)
    }
}
