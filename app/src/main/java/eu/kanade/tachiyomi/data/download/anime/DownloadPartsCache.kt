package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.util.lang.Hash.md5
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

/**
 * Keeps the parts of videos that are still downloading. FFmpeg can't go on with a file it didn't
 * finish, so a download that was stopped starts over, but reads the parts it already had from here.
 */
internal class DownloadPartsCache(private val dir: File) {

    /** @param video tells the videos of an episode apart, as their parts don't fit together. */
    fun forVideo(episodeId: Long, video: String): DownloadParts =
        DownloadParts(File(episodeDir(episodeId), md5(video)))

    fun delete(episodeId: Long) {
        episodeDir(episodeId).deleteRecursively()
    }

    /** Deletes the parts of all episodes but [keepEpisodeIds], the downloads still queued. */
    fun clean(keepEpisodeIds: Set<Long>) {
        val kept = keepEpisodeIds.mapTo(mutableSetOf()) { episodeDir(it).name }
        dir.listFiles().orEmpty().filter { it.name !in kept }.forEach(File::deleteRecursively)
    }

    private fun episodeDir(episodeId: Long) = File(dir, "episode_$episodeId")
}

/** The parts of one video, see [DownloadPartsCache]. */
class DownloadParts(
    private val dir: File,
    private val minFreeBytes: Long = MIN_FREE_BYTES,
) {

    private val reused = AtomicInteger()

    /** How many parts were read since this was created. */
    val reusedCount: Int get() = reused.get()

    fun read(key: String): ByteArray? {
        val file = file(key)
        if (!file.isFile) return null
        return try {
            file.readBytes().also { reused.incrementAndGet() }
        } catch (e: IOException) {
            null
        }
    }

    /** Does nothing when there is little space left: the video itself needs it. */
    fun write(key: String, bytes: ByteArray) {
        try {
            dir.mkdirs()
            if (dir.usableSpace < minFreeBytes) return
            // Only complete parts get their name, as the app can be stopped at any time
            val unfinished = File.createTempFile("part", ".tmp", dir)
            try {
                unfinished.writeBytes(bytes)
                unfinished.renameTo(file(key))
            } finally {
                unfinished.delete()
            }
        } catch (e: IOException) {
            logcat(LogPriority.WARN, e) { "Couldn't keep a part of a download" }
        }
    }

    fun clear() {
        dir.deleteRecursively()
    }

    private fun file(key: String) = File(dir, md5(key))

    private companion object {
        const val MIN_FREE_BYTES = 2L * 1024 * 1024 * 1024
    }
}
