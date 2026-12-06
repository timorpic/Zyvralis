package cool.swise.hoplink.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import cool.swise.hoplink.HopLinkApp
import cool.swise.hoplink.data.repository.ProfileRepository
import cool.swise.hoplink.data.repository.ProxyRepository
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.data.settings.ThemeMode
import cool.swise.hoplink.design.theme.HopLinkTheme
import cool.swise.hoplink.i18n.LanguageState
import cool.swise.hoplink.i18n.resolveLanguage
import cool.swise.hoplink.i18n.t
import cool.swise.hoplink.service.ProxyVpnService
import cool.swise.hoplink.service.VpnState
import cool.swise.hoplink.ui.navigation.HopLinkNavHost
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settings: SettingsStore

    @Inject
    lateinit var profiles: ProfileRepository

    @Inject
    lateinit var proxy: ProxyRepository

    private var pendingStart = false

    /** Set from Compose so window-focus callbacks can reapply the bar appearance. */
    private var appDarkTheme: Boolean? = null

    private val vpnConsent = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (pendingStart) {
            if (result.resultCode == RESULT_OK) {
                launchStart()
            } else {
                Toast.makeText(this, t("未授予 VPN 权限"), Toast.LENGTH_LONG).show()
            }
        }
        pendingStart = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermission()
        pendingStart = savedInstanceState?.getBoolean(KEY_PENDING_START) ?: false
        // Only a fresh launch intent may act. A task restored from history replays
        // the original intent, which must not start or stop the tunnel.
        val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromHistory) {
            handleIntent(intent)
            // Consume the action so a later recreation cannot run it again.
            setIntent(Intent(this, MainActivity::class.java))
        }
        setContent {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.System
            )
            val darkTheme = when (themeMode) {
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
                else -> isSystemInDarkTheme()
            }
            // The app theme can differ from the system mode; system bar icons must
            // follow the resolved theme or light content sits on a light background.
            DisposableEffect(darkTheme) {
                appDarkTheme = darkTheme
                applySystemBarAppearance()
                onDispose { }
            }
            val languageMode by settings.language.collectAsStateWithLifecycle(
                initialValue = LanguageState.current.tag
            )
            val language = resolveLanguage(languageMode)
            LaunchedEffect(language) {
                LanguageState.current = language
                ProxyVpnService.refreshNotificationIfRunning()
            }
            HopLinkTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = androidx.compose.ui.graphics.Color.Transparent
                ) {
                    HopLinkNavHost(navController = rememberNavController())
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applySystemBarAppearance()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applySystemBarAppearance()
    }

    /** Window themes can reset the bars when the window is attached or focused. */
    @Suppress("DEPRECATION")
    private fun applySystemBarAppearance() {
        val darkTheme = appDarkTheme ?: return
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
        // Some OEM status bars follow the legacy flags instead of the controller.
        val lightStatus = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        val lightNavigation = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        val decor = window.decorView
        decor.systemUiVisibility = if (darkTheme) {
            decor.systemUiVisibility and lightStatus.inv() and lightNavigation.inv()
        } else {
            decor.systemUiVisibility or lightStatus or lightNavigation
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_PENDING_START, pendingStart)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    /** Handles clash:// deep links and the external start/stop/toggle actions. */
    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            ACTION_START -> startProxy()
            ACTION_STOP -> if (ProxyVpnService.state.value != VpnState.Stopped) proxy.stop()
            ACTION_TOGGLE -> when (ProxyVpnService.state.value) {
                VpnState.Connected, VpnState.Starting -> proxy.stop()
                VpnState.Stopped, VpnState.Failed -> startProxy()
                VpnState.Stopping -> Unit
            }
            Intent.ACTION_VIEW -> installFromLink(intent.data)
        }
    }

    private fun startProxy() {
        // Starting a second tunnel while one is starting or stopping races the
        // service's own lifecycle, so only act from a settled state.
        when (ProxyVpnService.state.value) {
            VpnState.Connected, VpnState.Starting, VpnState.Stopping -> return
            VpnState.Stopped, VpnState.Failed -> Unit
        }
        val consent = proxy.vpnPermissionIntent()
        if (consent != null) {
            pendingStart = true
            vpnConsent.launch(consent)
            return
        }
        launchStart()
    }

    private fun launchStart() {
        lifecycleScope.launch {
            proxy.ensureBootstrapProfile()
            proxy.start().onFailure {
                Toast.makeText(this@MainActivity, it.message ?: t("启动失败"), Toast.LENGTH_LONG)
                    .show()
            }
        }
    }

    private fun installFromLink(uri: Uri?) {
        val scheme = uri?.scheme?.lowercase()
        if (uri == null || scheme !in LINK_SCHEMES || uri.host != "install-config") return
        val url = uri.getQueryParameter("url")
        if (url.isNullOrBlank()) {
            Toast.makeText(this, t("链接缺少 url 参数"), Toast.LENGTH_LONG).show()
            return
        }
        val scope = (application as HopLinkApp).appScope
        scope.launch {
            profiles.importUrl("", url)
                .onSuccess { message -> postToast(t("已导入 %s", message.name), Toast.LENGTH_SHORT) }
                .onFailure { error -> postToast(error.message ?: t("导入失败"), Toast.LENGTH_LONG) }
        }
    }

    private fun postToast(text: String, duration: Int) {
        mainHandler.post {
            Toast.makeText(this, text, duration).show()
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), NOTIFICATION_REQUEST)
        }
    }

    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    private companion object {
        const val NOTIFICATION_REQUEST = 100
        const val KEY_PENDING_START = "pending_start"
        val LINK_SCHEMES = setOf("clash", "clashmeta", "hoplink")
        const val ACTION_START = "cool.swise.hoplink.action.START"
        const val ACTION_STOP = "cool.swise.hoplink.action.STOP"
        const val ACTION_TOGGLE = "cool.swise.hoplink.action.TOGGLE"
    }
}
