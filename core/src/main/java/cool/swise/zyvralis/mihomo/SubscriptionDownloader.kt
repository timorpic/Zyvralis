package cool.swise.zyvralis.mihomo

import cool.swise.zyvralis.i18n.t

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

/** A downloaded profile and the traffic counters its server reported. */
data class SubscriptionFetch(val content: String, val info: SubscriptionInfo?)

/** Downloads subscription YAML from user-provided HTTP/HTTPS URLs. */
object SubscriptionDownloader {

    private const val MAX_BYTES = 5 * 1024 * 1024

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    fun normalize(rawUrl: String): String {
        val cleaned = rawUrl.filterNot { it.category == CharCategory.FORMAT }.trim()
        val url = cleaned.toHttpUrlOrNull() ?: error(t("订阅地址无效"))
        if (url.host.isBlank()) error(t("订阅地址无效"))
        return url.toString()
    }

    suspend fun fetch(
        rawUrl: String,
        userAgent: String = ""
    ): SubscriptionFetch = withContext(Dispatchers.IO) {
        val url = normalize(rawUrl).toHttpUrlOrNull() ?: error(t("订阅地址无效"))

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent.ifBlank { "Zyvralis/0.1" })
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error(t("订阅返回 %d", response.code))
            if (isHtmlResponse(response.header("Content-Type"))) {
                error(t("订阅返回了网页而非配置，请检查订阅地址"))
            }
            val info = parseUserInfo(response.header("subscription-userinfo"))
            val body = response.body ?: error(t("订阅内容为空"))
            val stream = body.byteStream()
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                total += read
                if (total > MAX_BYTES) error(t("订阅文件超过 5 MB"))
                out.write(buffer, 0, read)
            }
            val text = out.toString(Charsets.UTF_8.name())
            if (text.isBlank()) error(t("订阅内容为空"))
            SubscriptionFetch(text, info)
        }
    }

    /** Header check for servers that answer unknown paths with an HTML page and HTTP 200. */
    internal fun isHtmlResponse(contentType: String?): Boolean =
        contentType?.substringBefore(';')?.trim().equals("text/html", ignoreCase = true)

    /**
     * Parses `upload=1; download=2; total=3; expire=1700000000`.
     * Invalid or missing counters are left at zero.
     */
    fun parseUserInfo(header: String?): SubscriptionInfo? {
        if (header.isNullOrBlank()) return null
        val values = header.split(';').mapNotNull { part ->
            val index = part.indexOf('=')
            if (index <= 0) return@mapNotNull null
            val key = part.substring(0, index).trim().lowercase()
            val value = part.substring(index + 1).trim().toLongOrNull() ?: return@mapNotNull null
            key to value
        }.toMap()
        val keys = setOf("upload", "download", "total", "expire")
        if (values.keys.none { it in keys }) return null
        return SubscriptionInfo(
            upload = values["upload"] ?: 0,
            download = values["download"] ?: 0,
            total = values["total"] ?: 0,
            expire = values["expire"] ?: 0
        )
    }
}
