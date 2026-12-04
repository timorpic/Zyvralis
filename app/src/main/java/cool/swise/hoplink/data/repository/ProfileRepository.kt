package cool.swise.hoplink.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import cool.swise.hoplink.data.settings.SettingsStore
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
import kotlinx.coroutines.flow.MutableStateFlow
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
    private val proxyRepository: ProxyRepository
) {

    private val revision = MutableStateFlow(0)

    val items: Flow<List<ProfileItem>> = combine(settings.selectedProfileId, revision) { selectedId, _ ->
        runCatching {
            configManager.listProfiles()
                .sortedByDescending { it.updatedAt }
                .map { ProfileItem(it, it.id == selectedId) }
        }.getOrElse { emptyList() }
    }

    suspend fun importUrl(name: String, url: String): Result<Profile> = runCatching {
        val content = SubscriptionDownloader.download(url)
        val parsed = SubscriptionDownloader.normalize(url)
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
            } ?: error("无法读取文件")

            importFile(
                name = displayName.substringBeforeLast('.').ifBlank { "本地配置" },
                content = content,
                location = uri.toString()
            ).getOrThrow()
        }
    }

    suspend fun importFile(name: String, content: String, location: String): Result<Profile> = runCatching {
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

    /** Switches the active profile, reloading the core when it is running. */
    suspend fun select(profile: Profile): Result<Unit> = runCatching {
        val content = configManager.readProfileContent(profile)
            ?: error("配置文件不存在")
        configManager.validateYaml(content)?.let { error(it) }

        val previous = settings.selectedProfileId.first()
        settings.setSelectedProfile(profile.id)

        if (ProxyVpnService.state.value == VpnState.Connected) {
            val reload = proxyRepository.reloadProfile()
            if (reload.isFailure) {
                settings.setSelectedProfile(previous)
                proxyRepository.reloadProfile()
                error(reload.exceptionOrNull()?.message ?: "切换配置失败")
            }
        }
        bump()
    }

    /** Re-downloads a URL profile; a failed update never replaces the old file. */
    suspend fun update(profile: Profile): Result<Unit> = runCatching {
        if (profile.source.type != ProfileSourceType.Url) {
            error("本地配置不支持在线更新")
        }
        val content = try {
            SubscriptionDownloader.download(profile.source.location)
        } catch (e: Exception) {
            configManager.markProfileError(profile, e.message ?: "下载失败")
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
                configManager.markProfileError(updated, "新配置无法应用，已恢复备份")
                bump()
                error(reload.exceptionOrNull()?.message ?: "新配置无法应用")
            }
        }
        bump()
    }

    suspend fun delete(profile: Profile): Result<Unit> = runCatching {
        val selected = profile.id == settings.selectedProfileId.first()
        if (selected && ProxyVpnService.state.value == VpnState.Connected) {
            error("请先断开连接再删除当前配置")
        }
        configManager.deleteProfile(profile)
        if (selected) settings.setSelectedProfile(null)
        bump()
    }

    suspend fun rename(profile: Profile, name: String): Result<Unit> = runCatching {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) error("名称不能为空")
        configManager.renameProfile(profile, trimmed)
        bump()
    }

    /** Parses the runtime configuration with the core, catching invalid YAML early. */
    suspend fun validate(profile: Profile): Result<Unit> = runCatching {
        val content = configManager.readProfileContent(profile) ?: error("配置文件不存在")
        configManager.validateYaml(content)?.let { error(it) }

        val runtime = configManager.prepareRuntimeConfig(
            profile = profile,
            controllerPort = settings.ensureControllerPort(),
            controllerSecret = settings.ensureControllerSecret(),
            allowLan = settings.allowLan.first(),
            ipv6 = settings.ipv6Enabled.first(),
            runtimeFile = configManager.validationRuntimeFile(profile.id)
        ).getOrThrow()
        MihomoCore.validateConfig(runtime.absolutePath)?.let { error(it) }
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
        return "本地配置"
    }

    private suspend fun selectIfNone(profile: Profile) {
        if (settings.selectedProfileId.first() == null) {
            settings.setSelectedProfile(profile.id)
        }
    }

    private fun bump() {
        revision.value += 1
    }


}
