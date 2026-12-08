package cool.swise.zyvralis.data.repository

import cool.swise.zyvralis.mihomo.MihomoApiClient
import cool.swise.zyvralis.mihomo.RuleEntry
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
    private val api: MihomoApiClient
) {

    suspend fun load(): Result<List<RuleUi>> = runCatching {
        api.rules().map { it.toUi() }
    }

    suspend fun setDisabled(index: Int, disabled: Boolean): Result<Unit> = runCatching {
        api.setRuleDisabled(index, disabled)
    }

    suspend fun updateGeo(): Result<Unit> = runCatching {
        api.updateGeoDatabases()
    }

    suspend fun flushFakeIp(): Result<Unit> = runCatching {
        api.flushFakeIp()
    }

    suspend fun flushDns(): Result<Unit> = runCatching {
        api.flushDnsCache()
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
