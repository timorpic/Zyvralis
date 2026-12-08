package cool.swise.zyvralis.data.worker

import cool.swise.zyvralis.i18n.t

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cool.swise.zyvralis.data.repository.ProfileIndexEvents
import cool.swise.zyvralis.mihomo.MihomoConfigManager
import cool.swise.zyvralis.mihomo.ProfileSourceType
import cool.swise.zyvralis.mihomo.SubscriptionDownloader
import kotlinx.coroutines.CancellationException

/**
 * Refreshes one URL profile.
 *
 * A failure only records the profile's last error; the previous file stays in
 * place, so a broken network never destroys a working configuration.
 */
class SubscriptionUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val profileId = inputData.getString(SubscriptionScheduler.KEY_PROFILE_ID)
        if (profileId.isNullOrBlank()) return Result.success()

        val manager = MihomoConfigManager(applicationContext)
        val profile = manager.listProfiles().firstOrNull { it.id == profileId }
            ?: return Result.success()
        if (profile.source.type != ProfileSourceType.Url) return Result.success()

        val userAgent = inputData.getString(SubscriptionScheduler.KEY_USER_AGENT).orEmpty()
        try {
            val fetch = SubscriptionDownloader.fetch(profile.source.location, userAgent)
            manager.updateProfile(
                profile,
                fetch.content,
                fetch.info ?: profile.subscription
            ).getOrThrow()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            manager.markProfileError(profile, e.message ?: t("自动更新失败"))
        }
        ProfileIndexEvents.bump()
        return Result.success()
    }
}
