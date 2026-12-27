package eu.kanade.tachiyomi.data.anilist

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class AniListUserTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `reads a profile`() {
        val user = json.decodeFromString<AniListUser>(
            """
                {"avatar": {"large": "https://example.com/a.png"}, "bannerImage": null, "createdAt": 1397079561,
                 "statistics": {
                   "anime": {"episodesWatched": 139, "minutesWatched": 3312, "meanScore": 76.41, "statuses": [
                     {"status": "CURRENT", "count": 13}, {"status": "REPEATING", "count": 2}]},
                   "manga": {"chaptersRead": 1437, "volumesRead": 0, "meanScore": 0, "statuses": []}},
                 "stats": {"activityHistory": [{"date": 1782428400, "amount": 1, "level": 1}]}}
            """.trimIndent(),
        )

        assertEquals(139, user.statistics.anime.episodesWatched)
        assertEquals(15, user.statistics.anime.count("CURRENT", "REPEATING"))
        assertEquals(15, user.statistics.anime.total)
        assertEquals(0, user.statistics.manga.count("CURRENT"))
        assertEquals(1, user.activity.size)
        assertEquals(user, json.decodeFromString<AniListUser>(json.encodeToString(user)))
    }

    @Test
    fun `reads a profile without anything`() {
        assertEquals(emptyList<AniListUser.ActivityDay>(), json.decodeFromString<AniListUser>("{}").activity)
    }

    @Test
    fun `sorts activity into weeks`() {
        // A Tuesday
        val today = LocalDate.of(2026, 12, 29)
        val sunday = LocalDate.of(2026, 12, 27).atTime(LocalTime.MIDNIGHT)
        val activity = listOf(
            AniListUser.ActivityDay(sunday.toEpochSecond(ZoneOffset.ofHours(9)), amount = 3),
            AniListUser.ActivityDay(sunday.minusDays(1).toEpochSecond(ZoneOffset.ofHours(-8)), amount = 2),
        )

        val weeks = activityWeeks(activity, today.toEpochDay(), weeks = 2)

        assertEquals(listOf(0, 0, 0, 0, 0, 0, 2), weeks[0])
        assertEquals(listOf(3, 0, 0, null, null, null, null), weeks[1])
    }
}
