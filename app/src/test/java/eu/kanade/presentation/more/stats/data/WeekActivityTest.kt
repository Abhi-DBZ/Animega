package eu.kanade.presentation.more.stats.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class WeekActivityTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 29)

    private fun millis(day: Int, hour: Int) =
        LocalDateTime.of(2026, 12, day, hour, 30).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `counts each day in the time zone of the phone`() {
        val times = listOf(millis(29, 0), millis(29, 23), millis(28, 23), millis(23, 0))

        val week = weekActivity(times, today, zone)

        assertEquals((23..29).map { LocalDate.of(2026, 12, it) }, week.map { it.date })
        assertEquals(listOf(1, 0, 0, 0, 0, 1, 2), week.map { it.count })
    }

    @Test
    fun `starts with the first moment of the first day`() {
        val start = weekStart(today, zone)

        assertEquals(1, weekActivity(listOf(start), today, zone).first().count)
        assertEquals(0, weekActivity(listOf(start - 1), today, zone).sumOf { it.count })
    }
}
