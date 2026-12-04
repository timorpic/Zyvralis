package cool.swise.hoplink

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import cool.swise.hoplink.data.worker.SubscriptionUpdateWorker
import dagger.hilt.android.HiltAndroidApp
import java.util.concurrent.TimeUnit

@HiltAndroidApp
class HopLinkApp : Application() {

    override fun onCreate() {
        super.onCreate()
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
