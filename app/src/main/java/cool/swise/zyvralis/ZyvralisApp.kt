package cool.swise.zyvralis

import android.app.Application
import cool.swise.zyvralis.data.settings.SettingsStore
import cool.swise.zyvralis.data.worker.SubscriptionScheduler
import cool.swise.zyvralis.mihomo.MihomoConfigManager
import cool.swise.zyvralis.i18n.AppLanguage
import cool.swise.zyvralis.i18n.LanguageState
import cool.swise.zyvralis.i18n.resolveLanguage
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

@HiltAndroidApp
class ZyvralisApp : Application() {

    /** Outlives activities so deep-link imports finish across configuration changes. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Inject
    lateinit var settings: SettingsStore

    @Inject
    lateinit var configManager: MihomoConfigManager

    override fun onCreate() {
        super.onCreate()
        // The service can start without an Activity (boot), so the language must
        // be restored before any notification is built.
        LanguageState.current = runCatching {
            resolveLanguage(
                runBlocking {
                    withContext(Dispatchers.IO) { settings.language.first() }
                }
            )
        }.getOrDefault(resolveLanguage(AppLanguage.System.tag))
        // Scheduling is asynchronous; a failed read must leave the existing
        // schedule alone instead of silently re-enabling a disabled one.
        appScope.launch {
            val values = runCatching { settings.snapshot.first() }.getOrNull() ?: return@launch
            val profiles = runCatching { configManager.listProfiles() }.getOrDefault(emptyList())
            runCatching {
                SubscriptionScheduler.sync(
                    this@ZyvralisApp,
                    profiles,
                    values.updateIntervalHours,
                    values.subscriptionUserAgent
                )
            }
        }
    }
}
