package eu.kanade.tachiyomi.data.anilist

/**
 * Counts what was asked for within the last [windowMs], so that it never gets more than a server allows. All times are
 * in milliseconds of the same clock.
 */
internal class RequestBudget(private val windowMs: Long) {

    private val spent = ArrayDeque<Spent>()
    private var blockedUntil = 0L

    /** Takes [cost] if no more than [limit] is spent with it. Returns 0, or else how long to wait first. */
    @Synchronized
    fun take(cost: Int, limit: Int, now: Long): Long {
        if (blockedUntil > now) return blockedUntil - now
        while (spent.isNotEmpty() && now - spent.first().at >= windowMs) spent.removeFirst()
        if (spent.isNotEmpty() && spent.sumOf { it.cost } + cost > limit) return spent.first().at + windowMs - now
        spent.addLast(Spent(now, cost))
        return 0
    }

    /** The server refused and wants to be left alone until [time]. */
    @Synchronized
    fun block(time: Long) {
        blockedUntil = maxOf(blockedUntil, time)
    }

    private class Spent(val at: Long, val cost: Int)
}
