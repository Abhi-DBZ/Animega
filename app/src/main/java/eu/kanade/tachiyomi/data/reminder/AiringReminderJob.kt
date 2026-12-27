package eu.kanade.tachiyomi.data.reminder

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dev.zacsweers.metro.Inject
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.common.Constants
import eu.kanade.tachiyomi.data.anilist.AniListPages
import eu.kanade.tachiyomi.data.notification.Notifications
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.notify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import mihon.app.di.AppGraph
import mihon.core.metro.metroGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.tail.TLMR
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Shows the notification of an [AiringReminder] when its time has come, unless AniList has a later time by then. */
class AiringReminderJob(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams) {

    private val graph: AppGraph = context.metroGraph()

    @Inject private lateinit var reminders: AiringReminders

    @Inject private lateinit var aniListPages: AniListPages

    init {
        graph.inject(this)
    }

    override suspend fun doWork(): Result {
        val reminder = reminders.get(inputData.getLong(KEY_MEDIA_ID, -1)) ?: return Result.success()
        val postponed = findLaterTime(reminder)
        if (postponed != null) {
            reminders.put(postponed)
            // Replacing would stop this worker, as both have the same name
            schedule(applicationContext, postponed, ExistingWorkPolicy.APPEND_OR_REPLACE)
        } else {
            showNotification(reminder)
            reminders.remove(reminder.mediaId)
        }
        return Result.success()
    }

    /** Null if it's really out now, or if AniList can't be asked. */
    private suspend fun findLaterTime(reminder: AiringReminder): AiringReminder? {
        val current = try {
            withTimeoutOrNull(LOOKUP_TIMEOUT) { aniListPages.title(reminder.mediaId, forceRefresh = true) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Failed to check the airing time" }
            null
        }
        return current?.nextReminder(reminder.media)?.takeIf { it.isPostponed(reminder, Clock.System.now()) }
    }

    private fun showNotification(reminder: AiringReminder) {
        val text = if (reminder.episode != null) {
            applicationContext.stringResource(TLMR.strings.reminder_episode_out, reminder.episode)
        } else {
            applicationContext.stringResource(TLMR.strings.reminder_starts_today)
        }
        applicationContext.notify(
            Notifications.ID_AIRING_REMINDER - reminder.mediaId.toInt(),
            Notifications.CHANNEL_AIRING_REMINDER,
        ) {
            setSmallIcon(R.drawable.ic_ani)
            setContentTitle(reminder.title)
            setContentText(text)
            setContentIntent(openTitleIntent(reminder))
            setAutoCancel(true)
        }
    }

    private fun openTitleIntent(reminder: AiringReminder): PendingIntent {
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            action = Constants.SHOW_TITLE_INFO
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(Constants.TITLE_INFO_ID_EXTRA, reminder.mediaId)
            putExtra(Constants.TITLE_INFO_ANIME_EXTRA, reminder.media == HistoryMedia.Anime)
        }
        return PendingIntent.getActivity(
            applicationContext,
            reminder.mediaId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val KEY_MEDIA_ID = "media_id"

        private val LOOKUP_TIMEOUT = 20.seconds

        private fun workName(mediaId: Long) = "AiringReminder-$mediaId"

        fun schedule(
            context: Context,
            reminder: AiringReminder,
            policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
        ) {
            val delay = (reminder.at - Clock.System.now().epochSeconds).coerceAtLeast(0)
            val request = OneTimeWorkRequestBuilder<AiringReminderJob>()
                .setInitialDelay(delay, TimeUnit.SECONDS)
                .setInputData(workDataOf(KEY_MEDIA_ID to reminder.mediaId))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(workName(reminder.mediaId), policy, request)
        }

        fun cancel(context: Context, mediaId: Long) {
            WorkManager.getInstance(context).cancelUniqueWork(workName(mediaId))
        }
    }
}

/** Whether this, the newest known time, says that [reminder] came too early. */
internal fun AiringReminder.isPostponed(reminder: AiringReminder, now: Instant): Boolean {
    val isSameEpisode = reminder.episode == null || episode == null || episode <= reminder.episode
    return isSameEpisode && at > (now + POSTPONED_AFTER).epochSeconds
}

private val POSTPONED_AFTER = 5.minutes
