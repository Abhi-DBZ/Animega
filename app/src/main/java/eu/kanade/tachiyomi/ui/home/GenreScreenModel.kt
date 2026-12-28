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
import eu.kanade.tachiyomi.data.anilist.AniListPages
import eu.kanade.tachiyomi.data.anilist.FindInLibrary
import eu.kanade.tachiyomi.data.home.AniListMedia
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

/** What AniList has of one genre, the most popular first. */
@AssistedInject
class GenreScreenModel(
    @Assisted private val genre: String,
    @Assisted private val media: HistoryMedia,
    private val aniListPages: AniListPages,
    private val findInLibrary: FindInLibrary,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(genre: String, media: HistoryMedia): GenreScreenModel
    }

    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> = mutableState.asStateFlow()

    private var loadedPages = 0

    init {
        loadMore()
    }

    /** Adds the next titles, unless that's already going on or there are no more. */
    fun loadMore() {
        val current = state.value
        if (current.isLoading || !current.hasMore) return
        mutableState.update { it.copy(isLoading = true, hasFailed = false) }
        viewModelScope.launch {
            try {
                val page = aniListPages.genre(genre, isAnime = media == HistoryMedia.Anime, page = loadedPages + 1)
                val libraryIds = findInLibrary.await(media, page.media)
                loadedPages++
                mutableState.update {
                    it.copy(
                        items = (it.items + page.media).distinctBy(AniListMedia::id),
                        libraryIds = it.libraryIds + libraryIds,
                        hasMore = page.hasMore,
                        isLoading = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e) { "Failed to load a genre of AniList" }
                mutableState.update { it.copy(isLoading = false, hasFailed = true) }
            }
        }
    }

    /** @property libraryIds the ids in the library by the ones on AniList. */
    data class State(
        val items: List<AniListMedia> = emptyList(),
        val libraryIds: Map<Long, Long> = emptyMap(),
        val hasMore: Boolean = true,
        val isLoading: Boolean = false,
        val hasFailed: Boolean = false,
    )
}
