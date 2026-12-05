package cool.swise.hoplink.data.repository

import cool.swise.hoplink.i18n.t

import android.content.Context
import android.content.Intent
import android.net.VpnService
import cool.swise.hoplink.data.settings.SessionSummary
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.mihomo.MihomoApiClient
import cool.swise.hoplink.mihomo.GeoDataInstaller
import cool.swise.hoplink.mihomo.MihomoConfigManager
import cool.swise.hoplink.mihomo.MihomoCore
import cool.swise.hoplink.mihomo.Profile
import cool.swise.hoplink.service.ProxyVpnService
import cool.swise.hoplink.service.VpnState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout

/** The selected strategy group and its current node, as reported by the core. */
data class ActiveStrategy(val group: String, val node: String, val delay: Int?)

/** A selectable or automatic node inside a strategy group. */
data class ProxyNodeUi(
    val name: String,
    val type: String,
    val delay: Int?,
    val selected: Boolean,
    val alive: Boolean
)

/** A strategy group as reported by the core. */
data class ProxyGroupUi(
    val name: String,
    val type: String,
    val current: String,
    val delay: Int?,
    val nodes: List<ProxyNodeUi>,
    val isSelector: Boolean
) {
    val isAutomatic: Boolean
        get() = type.equals("URLTest", true) ||
            type.equals("Fallback", true) ||
            type.equals("LoadBalance", true)
}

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
    private val logRepository: LogRepository
) {

    val state: Flow<VpnState> = ProxyVpnService.state
    val lastError: Flow<String?> = ProxyVpnService.lastError
    val mode: Flow<String> = settings.proxyMode
    val lastSession: Flow<SessionSummary?> = settings.lastSession

    suspend fun activeProfile(): Profile? {
        val id = settings.selectedProfileId.first() ?: return null
        return configManager.listProfiles().firstOrNull { it.id == id }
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

    /** Port the running tunnel exposed to the system proxy, 0 when none. */
    @Volatile
    private var activeHttpProxyPort: Int = 0

    private val logScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
    )

    init {
        // Kernel logs stream for the whole session, so a log export after the
        // fact contains what happened before the logs page was opened.
        logScope.launch {
            ProxyVpnService.state.collect { state ->
                if (state == VpnState.Connected) {
                    logRepository.start(settings.logLevel.first())
                } else if (state == VpnState.Stopped || state == VpnState.Failed) {
                    logRepository.stop()
                }
            }
        }
    }

    suspend fun start(): Result<Unit> {
        val profile = activeProfile()
            ?: return Result.failure(IllegalStateException(t("请先导入并选择配置")))

        geoData.ensure(configManager.homeDirectory).getOrThrow()

        val port = settings.ensureControllerPort()
        val secret = settings.ensureControllerSecret()
        val allowLan = settings.allowLan.first()
        val ipv6 = settings.ipv6Enabled.first()
        val splitMode = settings.splitTunnelMode.first()
        val splitPackages = settings.splitTunnelApps.first()
        val tunStack = settings.tunStack.first()
        val bypassPrivateNetwork = settings.bypassPrivateNetwork.first()
        val dnsHijacking = settings.dnsHijacking.first()
        val allowBypass = settings.allowBypass.first()
        val systemProxy = settings.systemProxy.first() &&
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q
        val httpProxyPort = if (systemProxy) settings.ensureSystemProxyPort() else null

        val runtime = configManager.prepareRuntimeConfig(
            profile = profile,
            controllerPort = port,
            controllerSecret = secret,
            allowLan = allowLan,
            ipv6 = ipv6,
            logLevel = settings.logLevel.first(),
            httpProxyPort = httpProxyPort
        ).getOrElse { return Result.failure(it) }

        api.configure(port, secret)
        context.startForegroundService(
            ProxyVpnService.startIntent(
                context = context,
                configPath = runtime.absolutePath,
                controllerPort = port,
                controllerSecret = secret,
                ipv6 = ipv6,
                splitTunnelMode = splitMode,
                splitTunnelPackages = splitPackages,
                tunStack = tunStack,
                bypassPrivateNetwork = bypassPrivateNetwork,
                dnsHijacking = dnsHijacking,
                allowBypass = allowBypass,
                httpProxyPort = httpProxyPort ?: 0,
                dynamicNotification = settings.dynamicNotification.first()
            )
        )
        activeHttpProxyPort = httpProxyPort ?: 0
        return Result.success(Unit)
    }

    fun stop() {
        activeHttpProxyPort = 0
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

        configureApi()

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
        configureApi()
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
        configureApi()
        api.setMode(mode)
        settings.setProxyMode(mode)
    }

    /** Reads every strategy group and its members from the core. */
    suspend fun loadProxyGroups(): Result<List<ProxyGroupUi>> = runCatching {
        configureApi()
        val proxies = api.proxies()
        proxies.entries
            .filter { (_, entry) -> entry.isGroup }
            .map { (groupName, group) ->
                val memberNames = group.all.orEmpty()
                val nodes = memberNames.map { memberName ->
                    val member = proxies[memberName]
                    ProxyNodeUi(
                        name = memberName,
                        type = member?.type.orEmpty(),
                        delay = member?.latestDelay,
                        selected = memberName == group.now,
                        alive = member?.alive ?: true
                    )
                }
                val current = group.now.orEmpty()
                ProxyGroupUi(
                    name = groupName,
                    type = group.type,
                    current = current,
                    delay = proxies[current]?.latestDelay,
                    nodes = nodes,
                    isSelector = group.type.equals("Selector", ignoreCase = true)
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    /** Switches the selected node of a Selector group. */
    suspend fun selectNode(group: String, node: String): Result<Unit> = runCatching {
        configureApi()
        api.selectProxy(group, node)
    }

    /** Asks the core to health-check one group. */
    suspend fun testGroup(name: String): Result<Unit> = runCatching {
        configureApi()
        api.testGroupDelay(name, DELAY_TEST_URL, DELAY_TIMEOUT_MS)
    }

    /** Asks the core to health-check every group concurrently. */
    suspend fun testAllGroups(): Result<Unit> = runCatching {
        val groups = loadProxyGroups().getOrThrow()
        coroutineScope {
            groups.map { group ->
                async {
                    runCatching { api.testGroupDelay(group.name, DELAY_TEST_URL, DELAY_TIMEOUT_MS) }
                }
            }.awaitAll()
        }
        Unit
    }

    private suspend fun configureApi() {
        api.configure(settings.ensureControllerPort(), settings.ensureControllerSecret())
    }

    /** Re-applies the selected profile's runtime config to the running core. */
    suspend fun reloadProfile(): Result<Unit> = runCatching {
        check(ProxyVpnService.state.value == VpnState.Connected) { t("内核未运行") }
        val profile = activeProfile() ?: error(t("未选择配置"))
        val port = settings.ensureControllerPort()
        // Reuse the port the tunnel was established with: the VpnService system
        // proxy is fixed at connect time, so reloading must not unbind it.
        val httpProxyPort = activeHttpProxyPort.takeIf { it > 0 }
        val runtime = configManager.prepareRuntimeConfig(
            profile = profile,
            controllerPort = port,
            controllerSecret = settings.ensureControllerSecret(),
            allowLan = settings.allowLan.first(),
            ipv6 = settings.ipv6Enabled.first(),
            logLevel = settings.logLevel.first(),
            httpProxyPort = httpProxyPort
        ).getOrThrow()

        MihomoCore.reloadConfig(runtime.absolutePath)?.let { error(it) }
    }

    private fun findActiveStrategies(
        proxies: Map<String, cool.swise.hoplink.mihomo.ProxyEntry>
    ): List<ActiveStrategy> =
        proxies.entries
            .filter { (_, entry) -> entry.isGroup }
            .mapNotNull { (groupName, entry) ->
                val nodeName = entry.now ?: return@mapNotNull null
                ActiveStrategy(groupName, nodeName, proxies[nodeName]?.latestDelay)
            }
            .take(MAX_STRATEGIES)

    private companion object {
        const val DELAY_TEST_URL = "http://www.gstatic.com/generate_204"
        const val DELAY_TIMEOUT_MS = 5000
        const val MAX_STRATEGIES = 3
    }

}
