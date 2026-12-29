package tachiyomi.data.items.chapter

import app.cash.sqldelight.async.coroutines.awaitAsList
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import tachiyomi.data.Database
import tachiyomi.data.subscribeToList
import tachiyomi.domain.items.chapter.model.PageBookmark
import tachiyomi.domain.items.chapter.repository.PageBookmarkRepository

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class PageBookmarkRepositoryImpl(
    private val database: Database,
) : PageBookmarkRepository {

    override fun getPageBookmarksAsFlow(mangaId: Long): Flow<List<PageBookmark>> {
        return database.page_bookmarkQueries
            .getByMangaIds(listOf(mangaId), ::mapPageBookmark)
            .subscribeToList()
    }

    override suspend fun getPageBookmarks(mangaIds: List<Long>): List<PageBookmark> {
        return database.page_bookmarkQueries
            .getByMangaIds(mangaIds, ::mapPageBookmark)
            .awaitAsList()
    }

    override suspend fun setPageBookmark(chapterId: Long, page: Int, bookmarked: Boolean) {
        if (bookmarked) {
            database.page_bookmarkQueries.insert(
                chapterId = chapterId,
                page = page.toLong(),
                createdAt = System.currentTimeMillis(),
            )
        } else {
            database.page_bookmarkQueries.remove(chapterId = chapterId, page = page.toLong())
        }
    }

    private fun mapPageBookmark(mangaId: Long, chapterId: Long, chapterName: String, page: Long) =
        PageBookmark(mangaId, chapterId, chapterName, page.toInt())
}
