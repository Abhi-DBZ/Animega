package eu.kanade.tachiyomi.data.reminder

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/** The reminders that are still to come, at most one for each title. */
@Inject
@SingleIn(AppScope::class)
class AiringReminders(
    private val context: Context,
    private val json: Json,
    preferenceStore: PreferenceStore,
) {

    private val stored = preferenceStore.getString(Preference.appStateKey("airing_reminders"), "[]")

    fun changes(): Flow<List<AiringReminder>> = stored.changes().map(::parse)

    fun get(mediaId: Long): AiringReminder? = parse(stored.get()).find { it.mediaId == mediaId }

    /** Sets [reminder] or takes it back. Returns whether it's set now. */
    fun toggle(reminder: AiringReminder): Boolean {
        val isSet = get(reminder.mediaId)?.let { it.episode == reminder.episode } ?: false
        if (isSet) {
            cancel(reminder.mediaId)
        } else {
            put(reminder)
            AiringReminderJob.schedule(context, reminder)
        }
        return !isSet
    }

    /** Takes the reminder of a title back. */
    fun cancel(mediaId: Long) {
        remove(mediaId)
        AiringReminderJob.cancel(context, mediaId)
    }

    @Synchronized
    fun put(reminder: AiringReminder) {
        val outdated = (Clock.System.now() - 1.days).epochSeconds
        store(parse(stored.get()).filter { it.mediaId != reminder.mediaId && it.at > outdated } + reminder)
    }

    @Synchronized
    fun remove(mediaId: Long) = store(parse(stored.get()).filter { it.mediaId != mediaId })

    private fun store(reminders: List<AiringReminder>) = stored.set(json.encodeToString(reminders))

    private fun parse(text: String): List<AiringReminder> {
        return runCatching { json.decodeFromString<List<AiringReminder>>(text) }.getOrDefault(emptyList())
    }
}
