package eu.kanade.presentation.more.stats.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** How many titles the lists of the statistics show. */
internal const val TOP_TITLES = 5

/** The start of the first of the seven days up to [today], in milliseconds. */
internal fun weekStart(today: LocalDate, zone: ZoneId): Long =
    today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()

/** How many of the [times], in milliseconds, are on each of the seven days up to [today]. */
internal fun weekActivity(times: List<Long>, today: LocalDate, zone: ZoneId): List<StatsData.Day> {
    val counts = times.groupingBy { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }.eachCount()
    return (6L downTo 0L).map { daysAgo ->
        val date = today.minusDays(daysAgo)
        StatsData.Day(date = date, count = counts[date] ?: 0)
    }
}
