package cool.swise.hoplink.data.repository

import android.content.Context
import android.content.Intent
import android.net.VpnService
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.mihomo.MihomoApiClient
import cool.swise.hoplink.mihomo.MihomoConfigManager
import cool.swise.hoplink.mihomo.MihomoCore
import cool.swise.hoplink.mihomo.Profile
import cool.swise.hoplink.mihomo.ProfileSource
import cool.swise.hoplink.service.ProxyVpnService
import cool.swise.hoplink.service.VpnState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The selected strategy group and its current node, as reported by the core. */
data class ActiveStrategy(val group: String, val node: String, val delay: Int?)

/** Everything the home screen renders; every field comes from the core. */
data class KernelSnapshot(
    val state: VpnState = VpnState.Stopped,
    val version: String = "",
    val mode: String = "rule",
    val profile: Profile? = null,
    val strategy: ActiveStrategy? = null,
    val error: String? = null
)

@Singleton
class ProxyRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsStore,
    private val api: MihomoApiClient,
    private val configManager: MihomoConfigManager
) {

    val state: Flow<VpnState> = ProxyVpnService.state
    val lastError: Flow<String?> = ProxyVpnService.lastError
    val mode: Flow<String> = settings.proxyMode

    val profiles: Flow<List<Profile>> = settings.selectedProfileId.map {
        configManager.listProfiles().sortedByDescending { profile -> profile.updatedAt }
    }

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

    suspend fun start(): Result<Unit> {
        val profile = activeProfile()
            ?: return Result.failure(IllegalStateException("请先导入并选择配置"))

        val port = settings.ensureControllerPort()
        val secret = settings.ensureControllerSecret()
        val allowLan = settings.allowLan.first()
        val ipv6 = settings.ipv6Enabled.first()

        val runtime = configManager.prepareRuntimeConfig(
            profile = profile,
            controllerPort = port,
            controllerSecret = secret,
            allowLan = allowLan,
            ipv6 = ipv6
        ).getOrElse { return Result.failure(it) }

        api.configure(port, secret)
        context.startForegroundService(
            ProxyVpnService.startIntent(
                context = context,
                configPath = runtime.absolutePath,
                controllerPort = port,
                controllerSecret = secret,
                ipv6 = ipv6
            )
        )
        return Result.success(Unit)
    }

    fun stop() {
        context.startService(ProxyVpnService.stopIntent(context))
    }

    suspend fun snapshot(): KernelSnapshot {
        val state = ProxyVpnService.state.value
        val profile = activeProfile()
        val error = ProxyVpnService.lastError.value

        if (state != VpnState.Connected) {
            return KernelSnapshot(state = state, profile = profile, error = error)
        }

        val port = settings.ensureControllerPort()
        val secret = settings.ensureControllerSecret()
        api.configure(port, secret)

        return try {
            val proxies = api.proxies()
            KernelSnapshot(
                state = state,
                version = api.version(),
                mode = api.config().mode,
                profile = profile,
                strategy = findActiveStrategy(proxies),
                error = error
            )
        } catch (e: Exception) {
            KernelSnapshot(
                state = state,
                profile = profile,
                error = e.message ?: "读取内核状态失败"
            )
        }
    }

    suspend fun setMode(mode: String): Result<Unit> = runCatching {
        api.setMode(mode)
        settings.setProxyMode(mode)
    }

    /** Re-applies the selected profile's runtime config to the running core. */
    suspend fun reloadProfile(): Result<Unit> = runCatching {
        val profile = activeProfile() ?: error("未选择配置")
        val port = settings.ensureControllerPort()
        val runtime = configManager.prepareRuntimeConfig(
            profile = profile,
            controllerPort = port,
            controllerSecret = settings.ensureControllerSecret(),
            allowLan = settings.allowLan.first(),
            ipv6 = settings.ipv6Enabled.first()
        ).getOrThrow()

        MihomoCore.reloadConfig(runtime.absolutePath)?.let { error(it) }
    }

    fun importProfile(name: String, content: String, source: ProfileSource): Result<Profile> =
        configManager.importProfile(name, source, content, configManager.listProfiles())

    suspend fun selectProfile(profile: Profile) {
        settings.setSelectedProfile(profile.id)
    }

    private fun findActiveStrategy(proxies: Map<String, cool.swise.hoplink.mihomo.ProxyEntry>): ActiveStrategy? {
        val selector = proxies.entries.firstOrNull { (_, entry) ->
            entry.isGroup && entry.type.equals("Selector", ignoreCase = true)
        } ?: return null

        val nodeName = selector.value.now ?: return null
        val node = proxies[nodeName] ?: return ActiveStrategy(selector.key, nodeName, null)
        return ActiveStrategy(selector.key, nodeName, node.latestDelay)
    }
}
