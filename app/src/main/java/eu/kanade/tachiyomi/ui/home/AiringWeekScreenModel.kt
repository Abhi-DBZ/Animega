package eu.kanade.tachiyomi.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.tachiyomi.data.anilist.AiringEpisode
import eu.kanade.tachiyomi.data.anilist.AniListPages
import eu.kanade.tachiyomi.data.anilist.FindInLibrary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import logcat.LogPriority
import mihon.domain.calendar.DAYS_PER_WEEK
import tachiyomi.core.common.util.system.logcat
import kotlin.time.Clock
import kotlin.time.Instant

/** All episodes that air from today on for a week. */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class AiringWeekScreenModel(
    private val aniListPages: AniListPages,
    private val findInLibrary: FindInLibrary,
) : ViewModel() {

    private val mutableState = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.value = State.Loading
        viewModelScope.launch {
            mutableState.value = try {
                val zone = TimeZone.currentSystemDefault()
                val today = Clock.System.todayIn(zone)
                val end = today.plus(DAYS_PER_WEEK, DateTimeUnit.DAY)
                val episodes = aniListPages.airing(
                    // Both ends are left out of what AniList answers
                    from = today.atStartOfDayIn(zone).epochSeconds - 1,
                    until = end.atStartOfDayIn(zone).epochSeconds,
                )
                val libraryIds = findInLibrary.await(HistoryMedia.Anime, episodes.map { it.media })
                State.Loaded(episodes.map { AiringItem(it, it.airingDay(zone), libraryIds[it.media.id]) })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e) { "Failed to load the airing week" }
                State.Failed
            }
        }
    }

    sealed interface State {
        data object Loading : State
        data object Failed : State
        data class Loaded(val items: List<AiringItem>) : State
    }

    /**
     * @property day when it airs where the user is.
     * @property libraryId null if the anime isn't in the library.
     */
    data class AiringItem(val episode: AiringEpisode, val day: LocalDate, val libraryId: Long?)
}

internal fun AiringEpisode.airingDay(zone: TimeZone): LocalDate {
    return Instant.fromEpochSeconds(airingAt).toLocalDateTime(zone).date
}
