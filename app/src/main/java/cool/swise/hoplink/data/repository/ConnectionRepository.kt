package cool.swise.hoplink.data.repository

import cool.swise.hoplink.i18n.t

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import android.system.OsConstants
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.mihomo.ConnectionEntry
import cool.swise.hoplink.mihomo.ConnectionMetadata
import cool.swise.hoplink.mihomo.MihomoApiClient
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

    val appLabel: String
        get() = appName.ifBlank { t("未知应用") }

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

    private val appCache = ConcurrentHashMap<String, AppIdentity>()

    /** Socket owner lookups, keyed by the local endpoint of the connection. */
    private val ownerCache = ConcurrentHashMap<String, AppIdentity>()

    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    suspend fun load(): Result<List<ConnectionUi>> = runCatching {
        configure()
        withContext(Dispatchers.IO) {
            api.connections().connections.map { it.toUi() }
        }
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
        val app = if (metadata.processPath.isNotBlank()) {
            resolveApp(metadata.processPath)
        } else {
            resolveByOwner(metadata)
        }
        val started = runCatching { Instant.parse(start).toEpochMilli() }.getOrDefault(0L)
        return ConnectionUi(
            id = id,
            appName = app.label,
            packageName = app.packageName,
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

    private data class AppIdentity(val packageName: String?, val label: String)

    /**
     * The core cannot read other apps' cmdline on modern Android, but the VPN
     * can ask the system which UID owns a socket and map it to a package.
     */
    private fun resolveByOwner(metadata: ConnectionMetadata): AppIdentity {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || metadata.sourcePort == 0) {
            return AppIdentity(null, t("未知应用"))
        }
        val key = "${metadata.sourceIp}:${metadata.sourcePort}"
        return ownerCache.getOrPut(key) { lookupOwner(metadata) }
    }

    private fun lookupOwner(metadata: ConnectionMetadata): AppIdentity {
        val unknown = AppIdentity(null, t("未知应用"))
        if (connectivity == null) return unknown
        return runCatching {
            val protocol = if (metadata.network.startsWith("udp")) {
                OsConstants.IPPROTO_UDP
            } else {
                OsConstants.IPPROTO_TCP
            }
            val local = InetSocketAddress(
                InetAddress.getByName(metadata.sourceIp),
                metadata.sourcePort
            )
            val remote = InetSocketAddress(
                InetAddress.getByName(metadata.destinationIp),
                metadata.destinationPort
            )
            val uid = connectivity.getConnectionOwnerUid(protocol, local, remote)
            if (uid <= 0) return@runCatching unknown
            val packageName = context.packageManager.getPackagesForUid(uid)
                ?.firstOrNull() ?: return@runCatching unknown
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            AppIdentity(packageName, context.packageManager.getApplicationLabel(info).toString())
        }.getOrDefault(unknown)
    }

    /**
     * Android reports the process cmdline (usually the package name, possibly
     * with a `:process` suffix) for app traffic; resolve it to a user-facing
     * label once per process name.
     */
    private fun resolveApp(processPath: String): AppIdentity {
        if (processPath.isBlank()) return AppIdentity(null, t("未知应用"))
        return appCache[processPath] ?: resolveUncached(processPath).also {
            appCache[processPath] = it
        }
    }

    private fun resolveUncached(processPath: String): AppIdentity {
        var candidate = processPath.substringBefore(':')
        if (candidate.contains('/') || !candidate.contains('.')) {
            return AppIdentity(
                null,
                processPath.substringAfterLast('/').ifBlank { t("未知应用") }
            )
        }
        val pm = context.packageManager
        while (true) {
            val info = runCatching { pm.getApplicationInfo(candidate, 0) }.getOrNull()
            if (info != null) {
                val label = runCatching { pm.getApplicationLabel(info).toString() }.getOrNull()
                return AppIdentity(candidate, label ?: candidate)
            }
            val dot = candidate.lastIndexOf('.')
            if (dot <= 0) break
            candidate = candidate.substring(0, dot)
        }
        return AppIdentity(null, processPath)
    }
}