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

/** Some notes under one heading, like "New" or "Fixed". The [title] is null for notes without one. */
internal data class ChangelogSection(val title: String?, val notes: String)

/** Splits the notes of a version at their third level headings. */
internal fun parseChangelogSections(notes: String): List<ChangelogSection> {
    val parts = notes.replace("\r\n", "\n").split(sectionHeading)
    val untitled = ChangelogSection(title = null, notes = parts.first().trim())
    val titled = parts.drop(1).map { section ->
        ChangelogSection(
            title = section.substringBefore('\n').trim(),
            notes = section.substringAfter('\n', missingDelimiterValue = "").trim(),
        )
    }
    return listOf(untitled).filter { it.notes.isNotEmpty() } + titled
}

private val sectionHeading = "^### ".toRegex(RegexOption.MULTILINE)
private val versionHeading = "^## ".toRegex(RegexOption.MULTILINE)
