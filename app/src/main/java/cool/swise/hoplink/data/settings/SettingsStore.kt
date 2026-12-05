package cool.swise.hoplink.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Theme selection persisted by the settings screen. */
object ThemeMode {
    const val System = "system"
    const val Light = "light"
    const val Dark = "dark"
}

/** TUN stack passed to the core. */
object TunStack {
    const val System = "system"
    const val Gvisor = "gvisor"
    const val Mixed = "mixed"
}

/** How the VpnService decides which apps traverse the tunnel. */
object SplitTunnelMode {
    const val Off = "off"
    const val Only = "only"
    const val Bypass = "bypass"
}

/** Summary of the most recently finished VPN session. */
data class SessionSummary(
    val startedAt: Long,
    val durationMs: Long,
    val upload: Long,
    val download: Long
)

@Singleton
class SettingsStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    val controllerPort: Flow<Int> = dataStore.data.map { it[KEY_CONTROLLER_PORT] ?: 0 }
    val selectedProfileId: Flow<String?> = dataStore.data.map { it[KEY_SELECTED_PROFILE] }
    val allowLan: Flow<Boolean> = dataStore.data.map { it[KEY_ALLOW_LAN] ?: false }
    val ipv6Enabled: Flow<Boolean> = dataStore.data.map { it[KEY_IPV6] ?: true }
    val proxyMode: Flow<String> = dataStore.data.map { it[KEY_MODE] ?: "rule" }
    val logLevel: Flow<String> = dataStore.data.map { it[KEY_LOG_LEVEL] ?: "info" }
    val language: Flow<String> = dataStore.data.map { it[KEY_LANGUAGE] ?: "system" }
    val lastSession: Flow<SessionSummary?> = dataStore.data.map { prefs ->
        val startedAt = prefs[KEY_LAST_SESSION_AT] ?: return@map null
        SessionSummary(
            startedAt = startedAt,
            durationMs = prefs[KEY_LAST_SESSION_DURATION] ?: 0,
            upload = prefs[KEY_LAST_SESSION_UPLOAD] ?: 0,
            download = prefs[KEY_LAST_SESSION_DOWNLOAD] ?: 0
        )
    }
    val themeMode: Flow<String> = dataStore.data.map { it[KEY_THEME_MODE] ?: ThemeMode.System }
    val autoStart: Flow<Boolean> = dataStore.data.map { it[KEY_AUTO_START] ?: false }
    val splitTunnelMode: Flow<String> = dataStore.data.map { it[KEY_SPLIT_MODE] ?: SplitTunnelMode.Off }
    val splitTunnelApps: Flow<Set<String>> =
        dataStore.data.map { it[KEY_SPLIT_APPS] ?: emptySet() }
    val bypassPrivateNetwork: Flow<Boolean> =
        dataStore.data.map { it[KEY_BYPASS_PRIVATE] ?: true }
    val dnsHijacking: Flow<Boolean> = dataStore.data.map { it[KEY_DNS_HIJACK] ?: true }
    val allowBypass: Flow<Boolean> = dataStore.data.map { it[KEY_ALLOW_BYPASS] ?: true }
    val tunStack: Flow<String> = dataStore.data.map { it[KEY_TUN_STACK] ?: TunStack.Gvisor }
    val updateIntervalHours: Flow<Int> = dataStore.data.map { it[KEY_UPDATE_INTERVAL] ?: 6 }
    val systemProxy: Flow<Boolean> = dataStore.data.map { it[KEY_SYSTEM_PROXY] ?: true }
    val systemProxyPort: Flow<Int> = dataStore.data.map { it[KEY_SYSTEM_PROXY_PORT] ?: 0 }
    val dynamicNotification: Flow<Boolean> =
        dataStore.data.map { it[KEY_DYNAMIC_NOTIFICATION] ?: true }

    suspend fun setSelectedProfile(id: String?) {
        dataStore.edit { prefs ->
            if (id == null) prefs.remove(KEY_SELECTED_PROFILE) else prefs[KEY_SELECTED_PROFILE] = id
        }
    }

    suspend fun setProxyMode(mode: String) {
        dataStore.edit { it[KEY_MODE] = mode }
    }

    suspend fun setLogLevel(level: String) {
        dataStore.edit { it[KEY_LOG_LEVEL] = level }
    }

    suspend fun setLanguage(tag: String) {
        dataStore.edit { it[KEY_LANGUAGE] = tag }
    }

    suspend fun setLastSession(summary: SessionSummary) {
        dataStore.edit {
            it[KEY_LAST_SESSION_AT] = summary.startedAt
            it[KEY_LAST_SESSION_DURATION] = summary.durationMs
            it[KEY_LAST_SESSION_UPLOAD] = summary.upload
            it[KEY_LAST_SESSION_DOWNLOAD] = summary.download
        }
    }

    suspend fun setAllowLan(enabled: Boolean) {
        dataStore.edit { it[KEY_ALLOW_LAN] = enabled }
    }

    suspend fun setIpv6(enabled: Boolean) {
        dataStore.edit { it[KEY_IPV6] = enabled }
    }

    suspend fun setThemeMode(mode: String) {
        dataStore.edit { it[KEY_THEME_MODE] = mode }
    }

    suspend fun setAutoStart(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_START] = enabled }
    }

    suspend fun setSplitTunnel(mode: String, packages: Set<String>) {
        dataStore.edit {
            it[KEY_SPLIT_MODE] = mode
            it[KEY_SPLIT_APPS] = packages
        }
    }

    suspend fun setBypassPrivateNetwork(enabled: Boolean) {
        dataStore.edit { it[KEY_BYPASS_PRIVATE] = enabled }
    }

    suspend fun setDnsHijacking(enabled: Boolean) {
        dataStore.edit { it[KEY_DNS_HIJACK] = enabled }
    }

    suspend fun setAllowBypass(enabled: Boolean) {
        dataStore.edit { it[KEY_ALLOW_BYPASS] = enabled }
    }

    suspend fun setTunStack(stack: String) {
        dataStore.edit { it[KEY_TUN_STACK] = stack }
    }

    suspend fun setUpdateInterval(hours: Int) {
        dataStore.edit { it[KEY_UPDATE_INTERVAL] = hours }
    }

    suspend fun setSystemProxy(enabled: Boolean) {
        dataStore.edit { it[KEY_SYSTEM_PROXY] = enabled }
    }

    suspend fun setDynamicNotification(enabled: Boolean) {
        dataStore.edit { it[KEY_DYNAMIC_NOTIFICATION] = enabled }
    }

    /** Returns the controller secret, generating and persisting one on first use. */
    suspend fun ensureControllerSecret(): String {
        val existing = dataStore.data.first()[KEY_CONTROLLER_SECRET]
        if (!existing.isNullOrBlank()) return existing
        val bytes = ByteArray(24)
        java.security.SecureRandom().nextBytes(bytes)
        val secret = bytes.joinToString("") { "%02x".format(it) }
        dataStore.edit { it[KEY_CONTROLLER_SECRET] = secret }
        return secret
    }

    /** Loopback port the core exposes to the system HTTP proxy setting. */
    suspend fun ensureSystemProxyPort(): Int {
        val prefs = dataStore.data.first()
        val controller = prefs[KEY_CONTROLLER_PORT] ?: 0
        val existing = prefs[KEY_SYSTEM_PROXY_PORT] ?: 0
        if (existing in 1024..65535 && existing != controller) return existing
        var port: Int
        do {
            port = (20000..40000).random()
        } while (port == controller)
        dataStore.edit { it[KEY_SYSTEM_PROXY_PORT] = port }
        return port
    }

    suspend fun ensureControllerPort(): Int {
        val existing = controllerPort.first()
        if (existing in 1024..65535) return existing
        val port = (20000..40000).random()
        dataStore.edit { it[KEY_CONTROLLER_PORT] = port }
        return port
    }

    /** Directory that holds imported profiles and the generated runtime config. */

    private companion object {
        val KEY_CONTROLLER_PORT = intPreferencesKey("controller_port")
        val KEY_SELECTED_PROFILE = stringPreferencesKey("selected_profile")
        val KEY_ALLOW_LAN = booleanPreferencesKey("allow_lan")
        val KEY_IPV6 = booleanPreferencesKey("ipv6")
        val KEY_MODE = stringPreferencesKey("proxy_mode")
        val KEY_CONTROLLER_SECRET = stringPreferencesKey("controller_secret")
        val KEY_LOG_LEVEL = stringPreferencesKey("log_level")
        val KEY_LANGUAGE = stringPreferencesKey("language")
        val KEY_LAST_SESSION_AT = longPreferencesKey("last_session_at")
        val KEY_LAST_SESSION_DURATION = longPreferencesKey("last_session_duration")
        val KEY_LAST_SESSION_UPLOAD = longPreferencesKey("last_session_upload")
        val KEY_LAST_SESSION_DOWNLOAD = longPreferencesKey("last_session_download")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_AUTO_START = booleanPreferencesKey("auto_start")
        val KEY_SPLIT_MODE = stringPreferencesKey("split_tunnel_mode")
        val KEY_SPLIT_APPS = stringSetPreferencesKey("split_tunnel_apps")
        val KEY_BYPASS_PRIVATE = booleanPreferencesKey("bypass_private_network")
        val KEY_DNS_HIJACK = booleanPreferencesKey("dns_hijacking")
        val KEY_ALLOW_BYPASS = booleanPreferencesKey("allow_bypass")
        val KEY_TUN_STACK = stringPreferencesKey("tun_stack")
        val KEY_UPDATE_INTERVAL = intPreferencesKey("update_interval_hours")
        val KEY_SYSTEM_PROXY = booleanPreferencesKey("system_proxy")
        val KEY_SYSTEM_PROXY_PORT = intPreferencesKey("system_proxy_port")
        val KEY_DYNAMIC_NOTIFICATION = booleanPreferencesKey("dynamic_notification")
    }
}
