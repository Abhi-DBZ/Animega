package eu.kanade.tachiyomi.data.download

/**
 * What deleting the downloads of a selection does.
 *
 * @param count how many downloads go.
 * @param bytes how much space they take.
 * @param keptCount how many downloads stay, as the download settings don't let them go.
 * @param canDelete whether the settings let anything of the selection go, even if it is only in the queue.
 */
data class DownloadsToDelete(
    val count: Int = 0,
    val bytes: Long = 0,
    val keptCount: Int = 0,
    val canDelete: Boolean = false,
) {
    operator fun plus(other: DownloadsToDelete) = DownloadsToDelete(
        count = count + other.count,
        bytes = bytes + other.bytes,
        keptCount = keptCount + other.keptCount,
        canDelete = canDelete || other.canDelete,
    )
}
