package cool.swise.zyvralis.data.repository

import cool.swise.zyvralis.i18n.t

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.data.worker.SubscriptionScheduler
import cool.swise.zyvralis.mihomo.GeoDataInstaller
import cool.swise.zyvralis.mihomo.MihomoConfigManager
import cool.swise.zyvralis.mihomo.MihomoCore
import cool.swise.zyvralis.mihomo.Profile
import cool.swise.zyvralis.mihomo.ProfileSource
import cool.swise.zyvralis.mihomo.ProfileSourceType
import cool.swise.zyvralis.mihomo.SubscriptionDownloader
import cool.swise.zyvralis.service.ProxyVpnService
import cool.swise.zyvralis.service.VpnState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.CancellationException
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
    private val geoData: GeoDataInstaller,
    private val runtimeConfig: RuntimeConfigFactory
) {

    val items: Flow<List<ProfileItem>> = combine(settings.selectedProfileId, ProfileIndexEvents.revision) { selectedId, _ ->
        runCatching {
            configManager.listProfiles()
                .sortedByDescending { it.updatedAt }
                .map { ProfileItem(it, it.id == selectedId) }
        }.getOrElse { emptyList() }
    }

    suspend fun importUrl(name: String, url: String, ageSecretKey: String? = null): Result<Profile> = runCatching {
        val fetch = SubscriptionDownloader.fetch(url, settings.subscriptionUserAgent.first())
        val parsed = SubscriptionDownloader.normalize(url)
        val key = ageSecretKey?.trim()?.takeIf { it.isNotEmpty() }
        validateAgeKey(key)
        validateWithCore(fetch.content, runtimeKey = "url", ageSecretKey = key ?: globalAgeKey())
        val profile = configManager.importProfile(
            name = name,
            source = ProfileSource(ProfileSourceType.Url, parsed),
            content = fetch.content,
            existing = configManager.listProfiles(),
            subscription = fetch.info,
            ageSecretKey = key
        ).getOrThrow()
        selectIfNone(profile)
        schedule(profile, reset = true)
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
        override: Map<*, *>? = null,
        ageSecretKey: String? = null
    ) = withContext(Dispatchers.IO) {
        configManager.validateYaml(content)?.let { error(it) }
        geoData.ensure(configManager.homeDirectory).getOrThrow()
        val runtime = runtimeConfig.prepareFromContent(
            content = content,
            runtimeFile = configManager.validationRuntimeFile(runtimeKey),
            override = override,
            ageSecretKey = ageSecretKey
        )
        MihomoCore.validateConfig(runtime.absolutePath)?.let { error(it) }
    }

    private suspend fun globalAgeKey(): String = settings.ageSecretKey.first()

    /** The key this profile decrypts with: its own key wins over the global one. */
    private suspend fun ageKeyFor(profile: Profile): String =
        profile.ageSecretKey?.takeIf { it.isNotBlank() } ?: globalAgeKey()

    private suspend fun validateAgeKey(key: String?) {
        if (key == null) return
        val valid = withContext(Dispatchers.Default) { MihomoCore.agePublicKey(key) != null }
        if (!valid) error(t("Age 私钥无效"))
    }

    /** Reads a profile and its override off the caller's thread. */
    private suspend fun readForValidation(profile: Profile): Pair<String, Map<*, *>?> =
        withContext(Dispatchers.IO) {
            val content = configManager.readProfileContent(profile)
                ?: error(t("配置文件不存在"))
            content to configManager.overrideMap(profile)
        }

    /** Switches the active profile, reloading the core when it is running. */
    suspend fun select(profile: Profile): Result<Unit> = runCatching {
        val (content, override) = readForValidation(profile)
        validateWithCore(
            content = content,
            runtimeKey = profile.id,
            override = override,
            ageSecretKey = ageKeyFor(profile)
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
        val fetch = try {
            SubscriptionDownloader.fetch(
                profile.source.location,
                settings.subscriptionUserAgent.first()
            )
        } catch (e: CancellationException) {
            // Leaving the screen cancels the download; that is not a failure
            // and must not be persisted as the profile's last error.
            throw e
        } catch (e: Exception) {
            configManager.markProfileError(profile, e.message ?: t("下载失败"))
            bump()
            throw e
        }

        val updated = try {
            configManager.updateProfile(
                profile,
                fetch.content,
                fetch.info ?: profile.subscription
            ).getOrThrow()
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
        SubscriptionScheduler.cancel(context, profile.id)
        if (selected) settings.setSelectedProfile(null)
        bump()
    }

    suspend fun rename(profile: Profile, name: String): Result<Unit> = runCatching {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) error(t("名称不能为空"))
        configManager.renameProfile(profile, trimmed)
        bump()
    }

    /**
     * Saves a URL profile's new address and age key, then fetches it again.
     * The download and validation finish before anything is persisted, so a
     * failure or cancellation leaves the previous profile untouched.
     */
    suspend fun updateSubscription(
        profile: Profile,
        url: String,
        ageSecretKey: String?
    ): Result<Unit> = runCatching {
        if (profile.source.type != ProfileSourceType.Url) error(t("本地配置没有订阅地址"))
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            error(t("订阅地址必须以 http:// 或 https:// 开头"))
        }
        val key = ageSecretKey?.trim()?.takeIf { it.isNotEmpty() }
        validateAgeKey(key)
        val location = SubscriptionDownloader.normalize(trimmed)

        val fetch = try {
            SubscriptionDownloader.fetch(location, settings.subscriptionUserAgent.first())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            configManager.markProfileError(profile, e.message ?: t("下载失败"))
            bump()
            throw e
        }

        validateWithCore(
            content = fetch.content,
            runtimeKey = "subscription-${profile.id}",
            override = configManager.overrideMap(profile),
            ageSecretKey = key ?: globalAgeKey()
        )

        val updated = configManager.updateSubscription(
            profile = profile,
            location = location,
            ageSecretKey = key
        )
        val applied = try {
            configManager.updateProfile(
                profile = updated,
                content = fetch.content,
                subscription = fetch.info ?: profile.subscription
            ).getOrThrow()
        } catch (e: Exception) {
            configManager.updateSubscription(
                profile = updated,
                location = profile.source.location,
                ageSecretKey = profile.ageSecretKey
            )
            bump()
            throw e
        }
        bump()

        if (applied.id == settings.selectedProfileId.first() &&
            ProxyVpnService.state.value == VpnState.Connected
        ) {
            val reload = proxyRepository.reloadProfile()
            if (reload.isFailure) {
                configManager.restoreBackup(applied)
                configManager.updateSubscription(
                    profile = applied,
                    location = profile.source.location,
                    ageSecretKey = profile.ageSecretKey
                )
                configManager.markProfileError(profile, t("新配置无法应用，已恢复备份"))
                bump()
                error(reload.exceptionOrNull()?.message ?: t("新配置无法应用"))
            }
        }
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
            override = configManager.overrideMap(profile),
            ageSecretKey = ageKeyFor(profile)
        )
    }

    suspend fun duplicate(profile: Profile): Result<Profile> = runCatching {
        val copy = withContext(Dispatchers.IO) { configManager.duplicateProfile(profile) }
        schedule(copy, reset = true)
        bump()
        copy
    }

    /** Sets a per-profile refresh period; null follows the global setting. */
    suspend fun setAutoUpdate(profile: Profile, hours: Int?): Result<Unit> = runCatching {
        val updated = configManager.setAutoUpdate(profile, hours).getOrThrow()
        schedule(updated, reset = true)
        bump()
    }

    /** Applies the current global interval and User-Agent to one profile. */
    private suspend fun schedule(profile: Profile, reset: Boolean) {
        SubscriptionScheduler.schedule(
            context,
            profile,
            settings.updateIntervalHours.first(),
            settings.subscriptionUserAgent.first(),
            reset = reset
        )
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
                    override = configManager.parseOverride(content),
                    ageSecretKey = ageKeyFor(profile)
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
            override = configManager.parseOverride(content),
            ageSecretKey = ageKeyFor(profile)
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
                    override = configManager.readOverride(profile),
                    autoUpdateHours = profile.autoUpdateHours,
                    ageSecretKey = profile.ageSecretKey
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
                existing = configManager.listProfiles(),
                ageSecretKey = entry.ageSecretKey
            ).onSuccess { profile ->
                entry.override?.let { override ->
                    configManager.writeOverride(profile, override).getOrThrow()
                }
                val imported = entry.autoUpdateHours
                    ?.let { configManager.setAutoUpdate(profile, it).getOrThrow() }
                    ?: profile
                created += imported
            }
        }
        if (created.isEmpty()) error(t("备份中的配置都无法导入"))
        if (settings.selectedProfileId.first() == null) {
            settings.setSelectedProfile(created.first().id)
        }
        created.forEach { schedule(it, reset = true) }
        bump()
        created.size
    }

    /** Parses the runtime configuration with the core, catching invalid YAML early. */
    suspend fun validate(profile: Profile): Result<Unit> = runCatching {
        val (content, override) = readForValidation(profile)
        validateWithCore(
            content = content,
            runtimeKey = profile.id,
            override = override,
            ageSecretKey = ageKeyFor(profile)
        )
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
