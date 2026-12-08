package cool.swise.zyvralis.mihomo

import cool.swise.zyvralis.i18n.t

import android.content.Context
import java.io.File
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.error.YAMLException

/** A configuration the user imported, either from a URL subscription or a local file. */
@Serializable
data class Profile(
    val id: String,
    val name: String,
    val builtin: Boolean = false,
    val source: ProfileSource,
    val updatedAt: Long,
    val filePath: String,
    val lastError: String? = null,
    /** Last `subscription-userinfo` reported by the server. */
    val subscription: SubscriptionInfo? = null,
    /** Per-profile refresh period; null follows the global setting, 0 disables it. */
    val autoUpdateHours: Int? = null,
    /** Secret key for this profile's age-armored content; null uses the global key. */
    val ageSecretKey: String? = null
)

@Serializable
data class ProfileSource(
    val type: ProfileSourceType,
    val location: String
)

@Serializable
enum class ProfileSourceType { Url, File }

/**
 * Stores imported configurations and produces the runtime config the core loads.
 *
 * The imported file is treated as immutable source data. Whatever the core
 * needs on top of it (controller port, secret, TUN options) is written to a
 * separate runtime file, so a bad override can never destroy a working profile.
 */
class MihomoConfigManager(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val indexFile: File
        get() = context.filesDir.resolve("profiles/index.json")

    private val profilesDir: File
        get() = context.filesDir.resolve("profiles").apply { mkdirs() }

    private val runtimeDir: File
        get() = context.filesDir.resolve("runtime").apply { mkdirs() }

    /** Directory used as the core home; holds GeoIP/GeoSite data and cache. */
    val homeDirectory: File
        get() = runtimeDir

    fun listProfiles(): List<Profile> {
        synchronized(LOCK) {
            if (!indexFile.exists()) return emptyList()
            return try {
                json.decodeFromString(ListSerializer, indexFile.readText())
            } catch (e: Exception) {
                throw IllegalStateException(t("配置索引损坏，请重新导入配置"), e)
            }
        }
    }

    /**
     * Creates a real direct-mode profile when none exists, so the VPN can run
     * before any subscription is imported. It is a normal profile and can be
     * replaced or removed once imports land.
     */
    fun ensureBootstrapProfile(): Profile {
        synchronized(LOCK) {
            val existing = listProfiles()
            if (existing.isNotEmpty()) return existing.first()

            val id = "bootstrap-direct"
            val file = profilesDir.resolve("$id.yaml")
            if (!file.exists()) file.writeText(BOOTSTRAP_CONFIG)

            val profile = Profile(
                id = id,
                name = t("内置直连配置"),
                builtin = true,
                source = ProfileSource(ProfileSourceType.File, file.absolutePath),
                updatedAt = System.currentTimeMillis(),
                filePath = file.absolutePath
            )
            saveProfiles(listOf(profile))
            return profile
        }
    }

    fun saveProfiles(profiles: List<Profile>) {
        synchronized(LOCK) {
            indexFile.parentFile?.mkdirs()
            val temp = File(indexFile.parentFile, "index.json.tmp")
            temp.writeText(json.encodeToString(ListSerializer, profiles))
            if (!temp.renameTo(indexFile)) {
                temp.copyTo(indexFile, overwrite = true)
                temp.delete()
            }
        }
    }

    /** Writes imported YAML after validating it, returning the stored profile. */
    fun importProfile(
        name: String,
        source: ProfileSource,
        content: String,
        existing: List<Profile>,
        subscription: SubscriptionInfo? = null,
        ageSecretKey: String? = null
    ): Result<Profile> {
        synchronized(LOCK) {
            val error = validateYaml(content)
            if (error != null) return Result.failure(IllegalArgumentException(error))

            val id = UUID.randomUUID().toString()
            val file = profilesDir.resolve("$id.yaml")
            file.writeText(content)

            val profile = Profile(
                id = id,
                name = name.ifBlank { source.location.substringAfterLast('/').ifBlank { t("配置项") } },
                source = source,
                updatedAt = System.currentTimeMillis(),
                filePath = file.absolutePath,
                subscription = subscription,
                ageSecretKey = ageSecretKey?.trim()?.takeIf { it.isNotEmpty() }
            )
            saveProfiles(existing + profile)
            return Result.success(profile)
        }
    }

    /**
     * Replaces a profile's content only when the new content parses.
     * [subscription] defaults to the stored counters, so editor saves keep them.
     */
    fun updateProfile(
        profile: Profile,
        content: String,
        subscription: SubscriptionInfo? = profile.subscription
    ): Result<Profile> {
        synchronized(LOCK) {
            val error = validateYaml(content)
            if (error != null) {
                val failed = profile.copy(lastError = error)
                saveProfiles(listProfiles().map { if (it.id == profile.id) failed else it })
                return Result.failure(IllegalArgumentException(error))
            }

            val file = File(profile.filePath)
            val backup = file.resolveSibling("${file.name}.bak")
            val temp = file.resolveSibling("${file.name}.tmp")
            temp.writeText(content)
            if (file.exists()) file.copyTo(backup, overwrite = true)
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }

            val updated = profile.copy(
                updatedAt = System.currentTimeMillis(),
                lastError = null,
                subscription = subscription
            )
            saveProfiles(listProfiles().map { if (it.id == profile.id) updated else it })
            return Result.success(updated)
        }
    }

    fun readProfileContent(profile: Profile): String? =
        runCatching { File(profile.filePath).readText() }.getOrNull()

    fun markProfileError(profile: Profile, message: String) {
        synchronized(LOCK) {
            saveProfiles(listProfiles().map { if (it.id == profile.id) it.copy(lastError = message) else it })
        }
    }

    /** Restores the previous file after the core rejects an update. */
    fun restoreBackup(profile: Profile): Boolean {
        synchronized(LOCK) {
            val file = File(profile.filePath)
            val backup = file.resolveSibling("${file.name}.bak")
            if (!backup.exists()) return false
            return runCatching {
                backup.copyTo(file, overwrite = true)
                true
            }.getOrDefault(false)
        }
    }

    fun deleteProfile(profile: Profile) {
        synchronized(LOCK) {
            runCatching { File(profile.filePath).delete() }
            runCatching { overrideFile(profile).delete() }
            saveProfiles(listProfiles().filterNot { it.id == profile.id })
        }
    }

    /** A copy of the profile that keeps its source and override. */
    fun duplicateProfile(profile: Profile): Profile {
        synchronized(LOCK) {
            val content = readProfileContent(profile)
                ?: throw IllegalStateException(t("配置文件不存在"))
            val id = UUID.randomUUID().toString()
            val file = profilesDir.resolve("$id.yaml")
            file.writeText(content)
            runCatching {
                overrideFile(profile).takeIf { it.isFile }?.copyTo(overrideFile(id), overwrite = true)
            }
            val copy = profile.copy(
                id = id,
                name = t("%s 副本", profile.displayName()),
                builtin = false,
                updatedAt = System.currentTimeMillis(),
                filePath = file.absolutePath,
                lastError = null
            )
            saveProfiles(listProfiles() + copy)
            return copy
        }
    }

    /** Overrides are optional; a blank file means the profile runs unmodified. */
    fun readOverride(profile: Profile): String? =
        runCatching { overrideFile(profile).takeIf { it.isFile }?.readText() }.getOrNull()

    /** Stores an override; blank content removes it. Returns a parse error, if any. */
    fun writeOverride(profile: Profile, content: String): Result<Unit> {
        synchronized(LOCK) {
            if (content.isBlank()) {
                runCatching { overrideFile(profile).delete() }
                return Result.success(Unit)
            }
            val error = validateOverride(content)
            if (error != null) return Result.failure(IllegalArgumentException(error))
            val file = overrideFile(profile)
            val temp = file.resolveSibling("${file.name}.tmp")
            temp.writeText(content)
            if (!temp.renameTo(file)) {
                temp.copyTo(file, overwrite = true)
                temp.delete()
            }
            return Result.success(Unit)
        }
    }

    /** Returns null when the override parses to a mapping, otherwise a readable error. */
    fun validateOverride(content: String): String? {
        if (content.isBlank()) return null
        val parsed = try {
            Yaml().load<Any?>(content)
        } catch (e: YAMLException) {
            return e.message ?: t("YAML 解析失败")
        }
        if (parsed == null) return null
        if (parsed !is Map<*, *>) return t("覆写根节点必须是映射")
        return null
    }

    private fun overrideFile(profile: Profile): File = overrideFile(profile.id)

    private fun overrideFile(id: String): File = profilesDir.resolve("$id.override.yaml")

    /** Stores a per-profile refresh period; null follows the global setting. */
    fun setAutoUpdate(profile: Profile, hours: Int?): Result<Profile> {
        synchronized(LOCK) {
            val updated = profile.copy(autoUpdateHours = hours)
            saveProfiles(listProfiles().map { if (it.id == profile.id) updated else it })
            return Result.success(updated)
        }
    }

    fun renameProfile(profile: Profile, newName: String): Profile {
        synchronized(LOCK) {
            val renamed = profile.copy(name = newName, builtin = false)
            saveProfiles(listProfiles().map { if (it.id == profile.id) renamed else it })
            return renamed
        }
    }

    /** Replaces a URL profile's address and its per-profile age key. */
    fun updateSubscription(profile: Profile, location: String, ageSecretKey: String?): Profile {
        synchronized(LOCK) {
            val updated = profile.copy(
                source = profile.source.copy(location = location),
                ageSecretKey = ageSecretKey?.trim()?.takeIf { it.isNotEmpty() },
                builtin = false
            )
            saveProfiles(listProfiles().map { if (it.id == profile.id) updated else it })
            return updated
        }
    }

    /** Separate runtime file used when validating a profile, so it never races the live one. */
    fun validationRuntimeFile(profileId: String): File =
        runtimeDir.resolve("validate-$profileId.yaml")

    /**
     * Produces the runtime YAML for [profile], adding the controller settings the
     * core needs. Returns the file the core should load.
     */
    fun prepareRuntimeConfig(
        profile: Profile,
        controllerPort: Int,
        controllerSecret: String,
        allowLan: Boolean,
        ipv6: Boolean,
        logLevel: String,
        ageSecretKey: String = "",
        httpProxyPort: Int? = null,
        controllerHost: String = "127.0.0.1",
        runtimeFile: File = runtimeDir.resolve("runtime.yaml")
    ): Result<File> {
        val source = File(profile.filePath)
        if (!source.exists()) {
            return Result.failure(IllegalStateException(t("配置文件不存在")))
        }
        return prepareRuntimeConfigFromContent(
            content = source.readText(),
            controllerPort = controllerPort,
            controllerSecret = controllerSecret,
            allowLan = allowLan,
            ipv6 = ipv6,
            logLevel = logLevel,
            ageSecretKey = ageSecretKey,
            runtimeFile = runtimeFile,
            httpProxyPort = httpProxyPort,
            controllerHost = controllerHost,
            override = overrideMap(profile)
        )
    }

    /** Builds a runtime config from editor content that has not been saved yet. */
    fun prepareRuntimeConfigFromContent(
        content: String,
        controllerPort: Int,
        controllerSecret: String,
        allowLan: Boolean,
        ipv6: Boolean,
        logLevel: String,
        ageSecretKey: String = "",
        runtimeFile: File,
        httpProxyPort: Int? = null,
        controllerHost: String = "127.0.0.1",
        override: Map<*, *>? = null
    ): Result<File> {
        val plain = try {
            decryptIfNeeded(content, ageSecretKey)
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException(e.message ?: t("无法解密配置")))
        }
        val parsed = try {
            Yaml().load<Any?>(plain)
        } catch (e: YAMLException) {
            return Result.failure(IllegalArgumentException(e.message ?: t("YAML 解析失败")))
        }
        if (parsed !is Map<*, *>) {
            return Result.failure(IllegalArgumentException(t("配置根节点必须是映射")))
        }

        // The core must not create its own TUN device: the VpnService owns it.
        // Writing through the parsed map also avoids duplicate keys when the
        // imported profile already defines these fields.
        val baseConfig = normalizedSnifferCopy(parsed)
        val runtimeConfig = if (override == null) {
            baseConfig
        } else {
            ConfigMerge.merge(baseConfig, normalizedSnifferCopy(override))
        }
        runtimeConfig["external-controller"] = "$controllerHost:$controllerPort"
        runtimeConfig["secret"] = controllerSecret
        runtimeConfig["allow-lan"] = allowLan
        runtimeConfig["ipv6"] = ipv6
        runtimeConfig["log-level"] = logLevel
        // Desktop-only binding controls; CMFA clears them on Android too.
        runtimeConfig.remove("interface-name")
        runtimeConfig.remove("routing-mark")
        if (httpProxyPort != null) {
            runtimeConfig["mixed-port"] = httpProxyPort
        }
        // App names, icons and PROCESS-NAME rules need process resolution by
        // default. An explicit override may choose another mode.
        if (override?.containsKey("find-process-mode") != true) {
            runtimeConfig["find-process-mode"] = "always"
        }
        val tun = linkedMapOf<String, Any?>()
        (runtimeConfig["tun"] as? Map<*, *>)?.forEach { (key, value) -> tun[key.toString()] = value }
        tun["enable"] = false
        runtimeConfig["tun"] = tun

        // Persist node selection across restarts and profile switches.
        val profileSection = linkedMapOf<String, Any?>()
        (runtimeConfig["profile"] as? Map<*, *>)?.forEach { (key, value) ->
            profileSection[key.toString()] = value
        }
        profileSection["store-selected"] = true
        runtimeConfig["profile"] = profileSection

        // The VpnService routes DNS into the TUN, so the core's resolver must
        // answer hijacked queries even when the imported profile disabled DNS.
        // An explicit override may still turn it off.
        val dns = linkedMapOf<String, Any?>()
        (runtimeConfig["dns"] as? Map<*, *>)?.forEach { (key, value) -> dns[key.toString()] = value }
        val explicitDnsEnable = (override?.get("dns") as? Map<*, *>)?.containsKey("enable") == true
        if (!explicitDnsEnable) dns["enable"] = true
        if (TailscaleDns.usesTailscale(runtimeConfig)) {
            TailscaleDns.realIpFilters(
                dns["fake-ip-filter"],
                dns["fake-ip-filter-mode"]
            )?.let { dns["fake-ip-filter"] = it }
        }
        runtimeConfig["dns"] = dns

        runtimeFile.parentFile?.mkdirs()
        val temp = runtimeFile.resolveSibling("${runtimeFile.name}.tmp")
        temp.writeText(Yaml().dump(runtimeConfig))
        if (!temp.renameTo(runtimeFile)) {
            temp.copyTo(runtimeFile, overwrite = true)
            temp.delete()
        }
        return Result.success(runtimeFile)
    }

    /** Certificate and private key imported for the TLS controller, if present. */
    fun controllerTlsFiles(): Pair<File?, File?> {
        val certificate = homeDirectory.resolve("controller.crt")
        val privateKey = homeDirectory.resolve("controller.key")
        return certificate.takeIf { it.isFile && it.length() > 0 } to
            privateKey.takeIf { it.isFile && it.length() > 0 }
    }

    /**
     * CORS settings for the controller that this app starts itself.
     *
     * The runtime YAML carries them for the core, but the controller is created
     * by the app rather than by the config parser, so they are read back here.
     */
    fun controllerCors(runtimeFile: File): Pair<List<String>, Boolean> {
        val root = runCatching {
            Yaml().load<Any?>(runtimeFile.readText()) as? Map<*, *>
        }.getOrNull() ?: return emptyList<String>() to false
        val cors = root["external-controller-cors"] as? Map<*, *>
        val origins = (cors?.get("allow-origins") as? List<*>)
            ?.mapNotNull { it?.toString() }
            .orEmpty()
        val privateNetwork = cors?.get("allow-private-network") as? Boolean ?: false
        return origins to privateNetwork
    }

    /**
     * Group name to icon URL declared in the profile, used by the strategy list.
     * Returns null when the file cannot be read or parsed, so callers can retry
     * instead of caching a failure.
     */
    fun proxyGroupIcons(profile: Profile): Map<String, String>? =
        iconMap(profile, "proxy-groups", byName = true)

    /** Provider name to icon URL declared under `proxy-providers`. */
    fun proxyProviderIcons(profile: Profile): Map<String, String>? =
        iconMap(profile, "proxy-providers", byName = false)

    private fun iconMap(profile: Profile, key: String, byName: Boolean): Map<String, String>? {
        val content = readProfileContent(profile) ?: return null
        return runCatching {
            val root = Yaml().load<Any?>(content) as? Map<*, *> ?: return@runCatching null
            val icons = linkedMapOf<String, String>()
            if (byName) {
                addGroupIcons(icons, root[key])
            } else {
                addProviderIcons(icons, root[key])
            }
            overrideMap(profile)?.let { override ->
                val replacement = override[key]
                when {
                    byName && replacement is List<*> -> {
                        icons.clear()
                        addGroupIcons(icons, replacement)
                    }
                    !byName && replacement is Map<*, *> -> addProviderIcons(icons, replacement)
                }
                if (byName) {
                    addGroupIcons(icons, override["prepend-$key"])
                    addGroupIcons(icons, override["append-$key"])
                }
            }
            icons
        }.getOrNull()
    }

    private fun addGroupIcons(target: MutableMap<String, String>, section: Any?) {
        (section as? List<*>).orEmpty().forEach { item ->
            val group = item as? Map<*, *> ?: return@forEach
            val name = group["name"]?.toString().orEmpty()
            val icon = group["icon"]?.toString().orEmpty()
            if (name.isNotBlank() && icon.isNotBlank()) target[name] = icon
        }
    }

    private fun addProviderIcons(target: MutableMap<String, String>, section: Any?) {
        (section as? Map<*, *>).orEmpty().forEach { (name, value) ->
            val provider = value as? Map<*, *> ?: return@forEach
            val icon = provider["icon"]?.toString().orEmpty()
            val providerName = name?.toString().orEmpty()
            if (providerName.isNotBlank() && icon.isNotBlank()) target[providerName] = icon
        }
    }

    /** Hash of the override file, so icon caches react to override-only edits. */
    fun overrideRevision(profile: Profile): Int = readOverride(profile)?.hashCode() ?: 0

    /** Parses override text that already passed [validateOverride]. */
    fun parseOverride(content: String): Map<*, *>? {
        if (content.isBlank()) return null
        return runCatching { Yaml().load<Any?>(content) as? Map<*, *> }.getOrNull()
    }

    /** Profile configuration with its override applied, as the core will see it. */
    fun effectiveConfig(profile: Profile, ageSecretKey: String = ""): Map<*, *>? {
        val content = readProfileContent(profile) ?: return null
        val plain = runCatching { decryptIfNeeded(content, ageSecretKey) }.getOrNull() ?: return null
        val parsed = runCatching { Yaml().load<Any?>(plain) as? Map<*, *> }.getOrNull() ?: return null
        val override = overrideMap(profile)
        val baseConfig = normalizedSnifferCopy(parsed)
        val merged = if (override == null) {
            baseConfig
        } else {
            ConfigMerge.merge(baseConfig, normalizedSnifferCopy(override))
        }
        return withRuntimeDefaults(merged, override)
    }

    /** Mirrors the runtime defaults so the settings form shows effective values. */
    private fun withRuntimeDefaults(
        config: MutableMap<String, Any?>,
        override: Map<*, *>?
    ): MutableMap<String, Any?> {
        normalizeSnifferKeys(config)
        if (override?.containsKey("find-process-mode") != true) {
            config["find-process-mode"] = "always"
        }
        val explicitDns = (override?.get("dns") as? Map<*, *>)?.containsKey("enable") == true
        if (!explicitDns) {
            val dns = linkedMapOf<String, Any?>()
            (config["dns"] as? Map<*, *>)?.forEach { (key, value) ->
                dns[key.toString()] = value
            }
            dns["enable"] = true
            config["dns"] = dns
        }
        return config
    }

    /**
     * Collapses the sniffer protocol keys to their canonical uppercase form.
     *
     * mihomo matches these keys case-insensitively, so a profile with `HTTP`
     * and an override with `http` would resolve to the same sniffer twice and
     * the winner would depend on Go map iteration order.
     */
    private fun normalizedSnifferCopy(config: Map<*, *>): MutableMap<String, Any?> {
        val copy = linkedMapOf<String, Any?>()
        config.forEach { (key, value) -> copy[key.toString()] = value }
        normalizeSnifferKeys(copy)
        return copy
    }

    private fun normalizeSnifferKeys(config: MutableMap<String, Any?>) {
        val sniffer = config["sniffer"] as? Map<*, *> ?: return
        val sniff = sniffer["sniff"] as? Map<*, *> ?: return
        val normalized = linkedMapOf<String, Any?>()
        sniff.forEach { (key, value) ->
            val name = key.toString()
            if (name != name.uppercase()) {
                val upper = name.uppercase()
                if (!normalized.containsKey(upper)) normalized[upper] = value
            }
        }
        sniff.forEach { (key, value) ->
            val name = key.toString()
            if (name == name.uppercase()) normalized[name] = value
        }
        val updatedSniffer = linkedMapOf<String, Any?>()
        sniffer.forEach { (key, value) -> updatedSniffer[key.toString()] = value }
        updatedSniffer["sniff"] = normalized
        config["sniffer"] = updatedSniffer
    }

    /** Parsed override for the core, or null when the profile has none. */
    fun overrideMap(profile: Profile): Map<*, *>? {
        val content = readOverride(profile) ?: return null
        if (content.isBlank() || validateOverride(content) != null) return null
        return runCatching { Yaml().load<Any?>(content) as? Map<*, *> }.getOrNull()
    }

    /** Returns null when the YAML parses, otherwise a readable error. */
    fun validateYaml(content: String): String? =
        if (isAgeEncrypted(content)) null else validateYamlDocument(content)

    /** Age-armored files are opaque until the core decrypts them. */
    private fun isAgeEncrypted(content: String): Boolean =
        content.startsWith(AGE_HEADER)

    private fun decryptIfNeeded(content: String, ageSecretKey: String): String {
        if (!isAgeEncrypted(content)) return content
        if (ageSecretKey.isBlank()) error(t("配置已加密，请先设置 Age 私钥"))
        return MihomoCore.decryptAge(content, ageSecretKey).getOrThrow()
    }

    private companion object {
        val ListSerializer = kotlinx.serialization.builtins.ListSerializer(Profile.serializer())

        /** Guards index reads and writes across manager instances (UI and worker). */
        val LOCK = Any()

        /** Armor header written by age; the core decrypts these files. */
        const val AGE_HEADER = "-----BEGIN AGE ENCRYPTED FILE-----"

        val BOOTSTRAP_CONFIG = """
            mode: direct
            log-level: info
            ipv6: true
            dns:
              enable: true
              enhanced-mode: fake-ip
              fake-ip-range: 198.18.0.1/16
              nameserver:
                - 223.5.5.5
                - 119.29.29.29
              fallback:
                - 8.8.8.8
                - 1.1.1.1
            proxies: []
            proxy-groups: []
            rules:
              - MATCH,DIRECT
        """.trimIndent()
    }
}
