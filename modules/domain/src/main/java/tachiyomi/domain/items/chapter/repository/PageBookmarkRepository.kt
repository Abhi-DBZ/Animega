package tachiyomi.domain.items.chapter.repository

import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.items.chapter.model.PageBookmark

interface PageBookmarkRepository {

    fun getPageBookmarksAsFlow(mangaId: Long): Flow<List<PageBookmark>>

    suspend fun getPageBookmarks(mangaIds: List<Long>): List<PageBookmark>

    suspend fun setPageBookmark(chapterId: Long, page: Int, bookmarked: Boolean)
}
