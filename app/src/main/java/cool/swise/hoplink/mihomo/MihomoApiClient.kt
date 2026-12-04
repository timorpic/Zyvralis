package cool.swise.hoplink.mihomo

import cool.swise.hoplink.i18n.t

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/** Failure modes the UI has to tell apart. */
sealed class MihomoApiError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Unauthorized : MihomoApiError(t("内核鉴权失败"))
    class NotRunning : MihomoApiError(t("内核未运行"))
    class Timeout : MihomoApiError(t("请求内核超时"))
    class BadResponse(val status: Int, val body: String) : MihomoApiError(t("内核返回 %d", status))
    class Network(cause: Throwable) : MihomoApiError(t("无法连接内核"), cause)
}

/**
 * Client for the core's RESTful External Controller.
 *
 * The controller listens on loopback only, so a plain OkHttp client is enough;
 * no proxy handling is involved because the app itself is excluded from the VPN.
 */
class MihomoApiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    // GeoIP/GeoSite downloads run synchronously inside the controller and can
    // take minutes, so that request needs a much longer read timeout.
    private val longClient = client.newBuilder()
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var baseUrl: String? = null

    @Volatile
    private var secret: String = ""

    fun configure(port: Int, secret: String) {
        baseUrl = "http://127.0.0.1:$port"
        this.secret = secret
    }

    fun clear() {
        baseUrl = null
        secret = ""
    }

    suspend fun version(): String = get("/version", VersionResponse.serializer()).version

    suspend fun config(): GeneralConfig = get("/configs", GeneralConfig.serializer())

    suspend fun traffic(): TrafficResponse = get("/traffic", TrafficResponse.serializer())

    suspend fun proxies(): Map<String, ProxyEntry> {
        val response = get("/proxies", ProxiesResponse.serializer())
        return response.proxies
    }

    suspend fun connections(): ConnectionsResponse = get("/connections", ConnectionsResponse.serializer())

    suspend fun rules(): List<RuleEntry> = get("/rules", RulesResponse.serializer()).rules

    suspend fun proxyProviders(): Map<String, ProviderEntry> =
        get("/providers/proxies", ProvidersResponse.serializer()).providers

    suspend fun ruleProviders(): Map<String, ProviderEntry> =
        get("/providers/rules", ProvidersResponse.serializer()).providers

    /** Re-fetches a provider's source file and reloads it into the core. */
    suspend fun updateProvider(name: String, rule: Boolean) {
        val kind = if (rule) "rules" else "proxies"
        // The core downloads the whole provider before answering.
        request(
            Request.Builder().url(url("/providers/$kind/${name.encodePath()}")).put(EMPTY_BODY),
            httpClient = longClient
        ).use { }
    }

    /** Runs a health check over every proxy in the provider. */
    suspend fun healthCheckProvider(name: String) {
        request(
            Request.Builder().url(url("/providers/proxies/${name.encodePath()}/healthcheck")).get(),
            httpClient = longClient
        ).use { }
    }

    /** Updates a subset of the live general config (mode, log level, ipv6, allow-lan...). */
    suspend fun patchConfig(patchJson: String) {
        request(
            Request.Builder()
                .url(url("/configs"))
                .patch(patchJson.toRequestBody(JSON_MEDIA_TYPE))
        ).use { }
    }

    suspend fun updateGeoDatabases() {
        request(Request.Builder().url(url("/configs/geo")).post(EMPTY_BODY), longClient).use { }
    }

    suspend fun flushFakeIp() {
        request(Request.Builder().url(url("/cache/fakeip/flush")).post(EMPTY_BODY)).use { }
    }

    suspend fun flushDnsCache() {
        request(Request.Builder().url(url("/cache/dns/flush")).post(EMPTY_BODY)).use { }
    }

    suspend fun closeConnection(id: String) = delete("/connections/$id")

    suspend fun closeAllConnections() = delete("/connections")

    suspend fun setMode(mode: String) {
        val body = """{"mode":"$mode"}""".toRequestBody(JSON_MEDIA_TYPE)
        request(Request.Builder().url(url("/configs")).patch(body)).use { }
    }

    suspend fun selectProxy(group: String, name: String) {
        val body = """{"name":"$name"}""".toRequestBody(JSON_MEDIA_TYPE)
        request(Request.Builder().url(url("/proxies/${group.encodePath()}")).put(body)).use { }
    }

    suspend fun testGroupDelay(group: String, url: String, timeoutMs: Int): Map<String, Long> {
        val response = get(
            "/group/${group.encodePath()}/delay?url=${url.encodeQuery()}&timeout=$timeoutMs",
            DelayResponse.serializer()
        )
        return response.delays
    }

    suspend fun testNodeDelay(name: String, url: String, timeoutMs: Int): Long {
        val response = get(
            "/proxies/${name.encodePath()}/delay?url=${url.encodeQuery()}&timeout=$timeoutMs",
            ProxyDelayResponse.serializer()
        )
        return response.delay
    }

    private fun url(path: String): HttpUrl {
        val base = baseUrl ?: throw MihomoApiError.NotRunning()
        return (base + path).toHttpUrlOrNull() ?: throw MihomoApiError.NotRunning()
    }

    private suspend fun <T> get(path: String, serializer: DeserializationStrategy<T>): T {
        val response = request(Request.Builder().url(url(path)).get(), retries = 1)
        return decode(response, serializer)
    }

    private suspend fun delete(path: String) {
        request(Request.Builder().url(url(path)).delete()).use { }
    }

    private suspend fun request(
        builder: Request.Builder,
        httpClient: OkHttpClient = client,
        retries: Int = 0
    ): Response {
        val request = builder
            .header("Authorization", "Bearer $secret")
            .build()
        var attempt = 0
        while (true) {
            try {
                return withContext(Dispatchers.IO) {
                    val response = httpClient.newCall(request).execute()
                    if (response.code == 401) {
                        response.close()
                        throw MihomoApiError.Unauthorized()
                    }
                    if (!response.isSuccessful) {
                        val code = response.code
                        val body = response.body?.string().orEmpty()
                        response.close()
                        throw MihomoApiError.BadResponse(code, body)
                    }
                    response
                }
            } catch (e: IOException) {
                // Reads are safe to repeat; the controller can briefly refuse
                // connections while the core is still starting.
                if (attempt >= retries) throw MihomoApiError.Network(e)
                attempt++
                delay(RETRY_DELAY_MS)
            }
        }
    }

    private suspend fun <T> decode(
        response: Response,
        serializer: DeserializationStrategy<T>
    ): T = withContext(Dispatchers.IO) {
        response.use {
            val body = it.body?.string().orEmpty()
            if (!it.isSuccessful) {
                throw MihomoApiError.BadResponse(it.code, body)
            }
            try {
                json.decodeFromString(serializer, body)
            } catch (e: Exception) {
                throw MihomoApiError.BadResponse(it.code, body)
            }
        }
    }

    private fun String.encodePath(): String =
        java.net.URLEncoder.encode(this, "UTF-8").replace("+", "%20")

    private fun String.encodeQuery(): String =
        java.net.URLEncoder.encode(this, "UTF-8").replace("+", "%20")

    private companion object {
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
        val EMPTY_BODY = ByteArray(0).toRequestBody(null)
        const val RETRY_DELAY_MS = 200L
    }
}

@Serializable
data class TrafficResponse(
    val up: Long = 0,
    val down: Long = 0,
    val upTotal: Long = 0,
    val downTotal: Long = 0
)

@Serializable
data class VersionResponse(val version: String = "", val meta: Boolean = false)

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
    val proxies: List<kotlinx.serialization.json.JsonElement> = emptyList()
)

@Serializable
data class DelayResponse(val delays: Map<String, Long> = emptyMap())

@Serializable
data class ProxyDelayResponse(val delay: Long = 0)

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
    @SerialName("host") val host: String = "",
    @SerialName("destinationIP") val destinationIp: String = "",
    @SerialName("destinationPort") val destinationPort: Int = 0,
    @SerialName("sourceIP") val sourceIp: String = "",
    @SerialName("processPath") val processPath: String = ""
)
