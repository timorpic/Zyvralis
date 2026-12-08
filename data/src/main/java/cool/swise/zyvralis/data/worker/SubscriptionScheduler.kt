package cool.swise.zyvralis.data.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import cool.swise.zyvralis.mihomo.Profile
import cool.swise.zyvralis.mihomo.ProfileSourceType
import java.util.concurrent.TimeUnit

/** Owns one periodic refresh per URL profile, each with its own interval. */
object SubscriptionScheduler {

    private const val LEGACY_WORK_NAME = "zyvralis-subscription-update"
    private const val WORK_PREFIX = "zyvralis-subscription-profile-"

    const val KEY_PROFILE_ID = "profile_id"
    const val KEY_USER_AGENT = "user_agent"

    /**
     * Reconciles the schedule with [profiles]. The legacy all-in-one work is
     * cancelled; each URL profile gets its own unique work.
     *
     * @param reset true when the interval changed: the period restarts from now.
     */
    fun sync(
        context: Context,
        profiles: List<Profile>,
        globalHours: Int,
        userAgent: String,
        reset: Boolean = false
    ) {
        WorkManager.getInstance(context).cancelUniqueWork(LEGACY_WORK_NAME)
        profiles.forEach { profile ->
            // A changed default only resets clocks that follow it.
            schedule(context, profile, globalHours, userAgent, reset && profile.autoUpdateHours == null)
        }
    }

    /** Schedules one profile at its effective interval, or cancels it when disabled. */
    fun schedule(
        context: Context,
        profile: Profile,
        globalHours: Int,
        userAgent: String,
        reset: Boolean = false
    ) {
        val hours = profile.autoUpdateHours ?: globalHours
        if (profile.source.type != ProfileSourceType.Url || hours <= 0) {
            cancel(context, profile.id)
            return
        }
        val builder = PeriodicWorkRequestBuilder<SubscriptionUpdateWorker>(
            hours.toLong(),
            TimeUnit.HOURS
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setInputData(
                workDataOf(
                    KEY_PROFILE_ID to profile.id,
                    KEY_USER_AGENT to userAgent
                )
            )
        // Only a freshly started period waits; an existing schedule keeps its clock.
        if (reset) builder.setInitialDelay(hours.toLong(), TimeUnit.HOURS)
        val request = builder.build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            workName(profile.id),
            if (reset) {
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE
            } else {
                ExistingPeriodicWorkPolicy.UPDATE
            },
            request
        )
    }

    fun cancel(context: Context, profileId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(profileId))
    }

    private fun workName(profileId: String) = WORK_PREFIX + profileId
}
