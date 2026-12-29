package eu.kanade.presentation.entries.components

/** @property description what's left of it without the line of the score. */
internal data class EntryScore(val value: String, val description: String)

/** Many sources write the score as stars and a number in front of the description. */
internal fun entryScore(description: String?): EntryScore? {
    val match = scoreRegex.find(description.orEmpty()) ?: return null
    return EntryScore(
        value = match.groupValues[1],
        description = description.orEmpty().substring(match.range.last + 1).trimStart(),
    )
}

/** "Episode 1: Assassination Time" without the number, for lists that show it on its own. */
internal fun titleWithoutNumber(title: String, number: Double): String {
    val match = numberedTitleRegex.matchEntire(title.trim()) ?: return title
    return if (match.groupValues[1].toDoubleOrNull() == number) match.groupValues[2] else title
}

/** Null if it isn't known or nothing was watched yet. */
internal fun minutesLeft(position: Long, duration: Long): Long? {
    if (position <= 0L || duration <= position) return null
    return ((duration - position) / 60_000L).coerceAtLeast(1L)
}

private val scoreRegex = Regex("""^\s*[★☆⯪⯨✩✮]+\s*(\d{1,2}(?:[.,]\d+)?)(?:\s*/\s*10)?[ \t]*(?:[\r\n]+|$)""")

// A number after the dash belongs to a double episode, like "Episode 1-2"
private val numberedTitleRegex = Regex(
    """(?:(?:episode|ep|chapter|ch)\.?\s*)?(\d+(?:\.\d+)?)\s*(?::|[\-–—](?!\s*\d))\s*(\S.*)""",
    RegexOption.IGNORE_CASE,
)
