package cool.swise.zyvralis.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.util.Log
import cool.swise.zyvralis.data.repository.ProxyRepository
import cool.swise.zyvralis.data.settings.SettingsStore
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restores the tunnel after a reboot when the user enabled auto-start and the
 * VPN consent granted earlier is still valid.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settings: SettingsStore

    @Inject
    lateinit var proxyRepository: ProxyRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                runCatching {
                    if (!settings.autoStart.first()) return@launch
                    if (VpnService.prepare(context) != null) return@launch
                    proxyRepository.ensureBootstrapProfile()
                    proxyRepository.start()
                }.onFailure { e -> Log.w(TAG, "auto start failed", e) }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val TAG = "BootReceiver"
    }
}