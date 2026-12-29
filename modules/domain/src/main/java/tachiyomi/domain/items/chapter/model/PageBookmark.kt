package tachiyomi.domain.items.chapter.model

/** @property page the index of the page in the chapter, so the first one is 0. */
data class PageBookmark(
    val mangaId: Long,
    val chapterId: Long,
    val chapterName: String,
    val page: Int,
)
