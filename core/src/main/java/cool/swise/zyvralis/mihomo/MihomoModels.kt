package cool.swise.zyvralis.mihomo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VersionResponse(val version: String = "", val meta: Boolean = false)

@Serializable
data class TrafficResponse(
    val up: Long = 0,
    val down: Long = 0,
    @SerialName("upTotal") val upTotal: Long = 0,
    @SerialName("downTotal") val downTotal: Long = 0
)

@Serializable
data class GeneralConfig(
    val mode: String = "rule",
    @SerialName("log-level") val logLevel: String = "info",
    val ipv6: Boolean = false,
    @SerialName("allow-lan") val allowLan: Boolean = false
)

@Serializable
data class ProxiesResponse(val proxies: Map<String, ProxyEntry> = emptyMap())

@Serializable
data class ProxyEntry(
    val name: String = "",
    val type: String = "",
    val now: String? = null,
    val all: List<String>? = null,
    val alive: Boolean = true,
    val history: List<DelayHistory> = emptyList()
) {
    val latestDelay: Int?
        get() = history.lastOrNull()?.delay?.takeIf { it > 0 }

    val isGroup: Boolean
        get() = all != null
}

@Serializable
data class DelayHistory(val time: String = "", val delay: Int = 0)

/** Traffic counters a subscription reports in its `subscription-userinfo` header. */
@Serializable
data class SubscriptionInfo(
    val upload: Long = 0,
    val download: Long = 0,
    val total: Long = 0,
    val expire: Long = 0
) {
    val used: Long
        get() = upload + download
}

@Serializable
data class RulesResponse(val rules: List<RuleEntry> = emptyList())

@Serializable
data class RuleEntry(
    val index: Int = 0,
    val type: String = "",
    val payload: String = "",
    val proxy: String = "",
    val size: Int = -1,
    val extra: RuleExtra? = null
) {
    val disabled: Boolean
        get() = extra?.disabled == true
}

@Serializable
data class RuleExtra(
    val disabled: Boolean = false,
    @SerialName("hitCount") val hitCount: Long = 0
)

@Serializable
data class ProvidersResponse(val providers: Map<String, ProviderEntry> = emptyMap())

@Serializable
data class ProviderEntry(
    val name: String = "",
    val type: String = "",
    val vehicleType: String = "",
    val updatedAt: String = "",
    val ruleCount: Int = 0,
    val proxies: List<ProxyEntry> = emptyList()
)

@Serializable
data class DelayResponse(val delays: Map<String, Long> = emptyMap())

@Serializable
data class ConnectionsResponse(
    @SerialName("downloadTotal") val downloadTotal: Long = 0,
    @SerialName("uploadTotal") val uploadTotal: Long = 0,
    val connections: List<ConnectionEntry> = emptyList()
)

@Serializable
data class ConnectionEntry(
    val id: String = "",
    val upload: Long = 0,
    val download: Long = 0,
    @SerialName("start") val start: String = "",
    val chains: List<String> = emptyList(),
    val rule: String = "",
    @SerialName("rulePayload") val rulePayload: String = "",
    val metadata: ConnectionMetadata = ConnectionMetadata()
)

@Serializable
data class ConnectionMetadata(
    val network: String = "",
    val type: String = "",
    @SerialName("host") val host: String = "",
    @SerialName("destinationIP") val destinationIp: String = "",
    @SerialName("destinationPort") val destinationPort: String = "",
    @SerialName("sourceIP") val sourceIp: String = "",
    @SerialName("sourcePort") val sourcePort: String = "",
    @SerialName("process") val process: String = "",
    @SerialName("processPath") val processPath: String = ""
)
