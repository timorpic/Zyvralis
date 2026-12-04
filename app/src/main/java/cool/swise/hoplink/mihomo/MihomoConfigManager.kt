package cool.swise.hoplink.mihomo

import android.content.Context
import java.io.File
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.error.MarkedYAMLException
import org.yaml.snakeyaml.error.YAMLException

/** A configuration the user imported, either from a URL subscription or a local file. */
@Serializable
data class Profile(
    val id: String,
    val name: String,
    val source: ProfileSource,
    val updatedAt: Long,
    val filePath: String,
    val lastError: String? = null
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

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val indexFile: File
        get() = context.filesDir.resolve("profiles/index.json")

    private val profilesDir: File
        get() = context.filesDir.resolve("profiles").apply { mkdirs() }

    private val runtimeDir: File
        get() = context.filesDir.resolve("runtime").apply { mkdirs() }

    fun listProfiles(): List<Profile> {
        synchronized(LOCK) {
            if (!indexFile.exists()) return emptyList()
            return try {
                json.decodeFromString(ListSerializer, indexFile.readText())
            } catch (e: Exception) {
                throw IllegalStateException("配置索引损坏，请重新导入配置", e)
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
                name = "内置直连配置",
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
        existing: List<Profile>
    ): Result<Profile> {
        synchronized(LOCK) {
            val error = validateYaml(content)
            if (error != null) return Result.failure(IllegalArgumentException(error))

            val id = UUID.randomUUID().toString()
            val file = profilesDir.resolve("$id.yaml")
            file.writeText(content)

            val profile = Profile(
                id = id,
                name = name.ifBlank { source.location.substringAfterLast('/').ifBlank { "配置" } },
                source = source,
                updatedAt = System.currentTimeMillis(),
                filePath = file.absolutePath
            )
            saveProfiles(existing + profile)
            return Result.success(profile)
        }
    }

    /** Replaces a profile's content only when the new content parses. */
    fun updateProfile(profile: Profile, content: String): Result<Profile> {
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

            val updated = profile.copy(updatedAt = System.currentTimeMillis(), lastError = null)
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
            saveProfiles(listProfiles().filterNot { it.id == profile.id })
        }
    }

    fun renameProfile(profile: Profile, newName: String): Profile {
        synchronized(LOCK) {
            val renamed = profile.copy(name = newName)
            saveProfiles(listProfiles().map { if (it.id == profile.id) renamed else it })
            return renamed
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
        runtimeFile: File = runtimeDir.resolve("runtime.yaml")
    ): Result<File> {
        val source = File(profile.filePath)
        if (!source.exists()) {
            return Result.failure(IllegalStateException("配置文件不存在"))
        }
        return prepareRuntimeConfigFromContent(
            content = source.readText(),
            controllerPort = controllerPort,
            controllerSecret = controllerSecret,
            allowLan = allowLan,
            ipv6 = ipv6,
            logLevel = logLevel,
            runtimeFile = runtimeFile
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
        runtimeFile: File
    ): Result<File> {
        val parsed = try {
            Yaml().load<Any?>(content)
        } catch (e: YAMLException) {
            return Result.failure(IllegalArgumentException(e.message ?: "YAML 解析失败"))
        }
        if (parsed !is Map<*, *>) {
            return Result.failure(IllegalArgumentException("配置根节点必须是映射"))
        }

        // The core must not create its own TUN device: the VpnService owns it.
        // Writing through the parsed map also avoids duplicate keys when the
        // imported profile already defines these fields.
        val runtimeConfig = linkedMapOf<String, Any?>()
        parsed.forEach { (key, value) -> runtimeConfig[key.toString()] = value }
        runtimeConfig["external-controller"] = "127.0.0.1:$controllerPort"
        runtimeConfig["secret"] = controllerSecret
        runtimeConfig["allow-lan"] = allowLan
        runtimeConfig["ipv6"] = ipv6
        runtimeConfig["log-level"] = logLevel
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
        val dns = linkedMapOf<String, Any?>()
        (runtimeConfig["dns"] as? Map<*, *>)?.forEach { (key, value) -> dns[key.toString()] = value }
        dns["enable"] = true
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

    /** Returns null when the YAML parses, otherwise a readable error. */
    fun validateYaml(content: String): String? {
        return try {
            val parsed = Yaml().load<Any?>(content)
            when (parsed) {
                is Map<*, *> -> null
                null -> "配置为空"
                else -> "配置根节点必须是映射"
            }
        } catch (e: MarkedYAMLException) {
            val mark = e.problemMark
            val detail = e.problem ?: "YAML 语法错误"
            if (mark == null) {
                detail
            } else {
                "第 ${mark.line + 1} 行，第 ${mark.column + 1} 列：$detail"
            }
        } catch (e: YAMLException) {
            e.message ?: "YAML 解析失败"
        }
    }

    private companion object {
        val ListSerializer = kotlinx.serialization.builtins.ListSerializer(Profile.serializer())

        /** Guards index reads and writes across manager instances (UI and worker). */
        val LOCK = Any()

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
