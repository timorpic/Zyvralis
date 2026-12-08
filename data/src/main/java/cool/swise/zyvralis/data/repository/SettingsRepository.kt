package cool.swise.zyvralis.data.repository

import cool.swise.zyvralis.i18n.t

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.common.SplitTunnelMode
import cool.swise.zyvralis.data.worker.SubscriptionScheduler
import cool.swise.zyvralis.mihomo.AgeKeyPair
import cool.swise.zyvralis.mihomo.MihomoApiClient
import cool.swise.zyvralis.mihomo.MihomoConfigManager
import cool.swise.zyvralis.mihomo.MihomoCore
import cool.swise.zyvralis.service.ProxyVpnService
import cool.swise.zyvralis.service.VpnState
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

/** Geo databases the user can import into the core home. */
enum class GeoDatabase { GeoIp, GeoSite, Asn }

/** Imported controller TLS material and whether the pair is usable. */
data class ControllerTlsStatus(
    val certificate: Boolean,
    val privateKey: Boolean,
    val valid: Boolean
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
    suspend fun importGeoFile(uri: Uri, database: GeoDatabase): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val home = configManager.homeDirectory
                if (!home.isDirectory && !home.mkdirs()) error(t("无法创建内核目录"))
                val pickedName = queryDisplayName(uri).lowercase()
                if (database == GeoDatabase.Asn && pickedName.isNotEmpty() &&
                    !pickedName.endsWith(".mmdb")
                ) {
                    error(t("ASN 数据库需要 .mmdb 文件"))
                }
                val target = when (database) {
                    GeoDatabase.GeoSite -> File(home, "GeoSite.dat")
                    GeoDatabase.Asn -> File(home, "ASN.mmdb")
                    GeoDatabase.GeoIp -> when {
                        pickedName.endsWith(".mmdb") -> File(home, "Country.mmdb")
                        pickedName.endsWith(".dat") -> File(home, "GeoIP.dat")
                        else -> File(home, "geoip.metadb")
                    }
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
                // The core loads the first GeoIP database it finds; remove
                // alternatives so the imported file is the one that takes effect.
                if (database == GeoDatabase.GeoIp) {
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

    /** Effective Meta values for the active profile, or null when none is selected. */
    suspend fun metaSnapshot(): MetaSnapshot? = withContext(Dispatchers.IO) {
        val profile = proxyRepository.activeProfile() ?: return@withContext null
        val ageSecretKey = profile.ageSecretKey?.takeIf { it.isNotBlank() }
            ?: settings.ageSecretKey.first()
        MetaSnapshot(
            profile.id,
            MetaFields.read(configManager.effectiveConfig(profile, ageSecretKey))
        )
    }

    /**
     * Persists only the fields that differ from [initial] into the override,
     * then reloads the running core so the change takes effect.
     */
    suspend fun updateMeta(
        values: Map<String, String>,
        initial: Map<String, String>
    ): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val profile = proxyRepository.activeProfile() ?: error(t("请先导入并选择配置"))
            val updated = MetaFields.apply(configManager.overrideMap(profile), values, initial)
            val content = Yaml().dump(updated)
            profileRepository.validateOverride(profile, content).getOrThrow()
            val previous = configManager.readOverride(profile)
            configManager.writeOverride(profile, content).getOrThrow()
            if (ProxyVpnService.state.value == VpnState.Connected) {
                val reload = proxyRepository.reloadProfile()
                if (reload.isFailure) {
                    configManager.writeOverride(profile, previous ?: "").getOrThrow()
                    error(t("覆写无法应用，已恢复原覆写"))
                }
            }
        }
    }

    /** Generates and stores an age key pair for encrypted configuration files. */
    suspend fun generateAgeKey(hybrid: Boolean): Result<AgeKeyPair> =
        withContext(Dispatchers.Default) {
            val result = MihomoCore.generateAgeKey(hybrid)
            val pair = result.getOrNull()
            if (pair != null) {
                settings.setAgeSecretKey(pair.secretKey)
                installActiveAgeKey(pair.secretKey)
            }
            result
        }

    /** Validates and stores an age secret key; returns its derived pair. */
    suspend fun saveAgeSecretKey(secretKey: String): Result<AgeKeyPair?> =
        withContext(Dispatchers.Default) {
            runCatching {
                val trimmed = secretKey.trim()
                MihomoCore.setAgeSecretKey(trimmed)?.let { error(it) }
                settings.setAgeSecretKey(trimmed)
                installActiveAgeKey(trimmed)
                if (trimmed.isEmpty()) null
                else AgeKeyPair(trimmed, MihomoCore.agePublicKey(trimmed).orEmpty())
            }
        }

    /**
     * Installs the key the running core should decrypt providers with: a
     * profile's own key wins, so editing the global key cannot break it.
     */
    private suspend fun installActiveAgeKey(globalKey: String): String? {
        val effective = proxyRepository.activeProfile()
            ?.ageSecretKey?.takeIf { it.isNotBlank() }
            ?: globalKey
        return MihomoCore.setAgeSecretKey(effective)
    }

    /** Derives the public half of a stored secret key for display. */
    suspend fun ageKeyPair(secretKey: String): AgeKeyPair? = withContext(Dispatchers.Default) {
        if (secretKey.isBlank()) null
        else AgeKeyPair(secretKey, MihomoCore.agePublicKey(secretKey).orEmpty())
    }

    suspend fun setControllerTlsPort(port: Int): Result<Unit> = runCatching {
        if (port != 0 && port !in 1024..65535) error(t("端口需在 1024–65535 之间"))
        if (port != 0 && port == settings.ensureControllerPort()) {
            error(t("TLS 端口不能与控制器端口相同"))
        }
        val current = settings.snapshot.first()
        val customMixed = current.mixedPort.takeIf { it in 1024..65535 }
        val effectiveMixed = customMixed ?: if (current.systemProxy) {
            settings.ensureSystemProxyPort()
        } else {
            0
        }
        if (port != 0 && port == effectiveMixed) {
            error(t("TLS 端口不能与混合端口相同"))
        }
        settings.setControllerTlsPort(port)
    }

    fun controllerTlsStatus(): ControllerTlsStatus {
        val (certificate, privateKey) = configManager.controllerTlsFiles()
        val valid = certificate != null && privateKey != null &&
            MihomoCore.validateTlsKeyPair(
                certificate.absolutePath,
                privateKey.absolutePath
            ) == null
        return ControllerTlsStatus(
            certificate = certificate != null,
            privateKey = privateKey != null,
            valid = valid
        )
    }

    suspend fun importControllerTlsFile(uri: Uri, privateKey: Boolean): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val home = configManager.homeDirectory
                if (!home.isDirectory && !home.mkdirs()) error(t("无法创建内核目录"))
                val target = File(home, if (privateKey) "controller.key" else "controller.crt")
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
                target.name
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
}
