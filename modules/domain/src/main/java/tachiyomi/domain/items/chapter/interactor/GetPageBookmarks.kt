package tachiyomi.domain.items.chapter.interactor

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.items.chapter.model.PageBookmark
import tachiyomi.domain.items.chapter.repository.PageBookmarkRepository

@Inject
class GetPageBookmarks(
    private val repository: PageBookmarkRepository,
) {

    suspend fun await(mangaId: Long): List<PageBookmark> {
        return repository.getPageBookmarks(listOf(mangaId))
    }

    fun subscribe(mangaId: Long): Flow<List<PageBookmark>> {
        return repository.getPageBookmarksAsFlow(mangaId)
    }
}
