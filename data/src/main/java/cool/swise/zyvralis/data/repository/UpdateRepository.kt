package cool.swise.zyvralis.data.repository

import cool.swise.zyvralis.i18n.t

import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

/** Latest published release and whether it is newer than the running app. */
data class UpdateInfo(
    val latestVersion: String,
    val notes: String,
    val url: String,
    val hasUpdate: Boolean
)

@Singleton
class UpdateRepository @Inject constructor() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun check(currentVersion: String): Result<UpdateInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url(LATEST_RELEASE_URL)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "Zyvralis/$currentVersion")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error(t("检查更新失败：HTTP %d", response.code))
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) error(t("检查更新失败"))
                    val release = json.decodeFromString(Release.serializer(), body)
                    val latest = release.tagName.removePrefix("v").trim()
                    UpdateInfo(
                        latestVersion = latest,
                        notes = release.body.orEmpty().trim(),
                        url = release.htmlUrl,
                        hasUpdate = isNewerVersion(latest, currentVersion)
                    )
                }
            }
        }

    private companion object {
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/timorpic/Zyvralis/releases/latest"
    }
}

@Serializable
private data class Release(
    @SerialName("tag_name") val tagName: String,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String
)

/** Compares dotted numeric versions; a leading `v` is ignored. */
internal fun isNewerVersion(latest: String, current: String): Boolean {
    val left = versionParts(latest)
    val right = versionParts(current)
    val size = maxOf(left.size, right.size)
    for (index in 0 until size) {
        val a = left.getOrElse(index) { 0 }
        val b = right.getOrElse(index) { 0 }
        if (a != b) return a > b
    }
    return false
}

private fun versionParts(version: String): List<Int> =
    version.trim().removePrefix("v").split('.').map { part ->
        part.takeWhile(Char::isDigit).toIntOrNull() ?: 0
    }
