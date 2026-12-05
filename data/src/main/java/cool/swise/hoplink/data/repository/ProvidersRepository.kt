package cool.swise.hoplink.data.repository

import cool.swise.hoplink.mihomo.MihomoApiClient
import cool.swise.hoplink.mihomo.ProviderEntry
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** One proxy or rule provider reported by the core. */
data class ProviderItem(
    val name: String,
    val vehicleType: String,
    val updatedAt: Long,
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
    private val api: MihomoApiClient
) {

    suspend fun load(): ProviderSnapshot {
        val proxies = api.proxyProviders().values.map { it.toItem(isRule = false) }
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

    private fun ProviderEntry.toItem(isRule: Boolean) = ProviderItem(
        name = name,
        vehicleType = vehicleType,
        updatedAt = runCatching { Instant.parse(updatedAt).toEpochMilli() }.getOrDefault(0L),
        ruleCount = ruleCount,
        proxyCount = proxies.size,
        isRule = isRule
    )

}
