package cool.swise.zyvralis.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import cool.swise.zyvralis.common.SplitTunnelMode
import cool.swise.zyvralis.common.TunStack
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Theme selection persisted by the settings screen. */
object ThemeMode {
    const val System = "system"
    const val Light = "light"
    const val Dark = "dark"
}

/** Every persisted setting, read as one snapshot. */
data class AppSettings(
    val selectedProfileId: String? = null,
    val allowLan: Boolean = false,
    val ipv6: Boolean = true,
    val proxyMode: String = "rule",
    val logLevel: String = "info",
    val language: String = "system",
    val themeMode: String = ThemeMode.System,
    val autoStart: Boolean = false,
    val splitTunnelMode: String = SplitTunnelMode.Off,
    val splitTunnelApps: Set<String> = emptySet(),
    val bypassPrivateNetwork: Boolean = true,
    val dnsHijacking: Boolean = true,
    val allowBypass: Boolean = true,
    val tunStack: String = TunStack.Gvisor,
    val updateIntervalHours: Int = 6,
    val systemProxy: Boolean = true,
    val dynamicNotification: Boolean = true,
    val subscriptionUserAgent: String = "",
    val tunMtu: Int = 9000,
    val tunUdpTimeout: Int = 0,
    val controllerLanAccess: Boolean = false,
    val controllerTlsPort: Int = 0,
    val mixedPort: Int = 0,
    val hideUnavailableNodes: Boolean = false,
    val ageSecretKey: String = ""
)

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

    /** One emission per persisted change; the settings screen renders this directly. */
    val snapshot: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            selectedProfileId = prefs[KEY_SELECTED_PROFILE],
            allowLan = prefs[KEY_ALLOW_LAN] ?: false,
            ipv6 = prefs[KEY_IPV6] ?: true,
            proxyMode = prefs[KEY_MODE] ?: "rule",
            logLevel = prefs[KEY_LOG_LEVEL] ?: "info",
            language = prefs[KEY_LANGUAGE] ?: "system",
            themeMode = prefs[KEY_THEME_MODE] ?: ThemeMode.System,
            autoStart = prefs[KEY_AUTO_START] ?: false,
            splitTunnelMode = prefs[KEY_SPLIT_MODE] ?: SplitTunnelMode.Off,
            splitTunnelApps = prefs[KEY_SPLIT_APPS] ?: emptySet(),
            bypassPrivateNetwork = prefs[KEY_BYPASS_PRIVATE] ?: true,
            dnsHijacking = prefs[KEY_DNS_HIJACK] ?: true,
            allowBypass = prefs[KEY_ALLOW_BYPASS] ?: true,
            tunStack = prefs[KEY_TUN_STACK] ?: TunStack.Gvisor,
            updateIntervalHours = prefs[KEY_UPDATE_INTERVAL] ?: 6,
            systemProxy = prefs[KEY_SYSTEM_PROXY] ?: true,
            dynamicNotification = prefs[KEY_DYNAMIC_NOTIFICATION] ?: true,
            subscriptionUserAgent = prefs[KEY_SUBSCRIPTION_USER_AGENT] ?: "",
            tunMtu = prefs[KEY_TUN_MTU] ?: 9000,
            tunUdpTimeout = prefs[KEY_TUN_UDP_TIMEOUT] ?: 0,
            controllerLanAccess = prefs[KEY_CONTROLLER_LAN] ?: false,
            controllerTlsPort = prefs[KEY_CONTROLLER_TLS_PORT] ?: 0,
            mixedPort = prefs[KEY_MIXED_PORT] ?: 0,
            hideUnavailableNodes = prefs[KEY_HIDE_UNAVAILABLE] ?: false,
            ageSecretKey = prefs[KEY_AGE_SECRET_KEY].orEmpty()
        )
    }

    val controllerPort: Flow<Int> = dataStore.data.map { it[KEY_CONTROLLER_PORT] ?: 0 }
    val selectedProfileId: Flow<String?> =
        snapshot.map { it.selectedProfileId }.distinctUntilChanged()
    val allowLan: Flow<Boolean> = snapshot.map { it.allowLan }.distinctUntilChanged()
    val proxyMode: Flow<String> = snapshot.map { it.proxyMode }.distinctUntilChanged()
    val logLevel: Flow<String> = snapshot.map { it.logLevel }.distinctUntilChanged()
    val language: Flow<String> = snapshot.map { it.language }.distinctUntilChanged()
    val themeMode: Flow<String> = snapshot.map { it.themeMode }.distinctUntilChanged()
    val autoStart: Flow<Boolean> = snapshot.map { it.autoStart }.distinctUntilChanged()
    val splitTunnelMode: Flow<String> =
        snapshot.map { it.splitTunnelMode }.distinctUntilChanged()
    val splitTunnelApps: Flow<Set<String>> =
        snapshot.map { it.splitTunnelApps }.distinctUntilChanged()
    val bypassPrivateNetwork: Flow<Boolean> =
        snapshot.map { it.bypassPrivateNetwork }.distinctUntilChanged()
    val dnsHijacking: Flow<Boolean> = snapshot.map { it.dnsHijacking }.distinctUntilChanged()
    val allowBypass: Flow<Boolean> = snapshot.map { it.allowBypass }.distinctUntilChanged()
    val tunStack: Flow<String> = snapshot.map { it.tunStack }.distinctUntilChanged()
    val updateIntervalHours: Flow<Int> =
        snapshot.map { it.updateIntervalHours }.distinctUntilChanged()
    val systemProxy: Flow<Boolean> = snapshot.map { it.systemProxy }.distinctUntilChanged()
    val dynamicNotification: Flow<Boolean> =
        snapshot.map { it.dynamicNotification }.distinctUntilChanged()
    val subscriptionUserAgent: Flow<String> =
        snapshot.map { it.subscriptionUserAgent }.distinctUntilChanged()
    val controllerLanAccess: Flow<Boolean> =
        snapshot.map { it.controllerLanAccess }.distinctUntilChanged()
    val controllerTlsPort: Flow<Int> =
        snapshot.map { it.controllerTlsPort }.distinctUntilChanged()
    val mixedPort: Flow<Int> = snapshot.map { it.mixedPort }.distinctUntilChanged()
    val ageSecretKey: Flow<String> =
        snapshot.map { it.ageSecretKey }.distinctUntilChanged()
    val hideUnavailableNodes: Flow<Boolean> =
        snapshot.map { it.hideUnavailableNodes }.distinctUntilChanged()
    val controllerSecret: Flow<String> =
        dataStore.data.map { it[KEY_CONTROLLER_SECRET].orEmpty() }
    val lastSession: Flow<SessionSummary?> = dataStore.data.map { prefs ->
        val startedAt = prefs[KEY_LAST_SESSION_AT] ?: return@map null
        SessionSummary(
            startedAt = startedAt,
            durationMs = prefs[KEY_LAST_SESSION_DURATION] ?: 0,
            upload = prefs[KEY_LAST_SESSION_UPLOAD] ?: 0,
            download = prefs[KEY_LAST_SESSION_DOWNLOAD] ?: 0
        )
    }
    val systemProxyPort: Flow<Int> = dataStore.data.map { it[KEY_SYSTEM_PROXY_PORT] ?: 0 }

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

    suspend fun setSubscriptionUserAgent(value: String) {
        dataStore.edit { it[KEY_SUBSCRIPTION_USER_AGENT] = value.trim() }
    }

    suspend fun setTunMtu(value: Int) {
        dataStore.edit { it[KEY_TUN_MTU] = value.coerceIn(1280, 9000) }
    }

    suspend fun setTunUdpTimeout(value: Int) {
        dataStore.edit { it[KEY_TUN_UDP_TIMEOUT] = value.coerceAtLeast(0) }
    }

    suspend fun setControllerLanAccess(enabled: Boolean) {
        dataStore.edit { it[KEY_CONTROLLER_LAN] = enabled }
    }

    suspend fun setControllerPort(port: Int) {
        dataStore.edit { it[KEY_CONTROLLER_PORT] = port }
    }

    suspend fun setControllerTlsPort(port: Int) {
        dataStore.edit { it[KEY_CONTROLLER_TLS_PORT] = port }
    }

    suspend fun setAgeSecretKey(secretKey: String) {
        dataStore.edit { prefs ->
            if (secretKey.isBlank()) prefs.remove(KEY_AGE_SECRET_KEY)
            else prefs[KEY_AGE_SECRET_KEY] = secretKey
        }
    }

    /** Replaces the controller secret with a fresh random value. */
    suspend fun regenerateControllerSecret(): String {
        val bytes = ByteArray(24)
        java.security.SecureRandom().nextBytes(bytes)
        val secret = bytes.joinToString("") { "%02x".format(it) }
        dataStore.edit { it[KEY_CONTROLLER_SECRET] = secret }
        return secret
    }

    suspend fun setMixedPort(port: Int) {
        dataStore.edit { it[KEY_MIXED_PORT] = port }
    }

    suspend fun setHideUnavailableNodes(enabled: Boolean) {
        dataStore.edit { it[KEY_HIDE_UNAVAILABLE] = enabled }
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
        val KEY_SUBSCRIPTION_USER_AGENT = stringPreferencesKey("subscription_user_agent")
        val KEY_TUN_MTU = intPreferencesKey("tun_mtu")
        val KEY_TUN_UDP_TIMEOUT = intPreferencesKey("tun_udp_timeout")
        val KEY_CONTROLLER_LAN = booleanPreferencesKey("controller_lan")
        val KEY_CONTROLLER_TLS_PORT = intPreferencesKey("controller_tls_port")
        val KEY_MIXED_PORT = intPreferencesKey("mixed_port")
        val KEY_HIDE_UNAVAILABLE = booleanPreferencesKey("hide_unavailable_nodes")
        val KEY_AGE_SECRET_KEY = stringPreferencesKey("age_secret_key")
    }
}
