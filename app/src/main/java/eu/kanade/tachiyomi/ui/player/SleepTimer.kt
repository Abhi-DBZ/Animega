package eu.kanade.tachiyomi.ui.player

import kotlin.time.Instant

/** When the player stops by itself. */
sealed interface SleepTimer {

    /** @property seconds how long it was set for. */
    data class Time(val seconds: Int, val secondsLeft: Int, val endsAt: Instant) : SleepTimer

    /** The episode plays to its end, and the next one doesn't start. */
    data object EndOfEpisode : SleepTimer
}
