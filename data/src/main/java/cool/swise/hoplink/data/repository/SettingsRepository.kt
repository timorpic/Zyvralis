package cool.swise.hoplink.data.repository

import cool.swise.hoplink.i18n.t

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.common.SplitTunnelMode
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.yaml.snakeyaml.Yaml

/** A launcher app offered in the split-tunnel picker. */
data class AppEntry(val packageName: String, val label: String, val system: Boolean = false)

/** Structured override values exposed by the settings form. */
data class OverrideSettings(
    val unifiedDelay: Boolean = false,
    val tcpConcurrent: Boolean = false,
    val globalClientFingerprint: String = "",
    val snifferEnabled: Boolean = false,
    val snifferOverrideDestination: Boolean = false
)

/** DNS values read from the selected profile. */
data class DnsSummary(
    val enhancedMode: String?,
    val nameservers: List<String>,
    val fallback: List<String>,
    val fakeIpRange: String?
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

    suspend fun setAllowLan(enabled: Boolean): Result<Unit> = runCatching {
        settings.setAllowLan(enabled)
        if (ProxyVpnService.state.value == VpnState.Connected) {
            api.patchConfig(buildJsonObject { put("allow-lan", enabled) }.toString())
        }
    }

    /** Switches rule/global/direct and mirrors the choice for the UI. */
    suspend fun setProxyMode(mode: String): Result<Unit> = proxyRepository.setMode(mode)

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
                    pickedName.endsWith(".dat") -> File(home, "GeoIP.dat")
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
                    listOf("Country.mmdb", "geoip.metadb", "geoip.db", "GeoIP.dat", "geoip.dat")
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

    /** Changes the default refresh period; per-profile overrides stay in place. */
    suspend fun setUpdateInterval(hours: Int) {
        settings.setUpdateInterval(hours)
        val userAgent = settings.subscriptionUserAgent.first()
        val profiles = withContext(Dispatchers.IO) { configManager.listProfiles() }
        SubscriptionScheduler.sync(context, profiles, hours, userAgent, reset = true)
    }

    /** Stores the User-Agent used for subscription downloads and refreshes the schedule. */
    suspend fun setSubscriptionUserAgent(value: String) {
        val userAgent = value.trim()
        if (userAgent.length > 256) error(t("User-Agent 不能超过 256 个字符"))
        if (userAgent.any { it.code !in 0x20..0x7e }) {
            error(t("User-Agent 只能包含 ASCII 可见字符"))
        }
        settings.setSubscriptionUserAgent(userAgent)
        val profiles = withContext(Dispatchers.IO) { configManager.listProfiles() }
        SubscriptionScheduler.sync(
            context,
            profiles,
            settings.updateIntervalHours.first(),
            userAgent
        )
    }

    /** Exposes the controller secret currently in use. */
    suspend fun controllerSecret(): String = settings.ensureControllerSecret()

    suspend fun setControllerLanAccess(enabled: Boolean) {
        settings.setControllerLanAccess(enabled)
    }

    suspend fun setControllerPort(port: Int): Result<Unit> = runCatching {
        if (port !in 1024..65535) error(t("端口需在 1024–65535 之间"))
        val mixed = settings.mixedPort.first()
        if (mixed == port) error(t("控制器端口不能与混合端口相同"))
        settings.setControllerPort(port)
    }

    suspend fun regenerateControllerSecret(): String = settings.regenerateControllerSecret()

    /** 0 restores the port supplied by the profile. */
    suspend fun setMixedPort(port: Int): Result<Unit> = runCatching {
        if (port != 0 && port !in 1024..65535) error(t("端口需在 1024–65535 之间"))
        if (port != 0 && port == settings.ensureControllerPort()) {
            error(t("混合端口不能与控制器端口相同"))
        }
        settings.setMixedPort(port)
    }

    suspend fun setLogLevel(level: String): Result<Unit> = runCatching {
        settings.setLogLevel(level)
        if (ProxyVpnService.state.value == VpnState.Connected) {
            api.patchConfig(buildJsonObject { put("log-level", level) }.toString())
        }
    }

    suspend fun setSplitTunnel(mode: String, packages: Set<String>): Result<Unit> = runCatching {
        if (mode == SplitTunnelMode.Only && packages.isEmpty()) {
            error(t("请至少选择一个要代理的应用"))
        }
        settings.setSplitTunnel(mode, packages)
    }

    /** Every installed app; the app itself is never routed through the tunnel. */
    fun installedApps(): List<AppEntry> {
        val pm = context.packageManager
        return pm.getInstalledApplications(0)
            .asSequence()
            .filter { it.packageName != context.packageName }
            .map { info ->
                val system = info.flags and (
                    android.content.pm.ApplicationInfo.FLAG_SYSTEM or
                        android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
                    ) != 0
                AppEntry(info.packageName, pm.getApplicationLabel(info).toString(), system)
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            .toList()
    }

    suspend fun dnsSummary(): DnsSummary? {
        val profile = proxyRepository.activeProfile() ?: return null
        val content = profileRepository.readContent(profile) ?: return null
        val parsed = runCatching { Yaml().load<Any?>(content) }.getOrNull() as? Map<*, *>
        val base = parsed?.get("dns") as? Map<*, *> ?: return null
        // The form writes to the profile override, so show the merged values.
        val override = configManager.overrideMap(profile)?.get("dns") as? Map<*, *>
        val dns = linkedMapOf<String, Any?>().apply {
            base.forEach { (key, value) -> this[key.toString()] = value }
            override?.forEach { (key, value) -> this[key.toString()] = value }
        }
        return DnsSummary(
            enhancedMode = dns["enhanced-mode"]?.toString(),
            nameservers = dns["nameserver"].asStringList(),
            fallback = dns["fallback"].asStringList(),
            fakeIpRange = dns["fake-ip-range"]?.toString()
        )
    }

    suspend fun overrideSettings(): OverrideSettings? {
        val profile = proxyRepository.activeProfile() ?: return null
        val map = configManager.overrideMap(profile).orEmpty()
        val sniffer = map["sniffer"] as? Map<*, *>
        return OverrideSettings(
            unifiedDelay = map["unified-delay"] as? Boolean ?: false,
            tcpConcurrent = map["tcp-concurrent"] as? Boolean ?: false,
            globalClientFingerprint = map["global-client-fingerprint"]?.toString().orEmpty(),
            snifferEnabled = sniffer?.get("enable") as? Boolean ?: false,
            snifferOverrideDestination = sniffer?.get("override-destination") as? Boolean ?: false
        )
    }

    suspend fun updateOverrideSettings(values: OverrideSettings): Result<Unit> = runCatching {
      withContext(Dispatchers.IO) {
        val profile = proxyRepository.activeProfile() ?: error(t("请先导入并选择配置"))
        val override = configManager.overrideMap(profile)
            ?.let { linkedMapOf<String, Any?>().apply { it.forEach { (k, v) -> this[k.toString()] = v } } }
            ?: linkedMapOf()
        override["unified-delay"] = values.unifiedDelay
        override["tcp-concurrent"] = values.tcpConcurrent
        if (values.globalClientFingerprint.isBlank()) {
            override.remove("global-client-fingerprint")
        } else {
            override["global-client-fingerprint"] = values.globalClientFingerprint.trim()
        }
        val sniffer = (override["sniffer"] as? Map<*, *>)
            ?.let { linkedMapOf<String, Any?>().apply { it.forEach { (k, v) -> this[k.toString()] = v } } }
            ?: linkedMapOf()
        sniffer["enable"] = values.snifferEnabled
        sniffer["override-destination"] = values.snifferOverrideDestination
        override["sniffer"] = sniffer
        configManager.writeOverride(profile, Yaml().dump(override)).getOrThrow()
        if (ProxyVpnService.state.value == VpnState.Connected) {
            proxyRepository.reloadProfile().getOrThrow()
        }
      }
    }

    /** Saves the DNS form into the selected profile's override file. */
    suspend fun updateDns(
        mode: String,
        nameservers: List<String>,
        fallback: List<String>,
        fakeIpRange: String
    ): Result<Unit> = runCatching {
      withContext(Dispatchers.IO) {
        val profile = proxyRepository.activeProfile() ?: error(t("请先导入并选择配置"))
        val override = configManager.overrideMap(profile)
            ?.let { linkedMapOf<String, Any?>().apply { it.forEach { (k, v) -> this[k.toString()] = v } } }
            ?: linkedMapOf()
        val dns = (override["dns"] as? Map<*, *>)
            ?.let { linkedMapOf<String, Any?>().apply { it.forEach { (k, v) -> this[k.toString()] = v } } }
            ?: linkedMapOf()
        dns["enable"] = true
        dns["enhanced-mode"] = mode
        if (nameservers.isEmpty()) dns.remove("nameserver") else dns["nameserver"] = nameservers
        if (fallback.isEmpty()) dns.remove("fallback") else dns["fallback"] = fallback
        if (fakeIpRange.isBlank()) dns.remove("fake-ip-range") else dns["fake-ip-range"] = fakeIpRange
        override["dns"] = dns
        configManager.writeOverride(profile, Yaml().dump(override)).getOrThrow()
        if (ProxyVpnService.state.value == VpnState.Connected) {
            proxyRepository.reloadProfile().getOrThrow()
        }
      }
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
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun exportBackup(): Result<String> = profileRepository.exportBackup()

    suspend fun importBackup(text: String): Result<Int> = profileRepository.importBackup(text)

    private suspend fun ensureConnected() {
        if (ProxyVpnService.state.value != VpnState.Connected) error(t("请先连接 VPN"))
    }

    private fun Any?.asStringList(): List<String> = when (this) {
        is List<*> -> mapNotNull { it?.toString() }
        is String -> listOf(this)
        else -> emptyList()
    }
}
