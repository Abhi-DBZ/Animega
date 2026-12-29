package eu.kanade.domain.source.anime.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.domain.source.service.SourcePreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import tachiyomi.domain.source.anime.model.AnimeSource
import tachiyomi.domain.source.anime.model.Pin
import tachiyomi.domain.source.anime.model.Pins
import tachiyomi.domain.source.anime.repository.AnimeSourceRepository
import tachiyomi.source.local.entries.anime.LocalAnimeSource
import tachiyomi.source.local.io.anime.LocalAnimeSourceFileSystem

@Inject
class GetEnabledAnimeSources(
    private val repository: AnimeSourceRepository,
    private val preferences: SourcePreferences,
    private val localFileSystem: LocalAnimeSourceFileSystem,
) {

    /** The local source is left out while it's empty, unless it's pinned. */
    fun subscribe(): Flow<List<AnimeSource>> {
        return combine(subscribeAll(), localFileSystem.hasEntries) { sources, hasLocalEntries ->
            sources.filter { hasLocalEntries || it.id != LocalAnimeSource.ID || Pin.Actual in it.pin }
        }
            .distinctUntilChanged()
    }

    private fun subscribeAll(): Flow<List<AnimeSource>> {
        return combine(
            preferences.pinnedAnimeSources.changes(),
            preferences.enabledLanguages.changes(),
            preferences.disabledAnimeSources.changes(),
            preferences.lastUsedAnimeSource.changes(),
            repository.getAnimeSources(),
        ) { pinnedSourceIds, enabledLanguages, disabledSources, lastUsedSource, sources ->
            sources
                .filter { it.lang in enabledLanguages || it.id == LocalAnimeSource.ID }
                .filterNot { it.id.toString() in disabledSources }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
                .flatMap {
                    val flag = if ("${it.id}" in pinnedSourceIds) Pins.pinned else Pins.unpinned
                    val source = it.copy(pin = flag)
                    val toFlatten = mutableListOf(source)
                    if (source.id == lastUsedSource) {
                        toFlatten.add(source.copy(isUsedLast = true, pin = source.pin - Pin.Actual))
                    }
                    toFlatten
                }
        }
            .distinctUntilChanged()
    }
}
