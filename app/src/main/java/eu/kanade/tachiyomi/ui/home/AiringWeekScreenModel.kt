package eu.kanade.tachiyomi.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import kotlin.time.Clock

/** All episodes that air from today on for a week. */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class AiringWeekScreenModel(
    private val getAiringWeek: GetAiringWeek,
) : ViewModel() {

    private val mutableState = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = mutableState.asStateFlow()

    private var loadedOn: LocalDate? = null

    init {
        load()
    }

    /** Loads the week again once a new day starts. */
    fun setToday(day: LocalDate) {
        if (loadedOn?.let { day > it } == true) load()
    }

    fun load() {
        loadedOn = Clock.System.todayIn(TimeZone.currentSystemDefault())
        mutableState.value = State.Loading
        viewModelScope.launch {
            mutableState.value = try {
                State.Loaded(getAiringWeek.await())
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
}
