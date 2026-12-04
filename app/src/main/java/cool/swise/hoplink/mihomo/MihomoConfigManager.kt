package cool.swise.hoplink.mihomo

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
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer, indexFile.readText())
        }.getOrElse { emptyList() }
    }

    fun saveProfiles(profiles: List<Profile>) {
        indexFile.parentFile?.mkdirs()
        indexFile.writeText(json.encodeToString(ListSerializer, profiles))
    }

    /** Writes imported YAML after validating it, returning the stored profile. */
    fun importProfile(
        name: String,
        source: ProfileSource,
        content: String,
        existing: List<Profile>
    ): Result<Profile> {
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

    /** Replaces a profile's content only when the new content parses. */
    fun updateProfile(profile: Profile, content: String): Result<Profile> {
        val error = validateYaml(content)
        if (error != null) {
            val failed = profile.copy(lastError = error)
            saveProfiles(listProfiles().map { if (it.id == profile.id) failed else it })
            return Result.failure(IllegalArgumentException(error))
        }

        val file = File(profile.filePath)
        val backup = file.resolveSibling("${file.name}.bak")
        if (file.exists()) file.copyTo(backup, overwrite = true)
        file.writeText(content)

        val updated = profile.copy(updatedAt = System.currentTimeMillis(), lastError = null)
        saveProfiles(listProfiles().map { if (it.id == profile.id) updated else it })
        return Result.success(updated)
    }

    fun deleteProfile(profile: Profile) {
        runCatching { File(profile.filePath).delete() }
        saveProfiles(listProfiles().filterNot { it.id == profile.id })
    }

    fun renameProfile(profile: Profile, newName: String): Profile {
        val renamed = profile.copy(name = newName)
        saveProfiles(listProfiles().map { if (it.id == profile.id) renamed else it })
        return renamed
    }

    /**
     * Produces the runtime YAML for [profile], adding the controller settings the
     * core needs. Returns the file the core should load.
     */
    fun prepareRuntimeConfig(
        profile: Profile,
        controllerPort: Int,
        controllerSecret: String,
        allowLan: Boolean,
        ipv6: Boolean
    ): Result<File> {
        val source = File(profile.filePath)
        if (!source.exists()) {
            return Result.failure(IllegalStateException("配置文件不存在"))
        }

        val base = source.readText()
        val error = validateYaml(base)
        if (error != null) return Result.failure(IllegalArgumentException(error))

        val overrides = buildString {
            appendLine()
            appendLine("# 由 hopLink 生成，不修改原始配置")
            appendLine("external-controller: 127.0.0.1:$controllerPort")
            appendLine("secret: \"$controllerSecret\"")
            appendLine("allow-lan: $allowLan")
            appendLine("ipv6: $ipv6")
        }

        val runtime = runtimeDir.resolve("runtime.yaml")
        runtime.writeText(base + overrides)
        return Result.success(runtime)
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
        } catch (e: YAMLException) {
            e.message ?: "YAML 解析失败"
        }
    }

    private companion object {
        val ListSerializer = kotlinx.serialization.builtins.ListSerializer(Profile.serializer())
    }
}
