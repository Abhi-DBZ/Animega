package eu.kanade.tachiyomi.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.tachiyomi.data.anilist.AniListInfo
import eu.kanade.tachiyomi.data.anilist.AniListPages
import eu.kanade.tachiyomi.data.anilist.FindInLibrary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

/** Everything AniList knows about one title. */
@AssistedInject
class TitleInfoScreenModel(
    @Assisted private val id: Long,
    @Assisted private val media: HistoryMedia,
    private val aniListPages: AniListPages,
    private val findInLibrary: FindInLibrary,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(id: Long, media: HistoryMedia): TitleInfoScreenModel
    }

    private val mutableState = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.value = State.Loading
        viewModelScope.launch {
            mutableState.value = try {
                val info = aniListPages.title(id)
                State.Loaded(info, findInLibrary.await(media, info.media))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e) { "Failed to load a title of AniList" }
                State.Failed
            }
        }
    }

    /** It may have been added to the library on a page opened from here. */
    fun refreshLibraryId() {
        val loaded = state.value as? State.Loaded ?: return
        viewModelScope.launch {
            mutableState.value = loaded.copy(libraryId = findInLibrary.await(media, loaded.info.media))
        }
    }

    sealed interface State {
        data object Loading : State
        data object Failed : State

        /** @property libraryId null if it isn't in the library. */
        data class Loaded(val info: AniListInfo, val libraryId: Long?) : State
    }
}
