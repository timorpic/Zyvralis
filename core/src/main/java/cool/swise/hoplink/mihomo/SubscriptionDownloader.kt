package cool.swise.hoplink.mihomo

import cool.swise.hoplink.i18n.t

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

/** Downloads subscription YAML from user-provided HTTP/HTTPS URLs. */
object SubscriptionDownloader {

    private const val MAX_BYTES = 5 * 1024 * 1024

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    fun normalize(rawUrl: String): String {
        val url = rawUrl.trim().toHttpUrlOrNull() ?: error(t("订阅地址无效"))
        if (url.host.isBlank()) error(t("订阅地址无效"))
        return url.toString()
    }

    suspend fun download(rawUrl: String): String = withContext(Dispatchers.IO) {
        val url = normalize(rawUrl).toHttpUrlOrNull() ?: error(t("订阅地址无效"))

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "hopLink/0.1")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error(t("订阅返回 %d", response.code))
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
            text
        }
    }
}
