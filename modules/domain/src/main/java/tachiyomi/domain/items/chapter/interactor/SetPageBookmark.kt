package tachiyomi.domain.items.chapter.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.items.chapter.repository.PageBookmarkRepository

@Inject
class SetPageBookmark(
    private val repository: PageBookmarkRepository,
) {

    suspend fun await(chapterId: Long, page: Int, bookmarked: Boolean) {
        repository.setPageBookmark(chapterId, page, bookmarked)
    }
}
