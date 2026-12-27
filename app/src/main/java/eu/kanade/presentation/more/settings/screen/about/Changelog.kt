package eu.kanade.presentation.more.settings.screen.about

/** What changed in one version, as Markdown. */
internal data class ChangelogEntry(val version: String, val notes: String)

/** Splits a changelog that has a second level heading for each version. */
internal fun parseChangelog(text: String): List<ChangelogEntry> {
    return text.replace("\r\n", "\n")
        .split(versionHeading)
        // What comes before the first version
        .drop(1)
        .map { section ->
            ChangelogEntry(
                version = section.substringBefore('\n').trim(),
                notes = section.substringAfter('\n', missingDelimiterValue = "").trim(),
            )
        }
}

private val versionHeading = "^## ".toRegex(RegexOption.MULTILINE)
