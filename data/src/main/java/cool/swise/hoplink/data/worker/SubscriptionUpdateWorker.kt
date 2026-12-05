package cool.swise.hoplink.data.worker

import cool.swise.hoplink.i18n.t

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cool.swise.hoplink.data.repository.ProfileIndexEvents
import cool.swise.hoplink.mihomo.MihomoConfigManager
import cool.swise.hoplink.mihomo.ProfileSourceType
import cool.swise.hoplink.mihomo.SubscriptionDownloader

/**
 * Refreshes every URL profile periodically.
 *
 * A failure only records the profile's last error; the previous file stays in
 * place, so a broken network never destroys a working configuration.
 */
class SubscriptionUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val manager = MihomoConfigManager(applicationContext)
        val profiles = manager.listProfiles().filter { it.source.type == ProfileSourceType.Url }
        if (profiles.isEmpty()) return Result.success()

        for (profile in profiles) {
            if (isStopped) break
            try {
                val content = SubscriptionDownloader.download(profile.source.location)
                manager.updateProfile(profile, content).getOrThrow()
            } catch (e: Exception) {
                manager.markProfileError(profile, e.message ?: t("自动更新失败"))
            }
        }
        ProfileIndexEvents.bump()
        return Result.success()
    }
}
