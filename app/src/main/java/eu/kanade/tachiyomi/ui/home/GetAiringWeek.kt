package eu.kanade.tachiyomi.ui.home

import dev.zacsweers.metro.Inject
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.tachiyomi.data.anilist.AiringEpisode
import eu.kanade.tachiyomi.data.anilist.AniListPages
import eu.kanade.tachiyomi.data.anilist.FindInLibrary
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import mihon.domain.calendar.DAYS_PER_WEEK
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * An episode that airs in the next seven days.
 *
 * @property day when it airs where the user is.
 * @property libraryId null if the anime isn't in the library.
 */
data class AiringItem(val episode: AiringEpisode, val day: LocalDate, val libraryId: Long?)

/** All episodes that air from today on for a week, in this order. Throws if AniList can't be asked. */
@Inject
class GetAiringWeek(
    private val aniListPages: AniListPages,
    private val findInLibrary: FindInLibrary,
) {

    suspend fun await(): List<AiringItem> {
        val zone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(zone)
        val end = today.plus(DAYS_PER_WEEK, DateTimeUnit.DAY)
        val episodes = aniListPages.airing(
            // Both ends are left out of what AniList answers
            from = today.atStartOfDayIn(zone).epochSeconds - 1,
            until = end.atStartOfDayIn(zone).epochSeconds,
        )
        val libraryIds = findInLibrary.await(HistoryMedia.Anime, episodes.map { it.media })
        return episodes.map { AiringItem(it, it.airingDay(zone), libraryIds[it.media.id]) }
    }
}

internal fun AiringEpisode.airingDay(zone: TimeZone): LocalDate {
    return Instant.fromEpochSeconds(airingAt).toLocalDateTime(zone).date
}
