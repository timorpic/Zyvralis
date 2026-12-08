package cool.swise.zyvralis.data.repository

import cool.swise.zyvralis.i18n.t

import android.content.Context
import android.content.Intent
import android.net.VpnService
import cool.swise.zyvralis.data.settings.SessionSummary
import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.mihomo.MihomoApiClient
import cool.swise.zyvralis.mihomo.GeoDataInstaller
import cool.swise.zyvralis.mihomo.MihomoConfigManager
import cool.swise.zyvralis.mihomo.MihomoCore
import cool.swise.zyvralis.mihomo.Profile
import cool.swise.zyvralis.service.ProxyVpnService
import cool.swise.zyvralis.service.VpnState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** The selected strategy group and its current node, as reported by the core. */
data class ActiveStrategy(val group: String, val node: String, val delay: Int?)

/** Everything the home screen renders; every field comes from the core. */
data class KernelSnapshot(
    val state: VpnState = VpnState.Stopped,
    val version: String = "",
    val mode: String = "rule",
    val profile: Profile? = null,
    val strategies: List<ActiveStrategy> = emptyList(),
    val uploadTotal: Long = 0,
    val downloadTotal: Long = 0,
    val sessionStartedAt: Long? = null,
    val connectionCount: Int = 0,
    val networkLabel: String = "",
    val localIp: String = "",
    val gateway: String = "",
    val error: String? = null
)

