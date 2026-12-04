package cool.swise.hoplink.data.repository

import cool.swise.hoplink.i18n.t

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.core.content.ContextCompat
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.data.settings.SplitTunnelMode
import cool.swise.hoplink.data.worker.SubscriptionScheduler
import cool.swise.hoplink.mihomo.MihomoApiClient
import cool.swise.hoplink.service.ProxyVpnService
import cool.swise.hoplink.service.VpnState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.yaml.snakeyaml.Yaml

/** A launcher app offered in the split-tunnel picker. */
data class AppEntry(val packageName: String, val label: String)

/** DNS values read from the selected profile. */
data class DnsSummary(
    val enhancedMode: String?,
    val nameservers: List<String>,
    val fallback: List<String>
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsStore,
    private val api: MihomoApiClient,
    private val proxyRepository: ProxyRepository,
    private val rulesRepository: RulesRepository,
    private val profileRepository: ProfileRepository
) {

    suspend fun setThemeMode(mode: String) = settings.setThemeMode(mode)

    suspend fun setAutoStart(enabled: Boolean) = settings.setAutoStart(enabled)

    suspend fun setLanguage(tag: String) = settings.setLanguage(tag)

    suspend fun setAllowLan(enabled: Boolean): Result<Unit> = runCatching {
        settings.setAllowLan(enabled)
        if (ProxyVpnService.state.value == VpnState.Connected) {
            configureApi()
            api.patchConfig(buildJsonObject { put("allow-lan", enabled) }.toString())
        }
    }

    /** The TUN address is created at connect time, so IPv6 only applies on the next start. */
    suspend fun setIpv6(enabled: Boolean) {
        settings.setIpv6(enabled)
    }

    /** TUN routes are built when the tunnel is established. */
    suspend fun setBypassPrivateNetwork(enabled: Boolean) {
        settings.setBypassPrivateNetwork(enabled)
    }

    suspend fun setDnsHijacking(enabled: Boolean) {
        settings.setDnsHijacking(enabled)
    }

    suspend fun setAllowBypass(enabled: Boolean) {
        settings.setAllowBypass(enabled)
    }

    suspend fun setTunStack(stack: String) {
        settings.setTunStack(stack)
    }

    suspend fun setSystemProxy(enabled: Boolean) {
        settings.setSystemProxy(enabled)
    }

    suspend fun setDynamicNotification(enabled: Boolean) {
        settings.setDynamicNotification(enabled)
    }

    /** Reschedules the periodic subscription refresh; 0 disables it. */
    suspend fun setUpdateInterval(hours: Int) {
        settings.setUpdateInterval(hours)
        SubscriptionScheduler.apply(context, hours, reset = true)
    }

    suspend fun setLogLevel(level: String): Result<Unit> = runCatching {
        settings.setLogLevel(level)
        if (ProxyVpnService.state.value == VpnState.Connected) {
            configureApi()
            api.patchConfig(buildJsonObject { put("log-level", level) }.toString())
        }
    }

    suspend fun setSplitTunnel(mode: String, packages: Set<String>): Result<Unit> = runCatching {
        if (mode == SplitTunnelMode.Only && packages.isEmpty()) {
            error(t("请至少选择一个要代理的应用"))
        }
        settings.setSplitTunnel(mode, packages)
    }

    /** Apps with a launcher entry; the app itself is never routed through the tunnel. */
    fun launchableApps(): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                AppEntry(pkg, info.loadLabel(pm).toString())
            }
            .distinctBy { it.packageName }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    suspend fun dnsSummary(): DnsSummary? {
        val profile = proxyRepository.activeProfile() ?: return null
        val content = profileRepository.readContent(profile) ?: return null
        val parsed = runCatching { Yaml().load<Any?>(content) }.getOrNull() as? Map<*, *>
        val dns = parsed?.get("dns") as? Map<*, *> ?: return null
        return DnsSummary(
            enhancedMode = dns["enhanced-mode"]?.toString(),
            nameservers = dns["nameserver"].asStringList(),
            fallback = dns["fallback"].asStringList()
        )
    }

    suspend fun activeProfileName(): String? = proxyRepository.activeProfile()?.name

    suspend fun kernelVersion(): String? {
        if (ProxyVpnService.state.value != VpnState.Connected) return null
        return proxyRepository.snapshot().version
    }

    suspend fun restartKernel(): Result<Unit> = proxyRepository.restart()

    suspend fun updateGeo(): Result<Unit> = runCatching {
        ensureConnected()
        rulesRepository.updateGeo().getOrThrow()
    }

    suspend fun flushFakeIp(): Result<Unit> = runCatching {
        ensureConnected()
        rulesRepository.flushFakeIp().getOrThrow()
    }

    suspend fun flushDns(): Result<Unit> = runCatching {
        ensureConnected()
        rulesRepository.flushDns().getOrThrow()
    }

    fun vpnPermissionPending(): Boolean = VpnService.prepare(context) != null

    fun notificationsGranted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun exportBackup(): Result<String> = profileRepository.exportBackup()

    suspend fun importBackup(text: String): Result<Int> = profileRepository.importBackup(text)

    private suspend fun ensureConnected() {
        if (ProxyVpnService.state.value != VpnState.Connected) error(t("请先连接 VPN"))
        configureApi()
    }

    private suspend fun configureApi() {
        api.configure(settings.ensureControllerPort(), settings.ensureControllerSecret())
    }

    private fun Any?.asStringList(): List<String> = when (this) {
        is List<*> -> mapNotNull { it?.toString() }
        is String -> listOf(this)
        else -> emptyList()
    }
}
