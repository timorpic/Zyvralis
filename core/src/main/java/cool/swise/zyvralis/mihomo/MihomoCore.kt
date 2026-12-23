package cool.swise.zyvralis.mihomo

import android.util.Log
import cool.swise.zyvralis.bridge.core.AppResolver
import cool.swise.zyvralis.bridge.core.Callbacks
import cool.swise.zyvralis.bridge.core.Core
import cool.swise.zyvralis.bridge.core.LogSink
import org.json.JSONObject

/** A generated age key pair; the secret key decrypts, the public key encrypts. */
data class AgeKeyPair(val secretKey: String, val publicKey: String)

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
    fun setAppResolver(resolver: (src: String, dst: String, network: String, host: String) -> String) {
        runCatching {
            Core.setAppResolver(object : AppResolver {
                override fun resolveApp(src: String, dst: String, network: String, host: String): String =
                    resolver(src, dst, network, host)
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

    /** Generates an age key pair without starting the core. */
    fun generateAgeKey(hybrid: Boolean): Result<AgeKeyPair> = runCatching {
        val json = JSONObject(Core.generateAgeKey(hybrid))
        json.optString("error").takeIf { it.isNotEmpty() }?.let { error(it) }
        AgeKeyPair(json.getString("secretKey"), json.getString("publicKey"))
    }

    /** Decrypts an age-armored configuration file for local processing. */
    fun decryptAge(data: String, secretKey: String): Result<String> = runCatching {
        val json = JSONObject(Core.decryptAge(data, secretKey))
        json.optString("error").takeIf { it.isNotEmpty() }?.let { error(it) }
        json.getString("data")
    }

    /** Derives the recipient for an existing secret key, or null when invalid. */
    fun agePublicKey(secretKey: String): String? {
        val key = runCatching { Core.agePublicKey(secretKey) }
            .getOrElse {
                Log.w(TAG, "derive age public key failed", it)
                ""
            }
        return key.takeIf { it.isNotEmpty() && !it.startsWith("error:") }
    }

    /** Returns null when the certificate and private key form a usable pair. */
    fun validateTlsKeyPair(certPath: String, keyPath: String): String? =
        runCatching { Core.validateTLSKeyPair(certPath, keyPath) }
            .getOrElse {
                Log.w(TAG, "validate TLS key pair failed", it)
                it.message ?: "invalid TLS key pair"
            }
            .ifEmpty { null }

    /** Installs the key used to decrypt age-armored configuration files. */
    fun setAgeSecretKey(secretKey: String): String? =
        runCatching { Core.setAgeSecretKey(secretKey) }
            .getOrElse {
                Log.w(TAG, "set age secret key failed", it)
                it.message ?: "invalid age secret key"
            }
            .ifEmpty { null }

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
        controllerTlsAddress: String?,
        controllerCertificate: String?,
        controllerPrivateKey: String?,
        controllerCorsJson: String,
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

        val controllerError = Core.startController(
            controllerAddress,
            controllerSecret,
            controllerTlsAddress.orEmpty(),
            controllerCertificate.orEmpty(),
            controllerPrivateKey.orEmpty(),
            controllerCorsJson
        )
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
