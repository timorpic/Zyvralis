package cool.swise.zyvralis.mihomo

import android.content.Context
import cool.swise.zyvralis.i18n.t
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Installs the bundled GeoIP/GeoSite data into the core's home directory.
 *
 * Without these files the core downloads them from GitHub while parsing the
 * config, which fails on networks where GitHub is unreachable and delays the
 * first connection. Existing files are left alone so "update GeoIP" wins.
 */
@Singleton
class GeoDataInstaller @Inject constructor(
    @ApplicationContext private val context: Context
) {

    suspend fun ensure(homeDir: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!homeDir.isDirectory && !homeDir.mkdirs()) {
                error(t("无法创建内核目录"))
            }
            // A user-imported database replaces the bundled one. Refilling an
            // alternative here would silently shadow the import on the next start.
            if (!hasGeoIpDatabase(homeDir)) {
                copyIfMissing("geo/geoip.metadb", File(homeDir, "geoip.metadb"))
                copyIfMissing("geo/geoip.dat", File(homeDir, "GeoIP.dat"))
            }
            copyIfMissing("geo/geosite.dat", File(homeDir, "GeoSite.dat"))
        }
    }

    private fun copyIfMissing(asset: String, target: File) {
        if (target.isFile && target.length() > 0) return
        val temp = File(target.parentFile, "${target.name}.tmp")
        context.assets.open(asset).use { input ->
            temp.outputStream().use { output -> input.copyTo(output) }
        }
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
    }
}

/** Names the core can load a GeoIP database from, in either format. */
private val GEOIP_DATABASES = listOf("geoip.metadb", "GeoIP.dat", "Country.mmdb", "geoip.db")

internal fun hasGeoIpDatabase(homeDir: File): Boolean =
    GEOIP_DATABASES.any { name ->
        File(homeDir, name).let { it.isFile && it.length() > 0 }
    }
