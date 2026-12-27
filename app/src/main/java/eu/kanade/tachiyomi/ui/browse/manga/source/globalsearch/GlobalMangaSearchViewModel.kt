package eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch

import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.data.anilist.SearchProgress
import eu.kanade.tachiyomi.data.anilist.findTitle
import eu.kanade.tachiyomi.extension.manga.MangaExtensionManager
import eu.kanade.tachiyomi.source.CatalogueSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.source.manga.service.MangaSourceManager

@AssistedInject
class GlobalMangaSearchViewModel(
    @Assisted initialQuery: String,
    @Assisted initialExtensionFilter: String?,
    @Assisted titles: List<String>,
    sourcePreferences: SourcePreferences,
    sourceManager: MangaSourceManager,
    extensionManager: MangaExtensionManager,
    networkToLocalManga: NetworkToLocalManga,
    getManga: GetManga,
    preferences: SourcePreferences,
) : MangaSearchViewModel(
    initialState = State(
        searchQuery = initialQuery,
        // Without pinned sources there would be nothing to search
        sourceFilter = if (titles.isNotEmpty() || sourcePreferences.pinnedMangaSources.get().isEmpty()) {
            MangaSourceFilter.All
        } else {
            MangaSourceFilter.PinnedOnly
        },
    ),
    sourcePreferences = sourcePreferences,
    sourceManager = sourceManager,
    extensionManager = extensionManager,
    networkToLocalManga = networkToLocalManga,
    getManga = getManga,
    preferences = preferences,
) {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(
            initialQuery: String,
            initialExtensionFilter: String?,
            titles: List<String>,
        ): GlobalMangaSearchViewModel
    }

    private val mutableFinding = MutableStateFlow(titles.isNotEmpty())

    /** Whether the one manga to open is still looked for. */
    val finding: StateFlow<Boolean> = mutableFinding.asStateFlow()

    private val mutableFoundId = MutableStateFlow<Long?>(null)
    val foundId: StateFlow<Long?> = mutableFoundId.asStateFlow()

    private var findJob: Job? = null

    init {
        extensionFilter = initialExtensionFilter
        if (titles.isNotEmpty()) {
            findJob = viewModelScope.launch {
                val id = findTitle(titles, state.map { it.toProgress() }) { name ->
                    updateSearchQuery(name)
                    search()
                }
                if (id != null) mutableFoundId.value = id else mutableFinding.value = false
            }
        } else if (initialQuery.isNotBlank() || !initialExtensionFilter.isNullOrBlank()) {
            if (extensionFilter != null) {
                // we're going to use custom extension filter instead
                setSourceFilter(MangaSourceFilter.All)
            }
            search()
        }
    }

    /** Stops looking for the one to open. */
    fun showResults() {
        findJob?.cancel()
        mutableFinding.value = false
    }

    private fun State.toProgress() = SearchProgress(
        found = items.values
            .filterIsInstance<MangaSearchItemResult.Success>()
            .flatMap { it.result }
            .map { it.id to it.title },
        isFinished = !isSearching,
    )

    override suspend fun getEnabledSources(): List<CatalogueSource> {
        return super.getEnabledSources()
            .filter { state.value.sourceFilter != MangaSourceFilter.PinnedOnly || "${it.id}" in pinnedSources }
    }
}