@Singleton
class ProxyRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsStore,
    private val api: MihomoApiClient,
    private val configManager: MihomoConfigManager,
    private val geoData: GeoDataInstaller,
    private val runtimeConfig: RuntimeConfigFactory
) {

    val state: Flow<VpnState> = ProxyVpnService.state
    val lastError: Flow<String?> = ProxyVpnService.lastError
    val mode: Flow<String> = settings.proxyMode
    val lastSession: Flow<SessionSummary?> = settings.lastSession

    suspend fun activeProfile(): Profile? = withContext(Dispatchers.IO) {
        val id = settings.selectedProfileId.first() ?: return@withContext null
        configManager.listProfiles().firstOrNull { it.id == id }
    }

    /** Ensures at least one selectable profile exists before the first start. */
    suspend fun ensureBootstrapProfile() {
        val profiles = configManager.listProfiles()
        if (profiles.isEmpty()) {
            val created = configManager.ensureBootstrapProfile()
            settings.setSelectedProfile(created.id)
            return
        }
        if (settings.selectedProfileId.first() == null) {
            settings.setSelectedProfile(profiles.first().id)
        }
    }

    /** Non-null when the app still has to ask the user for VPN consent. */
    fun vpnPermissionIntent(): Intent? = VpnService.prepare(context)

    /** Mixed port written into the runtime config, independent of the system proxy. */
    private var activeMixedPort: Int = 0

    suspend fun start(): Result<Unit> = runCatching {
        val profile = activeProfile() ?: error(t("请先导入并选择配置"))

        geoData.ensure(configManager.homeDirectory).getOrThrow()

        val port = settings.ensureControllerPort()
        val secret = settings.ensureControllerSecret()
        val current = settings.snapshot.first()
        val ipv6 = current.ipv6
        val systemProxy = current.systemProxy
        val customMixedPort = current.mixedPort.takeIf { it in 1024..65535 }
        val systemProxyPort = if (systemProxy) {
            customMixedPort ?: settings.ensureSystemProxyPort()
        } else {
            0
        }
        val mixedPort = customMixedPort ?: systemProxyPort.takeIf { it > 0 }
        val ageSecretKey = profile.ageSecretKey?.takeIf { it.isNotBlank() } ?: current.ageSecretKey

        MihomoCore.setAgeSecretKey(ageSecretKey)?.let { error(it) }
        val runtime = runtimeConfig.prepare(profile, mixedPort)

        val controllerHost = if (current.controllerLanAccess) "0.0.0.0" else "127.0.0.1"
        val tlsPort = current.controllerTlsPort.takeIf { it in 1024..65535 }
        val (certificate, privateKey) = configManager.controllerTlsFiles()
        val tlsValid = certificate != null && privateKey != null &&
            MihomoCore.validateTlsKeyPair(
                certificate.absolutePath,
                privateKey.absolutePath
            ) == null
        val tlsAddress = if (tlsPort != null && tlsValid) {
            "$controllerHost:$tlsPort"
        } else {
            null
        }
        val (corsOrigins, corsPrivate) = configManager.controllerCors(runtime)
        val corsJson = buildJsonObject {
            put("allowOrigins", JsonArray(corsOrigins.map { JsonPrimitive(it) }))
            put("allowPrivateNetwork", corsPrivate)
        }.toString()

        context.startForegroundService(
            ProxyVpnService.startIntent(
                context = context,
                configPath = runtime.absolutePath,
                controllerPort = port,
                controllerSecret = secret,
                controllerHost = controllerHost,
                controllerTlsAddress = tlsAddress,
                controllerCertificate = certificate?.absolutePath,
                controllerPrivateKey = privateKey?.absolutePath,
                controllerCorsJson = corsJson,
                ageSecretKey = ageSecretKey,
                ipv6 = ipv6,
                splitTunnelMode = current.splitTunnelMode,
                splitTunnelPackages = current.splitTunnelApps,
                tunStack = current.tunStack,
                bypassPrivateNetwork = current.bypassPrivateNetwork,
                dnsHijacking = current.dnsHijacking,
                allowBypass = current.allowBypass,
                httpProxyPort = systemProxyPort,
                dynamicNotification = current.dynamicNotification,
                mtu = current.tunMtu,
                udpTimeout = current.tunUdpTimeout
            )
        )
        activeMixedPort = mixedPort ?: 0
        Unit
    }

    fun stop() {
        activeMixedPort = 0
        context.startService(ProxyVpnService.stopIntent(context))
    }

    /** Persists the totals of the session that just ended. */
    suspend fun recordLastSession(snapshot: KernelSnapshot) {
        val started = snapshot.sessionStartedAt ?: return
        settings.setLastSession(
            SessionSummary(
                startedAt = started,
                durationMs = (System.currentTimeMillis() - started).coerceAtLeast(0),
                upload = snapshot.uploadTotal,
                download = snapshot.downloadTotal
            )
        )
    }

    /** Restarts the running core so settings written into the runtime config take effect. */
    suspend fun restart(): Result<Unit> = runCatching {
        if (ProxyVpnService.state.value != VpnState.Connected) error(t("内核未运行"))
        stop()
        withTimeout(15_000) {
            ProxyVpnService.state.first { it == VpnState.Stopped || it == VpnState.Failed }
        }
        start().getOrThrow()
    }

    suspend fun snapshot(): KernelSnapshot {
        val state = ProxyVpnService.state.value
        val profile = activeProfile()
        val error = ProxyVpnService.lastError.value

        val net = networkDetails()
        if (state != VpnState.Connected) {
            return KernelSnapshot(
                state = state,
                mode = settings.proxyMode.first(),
                profile = profile,
                networkLabel = net.first,
                localIp = net.second,
                gateway = net.third,
                error = error
            )
        }


        return try {
            val proxies = api.proxies()
            val connections = api.connections()
            KernelSnapshot(
                state = state,
                version = api.version(),
                mode = api.config().mode,
                profile = profile,
                strategies = findActiveStrategies(proxies),
                uploadTotal = connections.uploadTotal,
                downloadTotal = connections.downloadTotal,
                sessionStartedAt = ProxyVpnService.sessionStartedAt.value,
                connectionCount = connections.connections.size,
                networkLabel = net.first,
                localIp = net.second,
                gateway = net.third,
                error = error
            )
        } catch (e: Exception) {
            KernelSnapshot(
                state = state,
                mode = settings.proxyMode.first(),
                profile = profile,
                sessionStartedAt = ProxyVpnService.sessionStartedAt.value,
                networkLabel = net.first,
                localIp = net.second,
                gateway = net.third,
                error = e.message ?: t("读取内核状态失败")
            )
        }
    }

    /** Cumulative totals only, so the home screen can sample rates every second. */
    suspend fun trafficTotals(): Pair<Long, Long>? = runCatching {
        if (ProxyVpnService.state.value != VpnState.Connected) return@runCatching null
        val connections = api.connections()
        connections.uploadTotal to connections.downloadTotal
    }.getOrNull()

    /** Active network label, IPv4 address and default gateway. */
    private fun networkDetails(): Triple<String, String, String> {
        val manager = context.getSystemService(android.net.ConnectivityManager::class.java)
            ?: return Triple("", "", "")
        val network = manager.activeNetwork ?: return Triple("", "", "")
        val capabilities = manager.getNetworkCapabilities(network)
        val label = when {
            capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true ->
                "Wi-Fi"
            capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) == true ->
                t("移动网络")
            capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) == true ->
                t("以太网")
            else -> t("未知网络")
        }
        val link = manager.getLinkProperties(network)
        val local = link?.linkAddresses
            ?.firstOrNull { it.address is java.net.Inet4Address }
            ?.address?.hostAddress.orEmpty()
        val gateway = link?.routes
            ?.firstOrNull { it.isDefaultRoute && it.gateway is java.net.Inet4Address }
            ?.gateway?.hostAddress.orEmpty()
        return Triple(label, local, gateway)
    }

    suspend fun setMode(mode: String): Result<Unit> = runCatching {
        api.setMode(mode)
        settings.setProxyMode(mode)
    }

    /** Re-applies the selected profile's runtime config to the running core. */
    suspend fun reloadProfile(): Result<Unit> = runCatching {
        check(ProxyVpnService.state.value == VpnState.Connected) { t("内核未运行") }
        val profile = activeProfile() ?: error(t("未选择配置"))
        // Reuse the ports the tunnel was established with: the VpnService system
        // proxy is fixed at connect time, so reloading must not unbind it.
        val mixedPort = activeMixedPort.takeIf { it > 0 }
        val current = settings.snapshot.first()
        val ageSecretKey = profile.ageSecretKey?.takeIf { it.isNotBlank() } ?: current.ageSecretKey
        MihomoCore.setAgeSecretKey(ageSecretKey)?.let { error(it) }
        val runtime = runtimeConfig.prepare(profile, mixedPort)

        MihomoCore.reloadConfig(runtime.absolutePath)?.let { error(it) }
    }

    private fun findActiveStrategies(
        proxies: Map<String, cool.swise.zyvralis.mihomo.ProxyEntry>
    ): List<ActiveStrategy> =
        proxies.entries
            .filter { (_, entry) -> entry.isGroup }
            .mapNotNull { (groupName, entry) ->
                val nodeName = entry.now ?: return@mapNotNull null
                ActiveStrategy(groupName, nodeName, proxies[nodeName]?.latestDelay)
            }
            .take(MAX_STRATEGIES)

    private companion object {
        const val MAX_STRATEGIES = 3
    }

}
