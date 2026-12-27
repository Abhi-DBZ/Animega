package eu.kanade.domain.history

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore

/** How many pages the chapters read last have, to show how far along they are. Only the reader finds that out. */
@Inject
@SingleIn(AppScope::class)
class ChapterPageCounts(preferenceStore: PreferenceStore) {

    private val stored = preferenceStore.getString(Preference.appStateKey("reader_page_counts"), "")

    /** The page counts by chapter id. */
    fun changes(): Flow<Map<Long, Int>> = stored.changes().map(::parsePageCounts)

    @Synchronized
    fun put(chapterId: Long, pageCount: Int) {
        val counts = parsePageCounts(stored.get())
        if (pageCount <= 0 || counts[chapterId] == pageCount) return
        stored.set(formatPageCounts(counts - chapterId + (chapterId to pageCount)))
    }
}

/** Writes the newest [limit] of [counts], which are the last ones, as "id:count,id:count". */
internal fun formatPageCounts(counts: Map<Long, Int>, limit: Int = 60): String {
    return counts.entries.toList().takeLast(limit).joinToString(",") { "${it.key}:${it.value}" }
}

internal fun parsePageCounts(text: String): Map<Long, Int> {
    return buildMap {
        text.split(',').forEach { item ->
            val id = item.substringBefore(':').toLongOrNull()
            val count = item.substringAfter(':', missingDelimiterValue = "").toIntOrNull()
            if (id != null && count != null) put(id, count)
        }
    }
}
