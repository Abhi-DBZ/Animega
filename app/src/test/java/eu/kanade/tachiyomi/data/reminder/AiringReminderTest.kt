package eu.kanade.tachiyomi.data.reminder

import eu.kanade.domain.history.HistoryMedia
import eu.kanade.tachiyomi.data.anilist.AniListInfo
import eu.kanade.tachiyomi.data.home.AniListMedia
import kotlinx.datetime.TimeZone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class AiringReminderTest {

    private val now = Instant.parse("2026-12-27T12:00:00Z")

    private fun info(
        status: String,
        startDate: AniListMedia.StartDate? = null,
        next: AniListMedia.AiringEpisode? = null,
    ) = AniListInfo(
        media = AniListMedia(
            id = 1,
            titles = AniListMedia.Titles(romaji = "Title"),
            startDate = startDate,
            nextAiringEpisode = next,
        ),
        details = AniListInfo.Details(status = status),
    )

    private fun AniListInfo.reminder() = nextReminder(HistoryMedia.Anime, now, TimeZone.UTC)

    private fun reminder(episode: Int?, at: String) =
        AiringReminder(1, HistoryMedia.Anime, "Title", episode, Instant.parse(at).epochSeconds)

    @Test
    fun `the next episode counts more than the first day`() {
        val airingAt = Instant.parse("2027-01-10T15:30:00Z").epochSeconds
        val info = info(
            status = "NOT_YET_RELEASED",
            startDate = AniListMedia.StartDate(2027, 1, 10),
            next = AniListMedia.AiringEpisode(episode = 1, airingAt = airingAt),
        )

        assertEquals(reminder(episode = 1, at = "2027-01-10T15:30:00Z"), info.reminder())
    }

    @Test
    fun `without a time it's the morning of the first day`() {
        val info = info("NOT_YET_RELEASED", AniListMedia.StartDate(2027, 1, 10))

        assertEquals(reminder(episode = null, at = "2027-01-10T09:00:00Z"), info.reminder())
    }

    @Test
    fun `there is no reminder without a day or for something finished`() {
        assertNull(info("NOT_YET_RELEASED", AniListMedia.StartDate(2027, 1)).reminder())
        assertNull(info("FINISHED", AniListMedia.StartDate(2020, 1, 10)).reminder())
    }

    @Test
    fun `an episode that airs later than expected is postponed`() {
        val expected = reminder(episode = 5, at = "2026-12-27T12:00:00Z")

        assertTrue(reminder(episode = 5, at = "2027-01-03T12:00:00Z").isPostponed(expected, now))
        // It's out, and this is about the one after it
        assertFalse(reminder(episode = 6, at = "2027-01-03T12:00:00Z").isPostponed(expected, now))
        assertFalse(reminder(episode = 5, at = "2026-12-27T12:01:00Z").isPostponed(expected, now))
    }
}
