package cool.swise.zyvralis.data.repository

import cool.swise.zyvralis.i18n.t

import android.content.Context
import android.net.ConnectivityManager
import android.system.OsConstants
import cool.swise.zyvralis.mihomo.ConnectionEntry
import cool.swise.zyvralis.mihomo.ConnectionMetadata
import cool.swise.zyvralis.mihomo.ConnectionOrigins
import cool.swise.zyvralis.mihomo.MihomoApiClient
import cool.swise.zyvralis.mihomo.MihomoStreamClient
import cool.swise.zyvralis.service.ProxyVpnService
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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
    private val api: MihomoApiClient,
    private val streamClient: MihomoStreamClient
) {

    private val appCache = ConcurrentHashMap<String, AppIdentity>()

    /** Socket owner lookups, keyed by the local endpoint of the connection. */
    private val ownerCache = ConcurrentHashMap<String, AppIdentity>()

    private val connectivity = context.getSystemService(ConnectivityManager::class.java)


    suspend fun load(): Result<List<ConnectionUi>> = runCatching {
        val proxyPort = ProxyVpnService.httpProxyPort
        withContext(Dispatchers.IO) {
            api.connections().connections.map { it.toUi(proxyPort) }
        }
    }

    /** Connection snapshots pushed by the core every [intervalMs] milliseconds. */
    fun connectionsStream(intervalMs: Long = 1000L): Flow<List<ConnectionUi>> =
        streamClient.connections(intervalMs)
            .map { response ->
                val proxyPort = ProxyVpnService.httpProxyPort
                response.connections.map { it.toUi(proxyPort) }
            }
            .flowOn(Dispatchers.IO)

    suspend fun close(id: String): Result<Unit> = runCatching {
        api.closeConnection(id)
    }

    suspend fun closeAll(): Result<Unit> = runCatching {
        api.closeAllConnections()
    }

    private fun ConnectionEntry.toUi(proxyPort: Int): ConnectionUi {
        val app = when {
            metadata.process.isNotBlank() -> resolveApp(metadata.process)
            metadata.processPath.isNotBlank() -> resolveApp(metadata.processPath)
            else -> resolveByOwner(metadata, proxyPort)
        }
        // DNS queries are sent by the system resolver or rewritten to the
        // virtual DNS, so no app owns the socket. Label them by purpose
        // instead of showing "unknown app".
        val appLabel = if (app.packageName == null && isDnsQueryConnection(metadata)) {
            t("DNS 查询")
        } else {
            app.label
        }
        val started = runCatching { Instant.parse(start).toEpochMilli() }.getOrDefault(0L)
        return ConnectionUi(
            id = id,
            appName = appLabel,
            packageName = app.packageName,
            host = metadata.host,
            destinationIp = metadata.destinationIp,
            destinationPort = metadata.destinationPort.toIntOrNull() ?: 0,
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
    private fun resolveByOwner(metadata: ConnectionMetadata, proxyPort: Int): AppIdentity {
        val sourcePort = metadata.sourcePort.toIntOrNull() ?: 0
        if (sourcePort == 0) {
            return AppIdentity(null, t("未知应用"))
        }
        val key = "${metadata.network}|${metadata.sourceIp}:$sourcePort|" +
            "${metadata.destinationIp}|${metadata.host}:${metadata.destinationPort}"
        ownerCache[key]?.let { return it }
        val resolved = lookupOwner(metadata, sourcePort, proxyPort)
        if (resolved.packageName != null) {
            if (ownerCache.size > 512) ownerCache.clear()
            ownerCache[key] = resolved
        }
        return resolved
    }

    private fun lookupOwner(
        metadata: ConnectionMetadata,
        sourcePort: Int,
        proxyPort: Int
    ): AppIdentity {
        val unknown = AppIdentity(null, t("未知应用"))
        if (connectivity == null || metadata.sourceIp.isBlank()) return unknown
        val protocol = if (metadata.network.startsWith("udp")) {
            OsConstants.IPPROTO_UDP
        } else {
            OsConstants.IPPROTO_TCP
        }
        val local = runCatching {
            InetSocketAddress(InetAddress.getByName(metadata.sourceIp), sourcePort)
        }.getOrNull() ?: return unknown
        val destinationPort = metadata.destinationPort.toIntOrNull() ?: 0
        val destinationHost = metadata.destinationIp.ifBlank {
            ConnectionOrigins.rawDestination(
                metadata.network,
                metadata.sourceIp,
                sourcePort,
                destinationPort,
                metadata.host
            )
        }.orEmpty()
        val remote = if (destinationHost.isNotBlank() && destinationPort > 0) {
            runCatching {
                InetSocketAddress(InetAddress.getByName(destinationHost), destinationPort)
            }.getOrNull()
        } else {
            null
        }
        val uid = runCatching {
            val direct = if (remote != null) {
                connectivity.getConnectionOwnerUid(protocol, local, remote)
            } else {
                -1
            }
            if (direct >= 0) {
                direct
            } else {
                // With the system proxy on, the socket's peer is the loopback
                // proxy rather than the destination recorded by the core.
                if (proxyPort <= 0 || !local.address.isLoopbackAddress) return@runCatching -1
                connectivity.getConnectionOwnerUid(
                    protocol,
                    local,
                    InetSocketAddress(InetAddress.getLoopbackAddress(), proxyPort)
                )
            }
        }.getOrDefault(-1)
        if (uid < 0) return unknown
        val pm = context.packageManager
        val packageName = if (uid > 0) {
            runCatching { pm.getPackagesForUid(uid)?.firstOrNull() }.getOrNull()
        } else {
            null
        }
        if (packageName != null) {
            val label = runCatching {
                val info = pm.getApplicationInfo(packageName, 0)
                pm.getApplicationLabel(info).toString()
            }.getOrNull()
            return AppIdentity(packageName, label ?: packageName)
        }
        return if (isSystemUid(uid)) AppIdentity(null, t("系统流量")) else unknown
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

/** DNS and encrypted-DNS ports, plus the app's virtual DNS addresses. */
internal fun isDnsQueryConnection(metadata: ConnectionMetadata): Boolean {
    // mihomo's own DNS upstream (DoH/DoT/DoQ/plain) is tracked as an Inner
    // connection with no process; the inner listener also marks mihomo as the
    // process, so exclude that case.
    if (metadata.type.equals("Inner", ignoreCase = true) &&
        metadata.process.isBlank() && metadata.processPath.isBlank()
    ) {
        return true
    }
    val port = metadata.destinationPort.toIntOrNull()
    if (port != null && port in DNS_PORTS) return true
    return metadata.destinationIp in VIRTUAL_DNS_IPS
}

/** System UIDs (including root) have app IDs below the first application UID. */
internal fun isSystemUid(uid: Int): Boolean = uid >= 0 && uid % 100000 < 10000

private val DNS_PORTS = setOf(53, 853, 5353)

/** The DNS addresses this app hands to the VpnService builder. */
private val VIRTUAL_DNS_IPS = setOf(
    "172.19.0.1",
    "172.19.0.2",
    "fdfe:dcba:9876::1",
    "fdfe:dcba:9876::2"
)
