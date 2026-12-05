package cool.swise.hoplink.data.repository

import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.mihomo.MihomoApiClient
import cool.swise.hoplink.mihomo.RuleEntry
import javax.inject.Inject
import javax.inject.Singleton

/** A rule row with its target policy, read from the running core. */
data class RuleUi(
    val index: Int,
    val type: String,
    val payload: String,
    val proxy: String,
    val hitCount: Long,
    val disabled: Boolean
)

@Singleton
class RulesRepository @Inject constructor(
    private val settings: SettingsStore,
    private val api: MihomoApiClient
) {

    suspend fun load(): Result<List<RuleUi>> = runCatching {
        configure()
        api.rules().map { it.toUi() }
    }

    suspend fun updateGeo(): Result<Unit> = runCatching {
        configure()
        api.updateGeoDatabases()
    }

    suspend fun flushFakeIp(): Result<Unit> = runCatching {
        configure()
        api.flushFakeIp()
    }

    suspend fun flushDns(): Result<Unit> = runCatching {
        configure()
        api.flushDnsCache()
    }

    private suspend fun configure() {
        api.configure(settings.ensureControllerPort(), settings.ensureControllerSecret())
    }

    private fun RuleEntry.toUi() = RuleUi(
        index = index,
        type = type,
        payload = payload,
        proxy = proxy,
        hitCount = extra?.hitCount ?: 0,
        disabled = disabled
    )
}
