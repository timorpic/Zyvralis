package cool.swise.hoplink.data.repository

import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.mihomo.ConnectionEntry
import cool.swise.hoplink.mihomo.MihomoApiClient
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

data class ConnectionUi(
    val id: String,
    val appName: String,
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
        val process = metadata.processPath
        val started = runCatching { Instant.parse(start).toEpochMilli() }.getOrDefault(0L)
        return ConnectionUi(
            id = id,
            appName = process.substringAfterLast('/').ifBlank { "未知应用" },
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
}
