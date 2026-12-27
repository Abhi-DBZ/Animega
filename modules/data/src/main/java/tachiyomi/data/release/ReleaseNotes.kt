package tachiyomi.data.release

/**
 * The notes of all versions after [installedVersion], newest first and at most [limit] of them. With more than one,
 * each gets its version as heading.
 */
internal fun List<GithubRelease>.notesSince(installedVersion: String, limit: Int): String {
    val installed = versionParts(installedVersion)
    val skipped = filter { compareVersions(versionParts(it.version), installed) > 0 }.take(limit)
    return skipped.singleOrNull()?.info
        ?: skipped.joinToString("\n\n") { "### ${it.version.removePrefix("v")}\n\n${it.info.trim()}" }
}

private fun versionParts(version: String): List<Int> {
    return version.split('.').map { part -> part.filter(Char::isDigit).toIntOrNull() ?: 0 }
}

private fun compareVersions(first: List<Int>, second: List<Int>): Int {
    repeat(maxOf(first.size, second.size)) { index ->
        val difference = first.getOrElse(index) { 0 }.compareTo(second.getOrElse(index) { 0 })
        if (difference != 0) return difference
    }
    return 0
}
