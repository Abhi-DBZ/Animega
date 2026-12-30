package eu.kanade.domain.ui.model

private const val MAX_RECENT_SEARCHES = 10

/** What was searched for last, newest first, as it's kept in the preferences. */
fun parseRecentSearches(preference: String): List<String> = preference.lines().filter { it.isNotBlank() }

fun List<String>.toRecentSearchesPreference(): String = joinToString("\n")

/** Adds a search in front. One that was there already moves there. */
fun List<String>.withRecentSearch(text: String): List<String> {
    val search = text.trim().replace('\n', ' ')
    return (listOf(search) + withoutRecentSearch(search)).take(MAX_RECENT_SEARCHES)
}

fun List<String>.withoutRecentSearch(text: String): List<String> = filterNot { it.equals(text, ignoreCase = true) }
