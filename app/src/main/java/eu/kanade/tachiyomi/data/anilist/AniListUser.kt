package eu.kanade.tachiyomi.data.anilist

import kotlinx.serialization.Serializable

/** @property createdAt in seconds since 1970. Unknown for very old accounts. */
@Serializable
data class AniListUser(
    val avatar: Avatar? = null,
    val bannerImage: String? = null,
    val createdAt: Long? = null,
    val statistics: Statistics = Statistics(),
    private val stats: Stats? = null,
) {
    val activity: List<ActivityDay> get() = stats?.activityHistory.orEmpty()

    @Serializable
    data class Avatar(val large: String? = null)

    @Serializable
    data class Statistics(val anime: ListStatistics = ListStatistics(), val manga: ListStatistics = ListStatistics())

    /** @property meanScore out of 100, or 0 without any scores. */
    @Serializable
    data class ListStatistics(
        val episodesWatched: Int = 0,
        val minutesWatched: Long = 0,
        val chaptersRead: Int = 0,
        val volumesRead: Int = 0,
        val meanScore: Double = 0.0,
        private val statuses: List<StatusCount> = emptyList(),
    ) {
        /** How many titles are on the lists. */
        val total: Int get() = statuses.sumOf { it.count }

        fun count(vararg status: String): Int = statuses.filter { it.status in status }.sumOf { it.count }
    }

    @Serializable
    data class StatusCount(val status: String? = null, val count: Int = 0)

    @Serializable
    data class Stats(val activityHistory: List<ActivityDay>? = null)

    /** @property date when that day started for the user, in seconds since 1970. */
    @Serializable
    data class ActivityDay(val date: Long, val amount: Int = 0)
}

/**
 * How much was done on each day of the last [weeks] weeks, one list for each week from Sunday on. The days after
 * [today], counted from 1970, are null.
 */
internal fun activityWeeks(activity: List<AniListUser.ActivityDay>, today: Long, weeks: Int): List<List<Int?>> {
    // Noon is on the same day wherever the user lives
    val amounts = activity.groupBy { Math.floorDiv(it.date + HALF_DAY_SECONDS, DAY_SECONDS) }
        .mapValues { (_, days) -> days.sumOf { it.amount } }
    val lastSunday = today - Math.floorMod(today + WEEKDAY_OF_FIRST_DAY, DAYS_IN_WEEK)
    return List(weeks) { week ->
        val sunday = lastSunday - (weeks - 1 - week) * DAYS_IN_WEEK
        List(DAYS_IN_WEEK.toInt()) { day -> (sunday + day).takeIf { it <= today }?.let { amounts[it] ?: 0 } }
    }
}

private const val DAY_SECONDS = 86_400L
private const val HALF_DAY_SECONDS = DAY_SECONDS / 2
private const val DAYS_IN_WEEK = 7L

/** 1970 started on a Thursday, four days after Sunday. */
private const val WEEKDAY_OF_FIRST_DAY = 4L
