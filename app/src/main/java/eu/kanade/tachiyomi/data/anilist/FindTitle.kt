package eu.kanade.tachiyomi.data.anilist

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * How far a search in the extensions is.
 *
 * @property found the titles found so far with their ids, those of pinned extensions first.
 */
data class SearchProgress(val found: List<Pair<Long, String>>, val isFinished: Boolean)

/**
 * Searches the extensions for something known as [titles] and returns the id of the result that's surely it. Without
 * one it returns null, and the last search is the one that found the most fitting results.
 */
internal suspend fun findTitle(
    titles: List<String>,
    progress: Flow<SearchProgress>,
    search: (String) -> Unit,
): Long? {
    val wanted = titles.map(::comparableTitle).filter { it.isNotEmpty() }.toSet()
    suspend fun ask(name: String): SearchProgress {
        search(name)
        return withTimeoutOrNull(PATIENCE) { progress.first { it.isFinished || it.idOf(wanted) != null } }
            ?: progress.first()
    }

    val names = titles.filter { it.isNotBlank() }.distinct()
    var similar: String? = null
    for (name in names) {
        val answer = ask(name)
        answer.idOf(wanted)?.let { return it }
        if (similar == null && answer.found.isNotEmpty()) similar = name
    }
    if (similar != null) {
        if (similar != names.last()) search(similar)
        return null
    }
    // A season that no extension has yet: at least the ones before it
    for (name in names.map(::withoutSeason).distinct() - names.toSet()) {
        if (ask(name).found.isNotEmpty()) break
    }
    return null
}

private fun SearchProgress.idOf(wanted: Set<String>): Long? {
    return found.firstOrNull { (_, title) -> comparableTitle(title) in wanted }?.first
}

/** The same for "2nd Season" and "Season 2". */
private fun comparableTitle(title: String) = plainTitle(title.replace(NUMBERED_SEASON, "season $1"))

/** The name of the whole series, or [title] itself if it names no season. */
internal fun withoutSeason(title: String): String = title.replace(SEASON, "").ifBlank { title }

private val NUMBERED_SEASON = Regex("""(\d+)(?:st|nd|rd|th) season""", RegexOption.IGNORE_CASE)

private val SEASON = Regex(
    """[\s:,–-]+(?:season \d+|\d+(?:st|nd|rd|th) season|(?:the )?final season|part \d+)\b.*$""",
    RegexOption.IGNORE_CASE,
)

/** How long slow extensions are waited for, for each name. */
private val PATIENCE = 8.seconds
