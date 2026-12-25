package cool.swise.zyvralis.service

import cool.swise.zyvralis.i18n.t

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.ProxyInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import android.text.format.Formatter
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import cool.swise.zyvralis.common.SplitTunnelMode
import cool.swise.zyvralis.mihomo.ConnectionOrigins
import cool.swise.zyvralis.mihomo.ControllerEndpoint
import cool.swise.zyvralis.mihomo.MihomoCore
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Lifecycle states the UI renders. */
enum class VpnState { Stopped, Starting, Connected, Stopping, Failed }

/**
 * Hosts the TUN device and drives the mihomo core.
 *
 * This service is the only place that owns the file descriptor: it establishes
 * the interface, hands the fd to the core, and tears both down together.
 */
class ProxyVpnService : VpnService() {

    private var tunInterface: ParcelFileDescriptor? = null

    @Volatile
    private var controllerSecret: String = ""

    @Volatile
    private var controllerPort: Int = 0

    @Volatile
    private var dynamicNotification: Boolean = true

    @Volatile
    private var trafficText: String? = null

    @Volatile
    private var trafficThread: Thread? = null

    private val trafficLock = Object()

    private var screenReceiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_ON || intent?.action == Intent.ACTION_SCREEN_OFF) {
                synchronized(trafficLock) { trafficLock.notifyAll() }
            }
        }
    }

    private val appPackageCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** Invalidates an in-flight start when the user stops during Starting. */
    @Volatile
    private var startGeneration: Int = 0

    override fun onCreate() {
        super.onCreate()
        instance = this
        createNotificationChannel()
        registerScreenReceiver()
        startForegroundWithNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopProxy()
            ACTION_START -> startProxy(intent)
        }
        return START_NOT_STICKY
    }

    private fun startProxy(intent: Intent) {
        if (state.value == VpnState.Connected || state.value == VpnState.Starting) return
        _state.value = VpnState.Starting
        _controllerEndpoint.value = null

        val configPath = intent.getStringExtra(EXTRA_CONFIG_PATH)
        if (configPath == null) {
            fail(t("缺少运行配置"))
            return
        }
        val controllerPort = intent.getIntExtra(EXTRA_CONTROLLER_PORT, 0)
        if (controllerPort <= 0) {
            fail(t("控制器端口无效"))
            return
        }

        val generation = ++startGeneration
        this.controllerPort = controllerPort
        dynamicNotification = intent.getBooleanExtra(EXTRA_DYNAMIC_NOTIFICATION, true)
        controllerSecret = intent.getStringExtra(EXTRA_CONTROLLER_SECRET).orEmpty()
        if (controllerSecret.isEmpty()) {
            fail(t("控制器密钥缺失"))
            return
        }

        thread(name = "zyvralis-core-start") {
            try {
                val ipv6 = intent.getBooleanExtra(EXTRA_IPV6, true)
                val bypassPrivate =
                    intent.getBooleanExtra(EXTRA_BYPASS_PRIVATE, true)
                val dnsHijacking = intent.getBooleanExtra(EXTRA_DNS_HIJACK, true)
                val allowBypass = intent.getBooleanExtra(EXTRA_ALLOW_BYPASS, true)
                val stack = intent.getStringExtra(EXTRA_TUN_STACK) ?: "gvisor"
                val httpProxyPort = intent.getIntExtra(EXTRA_HTTP_PROXY_PORT, 0)
                val mtu = intent.getIntExtra(EXTRA_MTU, 9000).coerceIn(1280, 9000)
                val udpTimeout = intent.getIntExtra(EXTRA_UDP_TIMEOUT, 0).coerceAtLeast(0)
                val controllerHost =
                    intent.getStringExtra(EXTRA_CONTROLLER_HOST) ?: "127.0.0.1"
                val controllerTlsAddress = intent.getStringExtra(EXTRA_CONTROLLER_TLS_ADDRESS)
                val controllerCertificate = intent.getStringExtra(EXTRA_CONTROLLER_CERTIFICATE)
                val controllerPrivateKey = intent.getStringExtra(EXTRA_CONTROLLER_PRIVATE_KEY)
                val controllerCorsJson = intent.getStringExtra(EXTRA_CONTROLLER_CORS).orEmpty()
                val ageSecretKey = intent.getStringExtra(EXTRA_AGE_SECRET_KEY).orEmpty()

                val builder = Builder()
                    .setSession("Zyvralis")
                    .setMtu(mtu)
                    .addAddress(TUN_IPV4, 30)
                    .addDnsServer(TUN_DNS)
                    .setBlocking(true)

                if (ipv6) {
                    builder.addAddress(TUN_IPV6, 126)
                    builder.addDnsServer(TUN_DNS6)
                }

                if (bypassPrivate) {
                    BypassRoutes.ipv4().forEach { route ->
                        val (address, prefix) = route.split("/")
                        builder.addRoute(address, prefix.toInt())
                    }
                    if (ipv6) {
                        BypassRoutes.ipv6().forEach { route ->
                            val (address, prefix) = route.split("/")
                            builder.addRoute(address, prefix.toInt())
                        }
                    }
                    // Virtual DNS is inside the bypassed ranges, so route it explicitly.
                    builder.addRoute(TUN_DNS, 32)
                    if (ipv6) builder.addRoute(TUN_DNS6, 128)
                } else {
                    builder.addRoute("0.0.0.0", 0)
                    if (ipv6) builder.addRoute("::", 0)
                }

                if (allowBypass) builder.allowBypass()

                // Point the system HTTP proxy at the core's loopback listener.
                if (httpProxyPort > 0) {
                    builder.setHttpProxy(
                        ProxyInfo.buildDirectProxy(
                            "127.0.0.1",
                            httpProxyPort,
                            HTTP_PROXY_BYPASS
                        )
                    )
                }

                applySplitTunnel(builder, intent)

                // The key must be installed before parsing: an age-armored
                // profile cannot be read without it.
                MihomoCore.setAgeSecretKey(ageSecretKey)?.let { message ->
                    fail(message)
                    return@thread
                }

                // Android allows one VPN at a time: establishing the TUN
                // revokes whatever VPN is active. Validate the config and the
                // JNI bridge first so a failing start does not disconnect the
                // user's other VPN for nothing.
                val validation = MihomoCore.validateConfig(configPath)
                if (validation != null) {
                    fail(validation)
                    return@thread
                }

                val tun = builder.establish()
                if (tun == null) {
                    fail(t("VPN 未获授权"))
                    return@thread
                }
                tunInterface = tun

                MihomoCore.setSystemDns(systemDnsServers())
                MihomoCore.setAppResolver(::resolveAppPackage)

                val dnsTargets = if (dnsHijacking) {
                    "0.0.0.0"
                } else {
                    listOf(TUN_DNS, TUN_DNS6).joinToString(",")
                }
                val error = MihomoCore.start(
                    fd = tun.fd,
                    configPath = configPath,
                    controllerAddress = "$controllerHost:$controllerPort",
                    controllerSecret = controllerSecret,
                    stack = stack,
                    dnsTargets = dnsTargets,
                    mtu = mtu,
                    udpTimeout = udpTimeout,
                    controllerTlsAddress = controllerTlsAddress,
                    controllerCertificate = controllerCertificate,
                    controllerPrivateKey = controllerPrivateKey,
                    controllerCorsJson = controllerCorsJson,
                    protect = { socketFd -> protect(socketFd) }
                )

                if (error != null) {
                    closeTun()
                    fail(error)
                    return@thread
                }

                if (generation != startGeneration) {
                    // A stop request arrived while the core was starting.
                    MihomoCore.stop()
                    closeTun()
                    return@thread
                }
                _controllerEndpoint.value = ControllerEndpoint(controllerPort, controllerSecret)

                _sessionStartedAt.value = System.currentTimeMillis()
                ProxyVpnService.httpProxyPort = httpProxyPort
                _state.value = VpnState.Connected
                updateNotification()
                startTrafficUpdates()
            } catch (e: Exception) {
                Log.e(TAG, "start proxy failed", e)
                closeTun()
                fail(e.message ?: t("启动失败"))
            }
        }
    }

    /**
     * Routes only the configured app set through the tunnel. In every mode the
     * app itself stays outside so its controller traffic never loops back.
     */
    private fun applySplitTunnel(builder: Builder, intent: Intent) {
        val mode = intent.getStringExtra(EXTRA_SPLIT_MODE).orEmpty()
        val packages = intent.getStringArrayListExtra(EXTRA_SPLIT_PACKAGES).orEmpty()
        if (mode != SplitTunnelMode.Only && mode != SplitTunnelMode.Bypass) {
            builder.addDisallowedApplication(packageName)
            return
        }
        if (mode == SplitTunnelMode.Only) {
            if (packages.isEmpty()) error(t("未选择要代理的应用"))
            var added = 0
            packages.forEach { pkg ->
                if (runCatching { builder.addAllowedApplication(pkg) }.isSuccess) added++
            }
            // An empty allow-list would make the Builder proxy every app.
            if (added == 0) error(t("所选应用均未安装，已取消连接"))
            return
        }
        builder.addDisallowedApplication(packageName)
        packages.forEach { pkg ->
            if (pkg != packageName) runCatching { builder.addDisallowedApplication(pkg) }
        }
    }

    private fun stopProxy() {
        startGeneration++
        _controllerEndpoint.value = null
        httpProxyPort = 0
        if (state.value == VpnState.Stopped) {
            stopSelf()
            return
        }
        stopTrafficUpdates()
        _state.value = VpnState.Stopping
        thread(name = "zyvralis-core-stop") {
            MihomoCore.stop()
            closeTun()
            _sessionStartedAt.value = null
            _state.value = VpnState.Stopped
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun closeTun() {
        runCatching { tunInterface?.close() }
        tunInterface = null
    }

    private fun fail(message: String) {
        Log.e(TAG, "proxy failed: $message")
        stopTrafficUpdates()
        _controllerEndpoint.value = null
        _sessionStartedAt.value = null
        _state.value = VpnState.Failed
        httpProxyPort = 0
        _lastError.value = message
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() {
        stopProxy()
        super.onRevoke()
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        _controllerEndpoint.value = null
        unregisterScreenReceiver()
        stopTrafficUpdates()
        MihomoCore.stop()
        closeTun()
        _sessionStartedAt.value = null
        _state.value = VpnState.Stopped
        httpProxyPort = 0
        super.onDestroy()
    }

    /** Rebuilds channel and notification after the app language changes. */
    private fun refreshNotificationText() {
        createNotificationChannel()
        updateNotification()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            t("代理服务"),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = t("代理运行状态")
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun startForegroundWithNotification() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification() {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification())
    }

    /** Maps the core's raw socket endpoints to the owning package name. */
    private fun resolveAppPackage(src: String, dst: String, network: String, host: String): String {
        ConnectionOrigins.remember(network, src, dst, host)
        val key = "$network|$src|$dst"
        appPackageCache[key]?.let { return it }
        val result = runCatching {
            val manager = getSystemService(android.net.ConnectivityManager::class.java)
                ?: return@runCatching ""
            val protocol = if (network.startsWith("udp")) {
                android.system.OsConstants.IPPROTO_UDP
            } else {
                android.system.OsConstants.IPPROTO_TCP
            }
            val local = endpoint(src) ?: return@runCatching ""
            val remote = endpoint(dst) ?: return@runCatching ""
            val uid = manager.getConnectionOwnerUid(protocol, local, remote)
            if (uid <= 0) return@runCatching ""
            packageManager.getPackagesForUid(uid)?.firstOrNull().orEmpty()
        }.getOrDefault("")
        if (result.isNotEmpty()) {
            if (appPackageCache.size > 512) appPackageCache.clear()
            appPackageCache[key] = result
        }
        return result
    }

    private fun endpoint(value: String): java.net.InetSocketAddress? {
        val index = value.lastIndexOf(':')
        if (index <= 0) return null
        var host = value.substring(0, index)
        val port = value.substring(index + 1).toIntOrNull() ?: return null
        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length - 1)
        }
        return runCatching { java.net.InetSocketAddress(java.net.InetAddress.getByName(host), port) }
            .getOrNull()
    }

    /** DNS servers of the active network, used by the cmfa core as its fallback. */
    private fun systemDnsServers(): List<String> {
        val manager = getSystemService(android.net.ConnectivityManager::class.java)
            ?: return emptyList()
        val network = manager.activeNetwork ?: return emptyList()
        return manager.getLinkProperties(network)?.dnsServers
            ?.mapNotNull { it.hostAddress }
            .orEmpty()
    }

    private fun registerScreenReceiver() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        screenReceiverRegistered = true
    }

    private fun unregisterScreenReceiver() {
        if (!screenReceiverRegistered) return
        runCatching { unregisterReceiver(screenReceiver) }
        screenReceiverRegistered = false
    }

    private fun isScreenInteractive(): Boolean =
        getSystemService(PowerManager::class.java)?.isInteractive ?: true

    private fun startTrafficUpdates() {
        if (!dynamicNotification) return
        trafficText = null
        trafficThread?.interrupt()
        val generation = startGeneration
        trafficThread = thread(name = "zyvralis-traffic") {
            while (state.value == VpnState.Connected && generation == startGeneration) {
                if (!isScreenInteractive()) {
                    synchronized(trafficLock) {
                        if (state.value == VpnState.Connected && generation == startGeneration && !isScreenInteractive()) {
                            try {
                                trafficLock.wait()
                            } catch (e: InterruptedException) {
                                return@thread
                            }
                        }
                    }
                    continue
                }
                val totals = readTrafficTotals()
                // A stop during the read must not re-post the removed notification.
                if (state.value != VpnState.Connected || generation != startGeneration) {
                    return@thread
                }
                if (totals != null && isScreenInteractive()) {
                    trafficText = t(
                        "已连接 · 上行 %s · 下行 %s",
                        Formatter.formatShortFileSize(this@ProxyVpnService, totals.first),
                        Formatter.formatShortFileSize(this@ProxyVpnService, totals.second)
                    )
                    updateNotification()
                }
                synchronized(trafficLock) {
                    if (state.value == VpnState.Connected && generation == startGeneration && isScreenInteractive()) {
                        try {
                            trafficLock.wait(TRAFFIC_INTERVAL_MS)
                        } catch (e: InterruptedException) {
                            return@thread
                        }
                    }
                }
            }
        }
    }

    private fun stopTrafficUpdates() {
        trafficThread?.interrupt()
        synchronized(trafficLock) { trafficLock.notifyAll() }
        trafficThread = null
        trafficText = null
    }

    private fun readTrafficTotals(): Pair<Long, Long>? = runCatching {
        val connection = java.net.URL("http://127.0.0.1:$controllerPort/traffic")
            .openConnection() as java.net.HttpURLConnection
        connection.connectTimeout = 3000
        connection.readTimeout = 3000
        connection.setRequestProperty("Authorization", "Bearer $controllerSecret")
        try {
            // /traffic streams one JSON line per second; read a single line.
            val line = connection.inputStream.bufferedReader().use { it.readLine() }
            val json = org.json.JSONObject(line)
            json.optLong("upTotal") to json.optLong("downTotal")
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun buildNotification(): Notification {
        val stopIntent = PendingIntent.getService(
            this,
            0,
            stopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_zyvralis)
            .setContentTitle(t("Zyvralis 正在运行"))
            .setContentText(trafficText ?: t("点击打开应用"))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, t("停止"), stopIntent)
            .build()
    }

    companion object {
        private const val TAG = "ProxyVpnService"
        private const val CHANNEL_ID = "zyvralis_proxy"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_START = "cool.swise.zyvralis.START"
        const val ACTION_STOP = "cool.swise.zyvralis.STOP"

        const val EXTRA_CONFIG_PATH = "config_path"
        const val EXTRA_CONTROLLER_PORT = "controller_port"
        const val EXTRA_CONTROLLER_SECRET = "controller_secret"
        const val EXTRA_CONTROLLER_HOST = "controller_host"
        const val EXTRA_CONTROLLER_TLS_ADDRESS = "controller_tls_address"
        const val EXTRA_CONTROLLER_CERTIFICATE = "controller_certificate"
        const val EXTRA_CONTROLLER_PRIVATE_KEY = "controller_private_key"
        const val EXTRA_CONTROLLER_CORS = "controller_cors"
        const val EXTRA_AGE_SECRET_KEY = "age_secret_key"
        const val EXTRA_IPV6 = "ipv6"
        const val EXTRA_SPLIT_MODE = "split_mode"
        const val EXTRA_SPLIT_PACKAGES = "split_packages"
        const val EXTRA_TUN_STACK = "tun_stack"
        const val EXTRA_BYPASS_PRIVATE = "bypass_private"
        const val EXTRA_DNS_HIJACK = "dns_hijack"
        const val EXTRA_ALLOW_BYPASS = "allow_bypass"
        const val EXTRA_HTTP_PROXY_PORT = "http_proxy_port"
        const val EXTRA_DYNAMIC_NOTIFICATION = "dynamic_notification"
        const val EXTRA_MTU = "mtu"
        const val EXTRA_UDP_TIMEOUT = "udp_timeout"
        private const val TRAFFIC_INTERVAL_MS = 5000L

        private const val TUN_IPV4 = "172.19.0.1"
        private const val TUN_IPV6 = "fdfe:dcba:9876::1"
        private const val TUN_DNS = "172.19.0.2"
        private const val TUN_DNS6 = "fdfe:dcba:9876::2"

        private val HTTP_PROXY_BYPASS = listOf(
            "localhost",
            "*.local",
            "127.*",
            "10.*",
            "172.16.*",
            "172.17.*",
            "172.18.*",
            "172.19.*",
            "172.2*",
            "172.30.*",
            "172.31.*",
            "192.168.*"
        )

        @Volatile
        private var instance: ProxyVpnService? = null

        fun refreshNotificationIfRunning() {
            instance?.refreshNotificationText()
        }

        private val _state = MutableStateFlow(VpnState.Stopped)
        val state: StateFlow<VpnState> = _state.asStateFlow()

        private val _lastError = MutableStateFlow<String?>(null)
        val lastError: StateFlow<String?> = _lastError.asStateFlow()

        private val _sessionStartedAt = MutableStateFlow<Long?>(null)
        val sessionStartedAt: StateFlow<Long?> = _sessionStartedAt.asStateFlow()

        /** Endpoint of the controller that is actually running, null when stopped. */
        private val _controllerEndpoint = MutableStateFlow<ControllerEndpoint?>(null)
        val controllerEndpoint: StateFlow<ControllerEndpoint?> = _controllerEndpoint.asStateFlow()

        /** Loopback HTTP proxy port the running tunnel published; 0 when off. */
        @Volatile
        var httpProxyPort: Int = 0

        /** Supplies the parameters used by the next [ACTION_START] command. */
        fun startIntent(
            context: android.content.Context,
            configPath: String,
            controllerPort: Int,
            controllerSecret: String,
            controllerHost: String,
            controllerTlsAddress: String?,
            controllerCertificate: String?,
            controllerPrivateKey: String?,
            controllerCorsJson: String,
            ageSecretKey: String,
            ipv6: Boolean,
            splitTunnelMode: String,
            splitTunnelPackages: Set<String>,
            tunStack: String,
            bypassPrivateNetwork: Boolean,
            dnsHijacking: Boolean,
            allowBypass: Boolean,
            httpProxyPort: Int,
            dynamicNotification: Boolean,
            mtu: Int,
            udpTimeout: Int
        ): Intent = Intent(context, ProxyVpnService::class.java)
            .setAction(ACTION_START)
            .putExtra(EXTRA_CONFIG_PATH, configPath)
            .putExtra(EXTRA_CONTROLLER_PORT, controllerPort)
            .putExtra(EXTRA_CONTROLLER_SECRET, controllerSecret)
            .putExtra(EXTRA_CONTROLLER_HOST, controllerHost)
            .putExtra(EXTRA_CONTROLLER_TLS_ADDRESS, controllerTlsAddress)
            .putExtra(EXTRA_CONTROLLER_CERTIFICATE, controllerCertificate)
            .putExtra(EXTRA_CONTROLLER_PRIVATE_KEY, controllerPrivateKey)
            .putExtra(EXTRA_CONTROLLER_CORS, controllerCorsJson)
            .putExtra(EXTRA_AGE_SECRET_KEY, ageSecretKey)
            .putExtra(EXTRA_IPV6, ipv6)
            .putExtra(EXTRA_SPLIT_MODE, splitTunnelMode)
            .putStringArrayListExtra(EXTRA_SPLIT_PACKAGES, ArrayList(splitTunnelPackages))
            .putExtra(EXTRA_TUN_STACK, tunStack)
            .putExtra(EXTRA_BYPASS_PRIVATE, bypassPrivateNetwork)
            .putExtra(EXTRA_DNS_HIJACK, dnsHijacking)
            .putExtra(EXTRA_ALLOW_BYPASS, allowBypass)
            .putExtra(EXTRA_HTTP_PROXY_PORT, httpProxyPort)
            .putExtra(EXTRA_DYNAMIC_NOTIFICATION, dynamicNotification)
            .putExtra(EXTRA_MTU, mtu)
            .putExtra(EXTRA_UDP_TIMEOUT, udpTimeout)

        fun stopIntent(context: android.content.Context): Intent =
            Intent(context, ProxyVpnService::class.java).setAction(ACTION_STOP)

    }
}
