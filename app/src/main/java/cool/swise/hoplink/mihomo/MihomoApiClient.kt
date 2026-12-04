package cool.swise.hoplink.mihomo

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

/** Failure modes the UI has to tell apart. */
sealed class MihomoApiError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Unauthorized : MihomoApiError("内核鉴权失败")
    class NotRunning : MihomoApiError("内核未运行")
    class Timeout : MihomoApiError("请求内核超时")
    class BadResponse(val status: Int, val body: String) : MihomoApiError("内核返回 $status")
    class Network(cause: Throwable) : MihomoApiError("无法连接内核", cause)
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

    suspend fun proxies(): Map<String, ProxyEntry> {
        val response = get("/proxies", ProxiesResponse.serializer())
        return response.proxies
    }

    suspend fun connections(): ConnectionsResponse = get("/connections", ConnectionsResponse.serializer())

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
        val response = request(Request.Builder().url(url(path)).get())
        return decode(response, serializer)
    }

    private suspend fun delete(path: String) {
        request(Request.Builder().url(url(path)).delete()).use { }
    }

    private suspend fun request(builder: Request.Builder): Response {
        val request = builder
            .header("Authorization", "Bearer $secret")
            .build()
        return withContext(Dispatchers.IO) {
            try {
                val response = client.newCall(request).execute()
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
            } catch (e: IOException) {
                throw MihomoApiError.Network(e)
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
    }
}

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
