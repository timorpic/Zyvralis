package cool.swise.hoplink.data.repository

import cool.swise.hoplink.i18n.t

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.mihomo.GeoDataInstaller
import cool.swise.hoplink.mihomo.MihomoConfigManager
import cool.swise.hoplink.mihomo.MihomoCore
import cool.swise.hoplink.mihomo.Profile
import cool.swise.hoplink.mihomo.ProfileSource
import cool.swise.hoplink.mihomo.ProfileSourceType
import cool.swise.hoplink.mihomo.SubscriptionDownloader
import cool.swise.hoplink.service.ProxyVpnService
import cool.swise.hoplink.service.VpnState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class ProfileItem(val profile: Profile, val selected: Boolean)

@Singleton
class ProfileRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsStore,
    private val configManager: MihomoConfigManager,
    private val proxyRepository: ProxyRepository,
    private val geoData: GeoDataInstaller
) {

    val items: Flow<List<ProfileItem>> = combine(settings.selectedProfileId, ProfileIndexEvents.revision) { selectedId, _ ->
        runCatching {
            configManager.listProfiles()
                .sortedByDescending { it.updatedAt }
                .map { ProfileItem(it, it.id == selectedId) }
        }.getOrElse { emptyList() }
    }

    suspend fun importUrl(name: String, url: String): Result<Profile> = runCatching {
        val content = SubscriptionDownloader.download(url)
        val parsed = SubscriptionDownloader.normalize(url)
        validateWithCore(content, runtimeKey = "url")
        val profile = configManager.importProfile(
            name = name,
            source = ProfileSource(ProfileSourceType.Url, parsed),
            content = content,
            existing = configManager.listProfiles()
        ).getOrThrow()
        selectIfNone(profile)
        bump()
        profile
    }

    suspend fun importFile(uri: Uri): Result<Profile> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val displayName = queryDisplayName(uri)
            val content = resolver.openInputStream(uri)?.use { stream ->
                stream.readBytes().toString(Charsets.UTF_8)
            } ?: error(t("无法读取文件"))

            importFile(
                name = displayName.substringBeforeLast('.').ifBlank { t("本地配置") },
                content = content,
                location = uri.toString()
            ).getOrThrow()
        }
    }

    suspend fun importFile(name: String, content: String, location: String): Result<Profile> = runCatching {
        validateWithCore(content, runtimeKey = "file")
        val profile = configManager.importProfile(
            name = name,
            source = ProfileSource(ProfileSourceType.File, location),
            content = content,
            existing = configManager.listProfiles()
        ).getOrThrow()
        selectIfNone(profile)
        bump()
        profile
    }

    /**
     * Runs the core's own parser over the YAML before it is stored. This is the
     * only validator: it understands rules, providers and proxies, which a plain
     * YAML parser cannot check.
     */
    private suspend fun validateWithCore(
        content: String,
        runtimeKey: String,
        override: Map<*, *>? = null
    ) = withContext(Dispatchers.IO) {
        configManager.validateYaml(content)?.let { error(it) }
        geoData.ensure(configManager.homeDirectory).getOrThrow()
        val runtime = configManager.prepareRuntimeConfigFromContent(
            content = content,
            controllerPort = settings.ensureControllerPort(),
            controllerSecret = settings.ensureControllerSecret(),
            allowLan = settings.allowLan.first(),
            ipv6 = settings.ipv6Enabled.first(),
            logLevel = settings.logLevel.first(),
            runtimeFile = configManager.validationRuntimeFile(runtimeKey),
            override = override
        ).getOrThrow()
        MihomoCore.validateConfig(runtime.absolutePath)?.let { error(it) }
    }

    /** Switches the active profile, reloading the core when it is running. */
    suspend fun select(profile: Profile): Result<Unit> = runCatching {
        val content = configManager.readProfileContent(profile)
            ?: error(t("配置文件不存在"))
        validateWithCore(
            content = content,
            runtimeKey = profile.id,
            override = configManager.overrideMap(profile)
        )

        val previous = settings.selectedProfileId.first()
        settings.setSelectedProfile(profile.id)

        if (ProxyVpnService.state.value == VpnState.Connected) {
            val reload = proxyRepository.reloadProfile()
            if (reload.isFailure) {
                settings.setSelectedProfile(previous)
                proxyRepository.reloadProfile()
                error(reload.exceptionOrNull()?.message ?: t("切换配置失败"))
            }
        }
        bump()
    }

    /** Re-downloads a URL profile; a failed update never replaces the old file. */
    suspend fun update(profile: Profile): Result<Unit> = runCatching {
        if (profile.source.type != ProfileSourceType.Url) {
            error(t("本地配置不支持在线更新"))
        }
        val content = try {
            SubscriptionDownloader.download(profile.source.location)
        } catch (e: Exception) {
            configManager.markProfileError(profile, e.message ?: t("下载失败"))
            bump()
            throw e
        }

        val updated = try {
            configManager.updateProfile(profile, content).getOrThrow()
        } catch (e: Exception) {
            bump()
            throw e
        }

        if (updated.id == settings.selectedProfileId.first() &&
            ProxyVpnService.state.value == VpnState.Connected
        ) {
            val reload = proxyRepository.reloadProfile()
            if (reload.isFailure) {
                configManager.restoreBackup(updated)
                configManager.markProfileError(updated, t("新配置无法应用，已恢复备份"))
                bump()
                error(reload.exceptionOrNull()?.message ?: t("新配置无法应用"))
            }
        }
        bump()
    }

    suspend fun delete(profile: Profile): Result<Unit> = runCatching {
        val selected = profile.id == settings.selectedProfileId.first()
        if (selected && ProxyVpnService.state.value == VpnState.Connected) {
            error(t("请先断开连接再删除当前配置"))
        }
        configManager.deleteProfile(profile)
        if (selected) settings.setSelectedProfile(null)
        bump()
    }

    suspend fun rename(profile: Profile, name: String): Result<Unit> = runCatching {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) error(t("名称不能为空"))
        configManager.renameProfile(profile, trimmed)
        bump()
    }

    fun profile(id: String): Profile? = configManager.listProfiles().firstOrNull { it.id == id }

    fun readContent(profile: Profile): String? = configManager.readProfileContent(profile)

    /** Writes editor content, keeping the previous file as a backup. */
    suspend fun saveContent(profile: Profile, content: String): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val updated = configManager.updateProfile(profile, content).getOrThrow()
            if (updated.id == settings.selectedProfileId.first() &&
                ProxyVpnService.state.value == VpnState.Connected
            ) {
                val reload = proxyRepository.reloadProfile()
                if (reload.isFailure) {
                    val restored = configManager.restoreBackup(updated)
                    val detail = if (restored) {
                        t("新配置无法应用，已恢复备份")
                    } else {
                        t("新配置无法应用，且没有可恢复的备份")
                    }
                    configManager.markProfileError(updated, detail)
                    bump()
                    error(detail)
                }
            }
            bump()
        }
    }

    /** Validates unsaved editor content without touching the live config. */
    suspend fun validateContent(profile: Profile, content: String): Result<Unit> = runCatching {
        validateWithCore(
            content = content,
            runtimeKey = "editor-${profile.id}",
            override = configManager.overrideMap(profile)
        )
    }

    suspend fun duplicate(profile: Profile): Result<Profile> = runCatching {
        withContext(Dispatchers.IO) { configManager.duplicateProfile(profile) }.also { bump() }
    }

    fun readOverride(profile: Profile): String? = configManager.readOverride(profile)

    /** Stores override text and reloads the core when this profile is active. */
    suspend fun saveOverride(profile: Profile, content: String): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val previous = configManager.readOverride(profile)
            if (content.isNotBlank()) {
                val base = configManager.readProfileContent(profile)
                    ?: error(t("配置文件不存在"))
                validateWithCore(
                    content = base,
                    runtimeKey = "save-${profile.id}",
                    override = configManager.parseOverride(content)
                )
            }
            configManager.writeOverride(profile, content).getOrThrow()
            if (profile.id == settings.selectedProfileId.first() &&
                ProxyVpnService.state.value == VpnState.Connected
            ) {
                val reload = proxyRepository.reloadProfile()
                if (reload.isFailure) {
                    configManager.writeOverride(profile, previous ?: "").getOrThrow()
                    error(t("覆写无法应用，已恢复原覆写"))
                }
            }
            bump()
        }
    }

    /** Validates the merged result of the profile and the unsaved override. */
    suspend fun validateOverride(profile: Profile, content: String): Result<Unit> = runCatching {
        val base = configManager.readProfileContent(profile) ?: error(t("配置文件不存在"))
        configManager.validateOverride(content)?.let { error(it) }
        validateWithCore(
            content = base,
            runtimeKey = "override-${profile.id}",
            override = configManager.parseOverride(content)
        )
    }

    /** Restores the file saved before the last write. */
    suspend fun restorePrevious(profile: Profile): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            if (!configManager.restoreBackup(profile)) error(t("没有可恢复的备份"))
            val reloadFailed = profile.id == settings.selectedProfileId.first() &&
                ProxyVpnService.state.value == VpnState.Connected &&
                proxyRepository.reloadProfile().isFailure
            bump()
            if (reloadFailed) error(t("文件已恢复，请重启内核使其生效"))
        }
    }

    /** Serializes every user profile, including its YAML, for export. */
    fun exportBackup(): Result<String> = runCatching {
        val profiles = configManager.listProfiles()
            .filterNot { it.id == BOOTSTRAP_PROFILE_ID }
            .mapNotNull { profile ->
                val content = configManager.readProfileContent(profile) ?: return@mapNotNull null
                ProfileBackupEntry(
                    name = profile.name,
                    type = profile.source.type.name,
                    location = profile.source.location,
                    content = content,
                    override = configManager.readOverride(profile)
                )
            }
        encodeProfileBackup(profiles)
    }

    /** Imports profiles from an exported backup file. */
    suspend fun importBackup(text: String): Result<Int> = runCatching {
        val entries = decodeProfileBackup(text)
        if (entries.isEmpty()) error(t("备份中没有配置"))
        val created = mutableListOf<Profile>()
        entries.forEach { entry ->
            val type = runCatching { ProfileSourceType.valueOf(entry.type) }
                .getOrDefault(ProfileSourceType.File)
            configManager.importProfile(
                name = entry.name,
                source = ProfileSource(type, entry.location),
                content = entry.content,
                existing = configManager.listProfiles()
            ).onSuccess { profile ->
                entry.override?.let { override ->
                    configManager.writeOverride(profile, override).getOrThrow()
                }
                created += profile
            }
        }
        if (created.isEmpty()) error(t("备份中的配置都无法导入"))
        if (settings.selectedProfileId.first() == null) {
            settings.setSelectedProfile(created.first().id)
        }
        bump()
        created.size
    }

    /** Parses the runtime configuration with the core, catching invalid YAML early. */
    suspend fun validate(profile: Profile): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val content = configManager.readProfileContent(profile) ?: error(t("配置文件不存在"))
            configManager.validateYaml(content)?.let { error(it) }
            geoData.ensure(configManager.homeDirectory).getOrThrow()

            val runtime = configManager.prepareRuntimeConfig(
                profile = profile,
                controllerPort = settings.ensureControllerPort(),
                controllerSecret = settings.ensureControllerSecret(),
                allowLan = settings.allowLan.first(),
                ipv6 = settings.ipv6Enabled.first(),
                logLevel = settings.logLevel.first(),
                runtimeFile = configManager.validationRuntimeFile(profile.id)
            ).getOrThrow()
            MihomoCore.validateConfig(runtime.absolutePath)?.let { error(it) }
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
        return t("本地配置")
    }

    private suspend fun selectIfNone(profile: Profile) {
        if (settings.selectedProfileId.first() == null) {
            settings.setSelectedProfile(profile.id)
        }
    }

    private fun bump() {
        ProfileIndexEvents.bump()
    }

    private companion object {
        const val BOOTSTRAP_PROFILE_ID = "bootstrap-direct"
    }


}
