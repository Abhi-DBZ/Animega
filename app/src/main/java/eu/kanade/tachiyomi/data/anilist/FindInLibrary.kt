package eu.kanade.tachiyomi.data.anilist

import dev.zacsweers.metro.Inject
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.ui.library.SecretCategoryFilter
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.manga.interactor.GetMangaCategories
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga

/** Finds the anime or manga of the library that something on AniList is about. Secret ones don't count. */
@Inject
class FindInLibrary(
    private val getAnimeCategories: GetAnimeCategories,
    private val getMangaCategories: GetMangaCategories,
    private val getLibraryAnime: GetLibraryAnime,
    private val getLibraryManga: GetLibraryManga,
) {

    suspend fun await(media: HistoryMedia, item: AniListMedia): Long? = await(media, listOf(item))[item.id]

    /** The ids in the library by the ids on AniList, for those of [items] that are there. */
    suspend fun await(media: HistoryMedia, items: List<AniListMedia>): Map<Long, Long> = withIOContext {
        val idsByTitle = when (media) {
            HistoryMedia.Anime -> SecretCategoryFilter.withoutSecretEntries(
                allCategories = getAnimeCategories.await(),
                rows = getLibraryAnime.await(),
                entryId = { it.id },
                categoryId = { it.category },
            ).associate { it.anime.title.lowercase() to it.id }

            HistoryMedia.Manga -> SecretCategoryFilter.withoutSecretEntries(
                allCategories = getMangaCategories.await(),
                rows = getLibraryManga.await(),
                entryId = { it.id },
                categoryId = { it.category },
            ).associate { it.manga.title.lowercase() to it.id }
        }
        buildMap {
            items.forEach { item ->
                item.allTitles.firstNotNullOfOrNull { idsByTitle[it.lowercase()] }?.let { put(item.id, it) }
            }
        }
    }
}
