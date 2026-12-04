package cool.swise.hoplink.data.repository

import cool.swise.hoplink.i18n.t

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.data.settings.SplitTunnelMode
import cool.swise.hoplink.data.worker.SubscriptionScheduler
import cool.swise.hoplink.mihomo.MihomoApiClient
import cool.swise.hoplink.mihomo.MihomoConfigManager
import cool.swise.hoplink.service.ProxyVpnService
import cool.swise.hoplink.service.VpnState
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    private val profileRepository: ProfileRepository,
    private val configManager: MihomoConfigManager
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

    /** Switches rule/global/direct and mirrors the choice for the UI. */
    suspend fun setProxyMode(mode: String): Result<Unit> = proxyRepository.setMode(mode)

    suspend fun setSystemProxy(enabled: Boolean) {
        settings.setSystemProxy(enabled)
    }

    suspend fun setDynamicNotification(enabled: Boolean) {
        settings.setDynamicNotification(enabled)
    }

    /** Copies a geo database from the picker into the core home. */
    suspend fun importGeoFile(uri: Uri, geoSite: Boolean): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val home = configManager.homeDirectory
                if (!home.isDirectory && !home.mkdirs()) error(t("无法创建内核目录"))
                val pickedName = queryDisplayName(uri).lowercase()
                val target = when {
                    geoSite -> File(home, "GeoSite.dat")
                    pickedName.endsWith(".mmdb") -> File(home, "Country.mmdb")
                    else -> File(home, "geoip.metadb")
                }
                val temp = File(home, "${target.name}.tmp")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    temp.outputStream().use { output -> input.copyTo(output) }
                } ?: error(t("无法读取文件"))
                if (temp.length() == 0L) {
                    temp.delete()
                    error(t("文件为空"))
                }
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
                // The core loads the first database it finds; remove alternatives
                // so the imported file is the one that takes effect.
                if (!geoSite) {
                    listOf("Country.mmdb", "geoip.metadb", "geoip.db")
                        .filter { it != target.name }
                        .forEach { runCatching { File(home, it).delete() } }
                }
                target.name
            }
        }

    private fun queryDisplayName(uri: Uri): String {
        val projection = arrayOf(OpenableColumns.DISPLAY_NAME)
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    val name = cursor.getString(index)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return ""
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
