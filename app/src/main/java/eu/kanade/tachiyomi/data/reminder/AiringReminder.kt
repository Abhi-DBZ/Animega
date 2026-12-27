package eu.kanade.tachiyomi.data.reminder

import eu.kanade.domain.history.HistoryMedia
import eu.kanade.tachiyomi.data.anilist.AiringEpisode
import eu.kanade.tachiyomi.data.anilist.AniListInfo
import eu.kanade.tachiyomi.data.home.AniListMedia
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A notification the user asked for.
 *
 * @property mediaId the anime or manga on AniList.
 * @property episode null if only the day it starts is known.
 * @property at when to notify, in seconds since 1970.
 */
@Serializable
data class AiringReminder(
    val mediaId: Long,
    val media: HistoryMedia,
    val title: String,
    val episode: Int?,
    val at: Long,
)

/** What there is to be reminded of: the next episode, or else the day it starts. Null if neither is known. */
internal fun AniListInfo.nextReminder(
    kind: HistoryMedia,
    now: Instant = Clock.System.now(),
    zone: TimeZone = TimeZone.currentSystemDefault(),
): AiringReminder? {
    val next = media.nextAiringEpisode
    val start = media.startDate?.toLocalDate()?.let { LocalDateTime(it, START_TIME).toInstant(zone).epochSeconds }
    return when {
        next != null && next.airingAt > now.epochSeconds ->
            AiringReminder(media.id, kind, media.title, next.episode, next.airingAt)

        !isReleased && start != null && start > now.epochSeconds ->
            AiringReminder(media.id, kind, media.title, episode = null, at = start)

        else -> null
    }
}

internal fun AiringEpisode.toReminder() =
    AiringReminder(media.id, HistoryMedia.Anime, media.title, episode, airingAt)

/** Null if the day isn't known yet. */
internal fun AniListMedia.StartDate.toLocalDate(): LocalDate? {
    return LocalDate(year ?: return null, month ?: return null, day ?: return null)
}

/** When to tell that something starts on a day whose time isn't known. */
private val START_TIME = LocalTime(hour = 9, minute = 0)
