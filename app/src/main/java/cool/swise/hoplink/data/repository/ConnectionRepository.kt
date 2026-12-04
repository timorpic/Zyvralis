package cool.swise.hoplink.data.repository

import android.content.Context
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.mihomo.ConnectionEntry
import cool.swise.hoplink.mihomo.MihomoApiClient
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

data class ConnectionUi(
    val id: String,
    val appName: String,
    val packageName: String?,
    val host: String,
    val destinationIp: String,
    val destinationPort: Int,
    val sourceIp: String,
    val network: String,
    val upload: Long,
    val download: Long,
    val chains: List<String>,
    val rule: String,
    val rulePayload: String,
    val startedAt: Long
) {
    val target: String
        get() = host.ifBlank { destinationIp }.ifBlank { "—" }

    val chainLabel: String
        get() = chains.joinToString(" → ").ifBlank { "—" }

    val ruleLabel: String
        get() = listOf(rule, rulePayload).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "—" }
}

@Singleton
class ConnectionRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsStore,
    private val api: MihomoApiClient
) {

    suspend fun load(): Result<List<ConnectionUi>> = runCatching {
        configure()
        api.connections().connections.map { it.toUi() }
    }

    suspend fun close(id: String): Result<Unit> = runCatching {
        configure()
        api.closeConnection(id)
    }

    suspend fun closeAll(): Result<Unit> = runCatching {
        configure()
        api.closeAllConnections()
    }

    private suspend fun configure() {
        api.configure(settings.ensureControllerPort(), settings.ensureControllerSecret())
    }

    private fun ConnectionEntry.toUi(): ConnectionUi {
        val (packageName, appName) = resolveApp(metadata.processPath)
        val started = runCatching { Instant.parse(start).toEpochMilli() }.getOrDefault(0L)
        return ConnectionUi(
            id = id,
            appName = appName,
            packageName = packageName,
            host = metadata.host,
            destinationIp = metadata.destinationIp,
            destinationPort = metadata.destinationPort,
            sourceIp = metadata.sourceIp,
            network = metadata.network,
            upload = upload,
            download = download,
            chains = chains,
            rule = rule,
            rulePayload = rulePayload,
            startedAt = started
        )
    }

    /**
     * Android reports the process cmdline (usually the package name) for app
     * traffic; resolve it to a user-facing label when the package is installed.
     */
    private fun resolveApp(processPath: String): Pair<String?, String> {
        val candidate = processPath.substringBefore(':')
        if (candidate.contains('.') && !candidate.contains('/') && candidate.isNotBlank()) {
            val pm = context.packageManager
            val info = runCatching { pm.getApplicationInfo(candidate, 0) }.getOrNull()
            if (info != null) {
                val label = runCatching { pm.getApplicationLabel(info).toString() }.getOrNull()
                return candidate to (label ?: candidate)
            }
            return null to candidate
        }
        return null to processPath.substringAfterLast('/').ifBlank { "未知应用" }
    }
}