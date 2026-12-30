package eu.kanade.tachiyomi.data.library

/** A library grouped by tag only has a group for a tag that more titles than this have. */
private const val MAX_WITHOUT_GROUP = 3

/**
 * The titles in one group of a library that is grouped by tag. Those without a tag of their own group are in the
 * group that no tag gave its id.
 *
 * @param groupId the id of the group's category, which the library makes from the name of the tag.
 */
internal fun <T> List<T>.inTagGroup(groupId: Long, entryId: (T) -> Long, tags: (T) -> List<String>?): List<T> {
    val tagged = filter { row -> tags(row).orEmpty().any { it.hashCode().toLong() == groupId } }
    if (tagged.isNotEmpty()) return tagged
    val tagsWithGroup = distinctBy(entryId)
        .flatMap { tags(it).orEmpty().distinct() }
        .groupingBy { it }
        .eachCount()
        .filterValues { it > MAX_WITHOUT_GROUP }
    return filter { row -> tags(row).orEmpty().none { it in tagsWithGroup } }
}
