package cool.swise.zyvralis.data.repository

import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.mihomo.MihomoApiClient
import cool.swise.zyvralis.mihomo.MihomoConfigManager
import cool.swise.zyvralis.mihomo.ProviderEntry
import java.io.File
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** One proxy or rule provider reported by the core. */
data class ProviderItem(
    val name: String,
    val vehicleType: String,
    val updatedAt: Long,
    val ruleCount: Int,
    val proxyCount: Int,
    val isRule: Boolean,
    val icon: String? = null
)

/** Distinguishes proxy and rule providers that share a name. */
val ProviderItem.busyKey: String
    get() = (if (isRule) "rule:" else "proxy:") + name

data class ProviderSnapshot(
    val proxyProviders: List<ProviderItem>,
    val ruleProviders: List<ProviderItem>
)

/** Reads and refreshes the proxy/rule providers loaded by the core. */
@Singleton
class ProvidersRepository @Inject constructor(
    private val api: MihomoApiClient,
    private val configManager: MihomoConfigManager,
    private val settings: SettingsStore
) {

    @Volatile
    private var iconsKey: String? = null

    @Volatile
    private var icons: Map<String, String> = emptyMap()

    suspend fun load(): ProviderSnapshot {
        val providerIcons = providerIcons()
        val proxies = api.proxyProviders().values.map {
            it.toItem(isRule = false, icon = providerIcons[it.name])
        }
        val rules = api.ruleProviders().values.map { it.toItem(isRule = true) }
        return ProviderSnapshot(
            proxyProviders = proxies.sortedBy { it.name },
            ruleProviders = rules.sortedBy { it.name }
        )
    }

    suspend fun update(item: ProviderItem) {
        api.updateProvider(item.name, rule = item.isRule)
    }

    suspend fun healthCheck(item: ProviderItem) {
        if (!item.isRule) api.healthCheckProvider(item.name)
    }

    /** Provider icons declared by the selected profile, cached per profile version. */
    private suspend fun providerIcons(): Map<String, String> = withContext(Dispatchers.IO) {
        runCatching {
            val profileId = settings.selectedProfileId.first()
                ?: return@runCatching emptyMap<String, String>()
            val profile = configManager.listProfiles().firstOrNull { it.id == profileId }
                ?: return@runCatching emptyMap<String, String>()
            val key = "${profile.id}:${profile.updatedAt}:" +
                "${File(profile.filePath).lastModified()}:${configManager.overrideRevision(profile)}"
            if (key == iconsKey) return@runCatching icons
            val loaded = configManager.proxyProviderIcons(profile)
                ?: return@runCatching emptyMap<String, String>()
            iconsKey = key
            icons = loaded
            loaded
        }.getOrDefault(emptyMap())
    }

    private fun ProviderEntry.toItem(isRule: Boolean, icon: String? = null) = ProviderItem(
        name = name,
        vehicleType = vehicleType,
        updatedAt = runCatching { Instant.parse(updatedAt).toEpochMilli() }.getOrDefault(0L),
        ruleCount = ruleCount,
        proxyCount = proxies.size,
        isRule = isRule,
        icon = icon?.takeIf { it.isNotBlank() }
    )

}
