package eu.kanade.tachiyomi.data.download.anime

/**
 * The [server] and the [title] of the video the user picked for every download of an anime. Titles often carry the
 * file size or the episode, so other episodes are matched by the quality in the title.
 */
data class DownloadVideoChoice(val server: String, val title: String) {

    private val height = heightOf(title)
    private val words = wordsOf(title)

    fun serialize(): String = server.replace('\n', ' ') + '\n' + title

    fun isServer(name: String): Boolean = name.replace('\n', ' ') == server.replace('\n', ' ')

    fun hasQuality(videoTitle: String): Boolean =
        if (height != null) heightOf(videoTitle) == height else videoTitle == title

    /** How much of the title is the same, which tells videos of one quality apart, such as by their language. */
    fun similarity(videoTitle: String): Int = wordsOf(videoTitle).count { it in words }

    /** The index of the video of [titles] in the picked quality that is most like it, or -1 if there is none. */
    fun bestMatch(titles: List<String>): Int =
        titles.indices.filter { hasQuality(titles[it]) }.maxByOrNull { similarity(titles[it]) } ?: -1

    companion object {
        private val HEIGHT = Regex("""(?<![a-z0-9])(?:\d{3,4}x)?(\d{3,4})p""", RegexOption.IGNORE_CASE)
        private val SIZE = Regex("""(?<![a-z0-9])\d{3,4}x(\d{3,4})(?!\d)""", RegexOption.IGNORE_CASE)
        private val UHD = Regex("""(?<![a-z0-9])4k(?![a-z0-9])""", RegexOption.IGNORE_CASE)
        private val FILE_SIZE = Regex("""\d+(?:[.,]\d+)?\s*[gm]i?b(?![a-z0-9])""")
        private val NOT_A_WORD = Regex("""[^\p{L}\p{N}]+""")

        fun parse(value: String): DownloadVideoChoice? {
            val parts = value.split('\n', limit = 2)
            return if (parts.size == 2) DownloadVideoChoice(parts[0], parts[1]) else null
        }

        /** The height in a video's title, such as 1080 for "Hindi 1080p [2.1 GB]". */
        fun heightOf(title: String): Int? =
            (HEIGHT.find(title) ?: SIZE.find(title))?.groupValues?.get(1)?.toInt()
                ?: if (UHD.containsMatchIn(title)) 2160 else null

        private fun wordsOf(title: String): Set<String> =
            title.lowercase().replace(FILE_SIZE, " ").split(NOT_A_WORD).filterTo(mutableSetOf()) { it.isNotEmpty() }
    }
}
