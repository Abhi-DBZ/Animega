package eu.kanade.tachiyomi.ui.home

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.ui.library.SecretCategoryFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga

/** The ids of what's in secret categories, which nothing outside the library shows. */
@Inject
class SecretEntries(
    getAnimeCategories: GetAnimeCategories,
    getMangaCategories: GetMangaCategories,
    getLibraryAnime: GetLibraryAnime,
    getLibraryManga: GetLibraryManga,
) {

    val anime: Flow<Set<Long>> =
        combine(getAnimeCategories.subscribe(), getLibraryAnime.subscribe()) { categories, rows ->
            secretIds(categories, rows, entryId = { it.id }, categoryId = { it.category })
        }
            .distinctUntilChanged()

    val manga: Flow<Set<Long>> =
        combine(getMangaCategories.subscribe(), getLibraryManga.subscribe()) { categories, rows ->
            secretIds(categories, rows, entryId = { it.id }, categoryId = { it.category })
        }
            .distinctUntilChanged()

    private fun <T> secretIds(
        categories: List<Category>,
        rows: List<T>,
        entryId: (T) -> Long,
        categoryId: (T) -> Long,
    ): Set<Long> {
        val shown = SecretCategoryFilter.withoutSecretEntries(categories, rows, entryId, categoryId)
        return rows.mapTo(HashSet(), entryId) - shown.mapTo(HashSet(), entryId)
    }
}
