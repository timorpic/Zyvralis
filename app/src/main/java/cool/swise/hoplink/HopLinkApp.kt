package cool.swise.hoplink

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import cool.swise.hoplink.data.settings.SettingsStore
import cool.swise.hoplink.data.worker.SubscriptionUpdateWorker
import cool.swise.hoplink.i18n.AppLanguage
import cool.swise.hoplink.i18n.LanguageState
import cool.swise.hoplink.i18n.resolveLanguage
import dagger.hilt.android.HiltAndroidApp
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

@HiltAndroidApp
class HopLinkApp : Application() {

    /** Outlives activities so deep-link imports finish across configuration changes. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Inject
    lateinit var settings: SettingsStore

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
        scheduleSubscriptionUpdates()
    }

    private fun scheduleSubscriptionUpdates() {
        val request = PeriodicWorkRequestBuilder<SubscriptionUpdateWorker>(6, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            SUBSCRIPTION_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private companion object {
        const val SUBSCRIPTION_WORK = "hoplink-subscription-update"
    }
}
