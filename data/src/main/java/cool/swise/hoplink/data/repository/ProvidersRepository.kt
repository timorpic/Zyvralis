package cool.swise.hoplink.data.repository

import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.mihomo.MihomoApiClient
import cool.swise.hoplink.mihomo.ProviderEntry
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/** One proxy or rule provider reported by the core. */
data class ProviderItem(
    val name: String,
    val vehicleType: String,
    val updatedAt: String,
    val ruleCount: Int,
    val proxyCount: Int,
    val isRule: Boolean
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
    private val settings: SettingsStore
) {

    private val timeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")

    suspend fun load(): ProviderSnapshot {
        configure()
        val proxies = api.proxyProviders().values.map { it.toItem(isRule = false) }
        val rules = api.ruleProviders().values.map { it.toItem(isRule = true) }
        return ProviderSnapshot(
            proxyProviders = proxies.sortedBy { it.name },
            ruleProviders = rules.sortedBy { it.name }
        )
    }

    suspend fun update(item: ProviderItem) {
        configure()
        api.updateProvider(item.name, rule = item.isRule)
    }

    suspend fun healthCheck(item: ProviderItem) {
        configure()
        if (!item.isRule) api.healthCheckProvider(item.name)
    }

    private suspend fun configure() {
        api.configure(
            settings.ensureControllerPort(),
            settings.ensureControllerSecret()
        )
    }

    private fun ProviderEntry.toItem(isRule: Boolean) = ProviderItem(
        name = name,
        vehicleType = vehicleType,
        updatedAt = formatTime(updatedAt),
        ruleCount = ruleCount,
        proxyCount = proxies.size,
        isRule = isRule
    )

    private fun formatTime(raw: String): String {
        if (raw.isBlank()) return ""
        return runCatching {
            Instant.parse(raw).atZone(ZoneId.systemDefault()).format(timeFormatter)
        }.getOrDefault(raw)
    }
}
