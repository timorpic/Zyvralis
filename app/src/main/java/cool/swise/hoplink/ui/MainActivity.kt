package cool.swise.hoplink.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.data.settings.ThemeMode
import cool.swise.hoplink.design.theme.HopLinkTheme
import cool.swise.hoplink.i18n.LanguageState
import cool.swise.hoplink.i18n.resolveLanguage
import cool.swise.hoplink.service.ProxyVpnService
import cool.swise.hoplink.ui.navigation.HopLinkNavHost
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settings: SettingsStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermission()
        setContent {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.System
            )
            val darkTheme = when (themeMode) {
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
                else -> isSystemInDarkTheme()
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
                    color = MaterialTheme.colorScheme.background
                ) {
                    HopLinkNavHost(navController = rememberNavController())
                }
            }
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

    private companion object {
        const val NOTIFICATION_REQUEST = 100
    }
}
