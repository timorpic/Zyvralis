package cool.swise.zyvralis.mihomo

import cool.swise.zyvralis.i18n.t

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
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
 * The app talks to loopback; LAN access, when enabled, binds the same controller
 * to all interfaces. No proxy handling is involved because the app itself is
 * excluded from the VPN.
 */
/** Loopback address and secret of the running External Controller. */
data class ControllerEndpoint(val port: Int, val secret: String)

class MihomoApiClient(
    private val endpointProvider: suspend () -> ControllerEndpoint
) {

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

    // A group delay test probes every node in the group; provider-backed
    // groups easily exceed the 8s API timeout.
    private val testClient = client.newBuilder()
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun version(): String = get("/version", VersionResponse.serializer()).version

    suspend fun config(): GeneralConfig = get("/configs", GeneralConfig.serializer())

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
        request("/providers/$kind/${name.encodePath()}", httpClient = longClient) {
            put(EMPTY_BODY)
        }.use { }
    }

    /** Runs a health check over every proxy in the provider. */
    suspend fun healthCheckProvider(name: String) {
        request("/providers/proxies/${name.encodePath()}/healthcheck", httpClient = longClient) {
            get()
        }.use { }
    }

    /** Updates a subset of the live general config (mode, log level, ipv6, allow-lan...). */
    suspend fun patchConfig(patchJson: String) {
        request("/configs") { patch(patchJson.toRequestBody(JSON_MEDIA_TYPE)) }.use { }
    }

    suspend fun updateGeoDatabases() {
        request("/configs/geo", longClient) { post(EMPTY_BODY) }.use { }
    }

    suspend fun flushFakeIp() {
        request("/cache/fakeip/flush") { post(EMPTY_BODY) }.use { }
    }

    suspend fun flushDnsCache() {
        request("/cache/dns/flush") { post(EMPTY_BODY) }.use { }
    }

    /** Enables or disables one rule by its index in the running ruleset. */
    suspend fun setRuleDisabled(index: Int, disabled: Boolean) {
        val body = buildJsonObject { put(index.toString(), disabled) }
            .toString()
            .toRequestBody(JSON_MEDIA_TYPE)
        request("/rules/disable") { patch(body) }.use { }
    }

    suspend fun closeConnection(id: String) = delete("/connections/$id")

    suspend fun closeAllConnections() = delete("/connections")

    suspend fun setMode(mode: String) {
        val body = buildJsonObject { put("mode", mode) }
            .toString()
            .toRequestBody(JSON_MEDIA_TYPE)
        request("/configs") { patch(body) }.use { }
    }

    suspend fun selectProxy(group: String, name: String) {
        val body = buildJsonObject { put("name", name) }
            .toString()
            .toRequestBody(JSON_MEDIA_TYPE)
        request("/proxies/${group.encodePath()}") { put(body) }.use { }
    }

    suspend fun testGroupDelay(group: String, url: String, timeoutMs: Int): Map<String, Long> {
        val response = get(
            "/group/${group.encodePath()}/delay?url=${url.encodeQuery()}&timeout=$timeoutMs",
            DelayResponse.serializer(),
            testClient
        )
        return response.delays
    }

    private suspend fun <T> get(
        path: String,
        serializer: DeserializationStrategy<T>,
        httpClient: OkHttpClient = client
    ): T {
        val response = request(path, httpClient, retries = 1) { get() }
        return decode(response, serializer)
    }

    private suspend fun delete(path: String) {
        request(path) { delete() }.use { }
    }

    private suspend fun request(
        path: String,
        httpClient: OkHttpClient = client,
        retries: Int = 0,
        build: Request.Builder.() -> Unit
    ): Response {
        val endpoint = endpointProvider()
        val url = ("http://127.0.0.1:${endpoint.port}" + path).toHttpUrlOrNull()
            ?: throw MihomoApiError.NotRunning()
        val request = Request.Builder()
            .url(url)
            .apply(build)
            .header("Authorization", "Bearer ${endpoint.secret}")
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
