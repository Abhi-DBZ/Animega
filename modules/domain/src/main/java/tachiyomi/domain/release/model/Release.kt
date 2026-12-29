package tachiyomi.domain.release.model

/**
 * Contains information about the latest release.
 */
data class Release(
    val version: String,
    val info: String,
    val releaseLink: String,
    val downloadLink: String,
    /** In bytes, or 0 if it isn't known. */
    val downloadSize: Long = 0,
)
