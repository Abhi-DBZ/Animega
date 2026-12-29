package eu.kanade.tachiyomi.data.download.anime

import android.content.ContentResolver
import android.content.Context
import android.provider.DocumentsContract
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.util.lang.Hash.md5
import eu.kanade.tachiyomi.util.size
import eu.kanade.tachiyomi.util.storage.DiskUtil
import logcat.LogPriority
import tachiyomi.core.common.storage.extension
import tachiyomi.core.common.util.system.logcat
import java.io.File

/**
 * A downloaded episode: its video in the folder of the anime, next to the original if that was kept, or
 * the folder of its own that earlier versions gave every episode.
 */
class DownloadedEpisode internal constructor(internal val entries: List<UniFile>) {

    val videos: List<UniFile>
        get() = entries
            .flatMap { if (it.isDirectory) it.listFiles().orEmpty().toList() else listOf(it) }
            .filter { it.extension in EpisodeFileName.VIDEO_EXTENSIONS || "video" in it.type.orEmpty() }
            .sortedBy { KeptOriginalVideo.isKeptOriginal(it.name) }

    fun size(): Long = entries.sumOf { it.size().coerceAtLeast(0) }

    fun delete(): Boolean = entries.map(UniFile::delete).all { it }
}

/** The names of the videos in the folder of an anime, without their extension. */
internal object EpisodeFileName {

    val VIDEO_EXTENSIONS = listOf("mkv", "mp4")

    // Leaves room for the hash, ".original" and the extension, also while the file is copied
    private const val MAX_BYTES = DiskUtil.MAX_FILE_NAME_BYTES - 32

    fun of(episodeName: String, disallowNonAscii: Boolean): String =
        DiskUtil.buildValidFilename(episodeName.ifBlank { "Episode" }, MAX_BYTES, disallowNonAscii)

    /** For episodes that have the same name as another one of their anime. */
    fun withHash(name: String, episodeUrl: String): String = name + hashSuffix(episodeUrl)

    fun hashSuffix(episodeUrl: String): String = "_" + md5(episodeUrl).take(6)

    /** The name [file] belongs to, the same for a video and its kept original. Null if it isn't a video. */
    fun ofFile(file: String?): String? {
        if (file == null || file.substringAfterLast('.', "").lowercase() !in VIDEO_EXTENSIONS) return null
        return file.substringBeforeLast('.').removeSuffix(KeptOriginalVideo.SUFFIX)
    }

    /** The files an episode called [name] can have, the video itself first. */
    fun filesOf(name: String): List<String> =
        VIDEO_EXTENSIONS.map { "$name.$it" } + VIDEO_EXTENSIONS.map { "$name${KeptOriginalVideo.SUFFIX}.$it" }
}

/**
 * Moves the video in [episodeDir], and the original kept next to it, into [animeDir] as [name], and
 * deletes the then empty [episodeDir].
 *
 * @param replaces deletes a video of that name first. Otherwise nothing is moved if there is one.
 * @param mayCopy copies the video if the document provider can't move it, which takes the space twice.
 * @return the episode, or null if it couldn't be moved or [episodeDir] holds anything else. It is then
 *   still complete in [episodeDir].
 */
internal fun moveIntoAnimeDir(
    context: Context,
    episodeDir: UniFile,
    animeDir: UniFile,
    name: String,
    replaces: Boolean,
    mayCopy: Boolean,
): DownloadedEpisode? {
    val files = episodeDir.listFiles().orEmpty()
        .filter { it.name != DiskUtil.NOMEDIA_FILE && it.extension != "tmp" }
    val (originals, videos) = files.partition { KeptOriginalVideo.isKeptOriginal(it.name) }
    if (videos.size != 1 || originals.size > 1) return null
    if (files.any { it.extension?.lowercase() !in EpisodeFileName.VIDEO_EXTENSIONS || it.isDirectory }) return null

    val existing = EpisodeFileName.filesOf(name).mapNotNull(animeDir::findFile)
    if (existing.isNotEmpty() && !(replaces && existing.all(UniFile::delete))) return null

    val moved = mutableListOf<Pair<UniFile, String>>()
    for (file in videos + originals) {
        val oldName = file.name!!
        val suffix = if (file in originals) KeptOriginalVideo.SUFFIX else ""
        val target = file.moveTo(context, episodeDir, animeDir, "$name$suffix.${file.extension!!.lowercase()}", mayCopy)
        if (target == null) {
            moved.forEach { (movedFile, movedName) ->
                movedFile.moveTo(context, animeDir, episodeDir, movedName, mayCopy)
            }
            return null
        }
        moved += target to oldName
    }
    episodeDir.delete()
    return DownloadedEpisode(moved.map { it.first })
}

private fun UniFile.moveTo(
    context: Context,
    from: UniFile,
    to: UniFile,
    newName: String,
    mayCopy: Boolean,
): UniFile? {
    val path = filePath
    val targetPath = to.filePath
    if (path != null && targetPath != null && File(path).renameTo(File(targetPath, newName))) {
        to.findFile(newName)?.let { return it }
    }
    if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
        moveDocument(context, from, to, newName)?.let { return it }
    }
    return if (mayCopy) copyTo(to, newName) else null
}

/** Renamed first, as a move can't give the file another name. */
private fun UniFile.moveDocument(context: Context, from: UniFile, to: UniFile, newName: String): UniFile? {
    val oldName = name ?: return null
    if (oldName != newName && !renameTo(newName)) return null
    try {
        DocumentsContract.moveDocument(context.contentResolver, uri, from.uri, to.uri)
        to.findFile(newName)?.let { return it }
    } catch (e: Exception) {
        logcat(LogPriority.WARN, e) { "Failed to move $newName" }
    }
    if (oldName != newName) renameTo(oldName)
    return null
}

private fun UniFile.copyTo(to: UniFile, newName: String): UniFile? {
    val partName = "$newName.part"
    to.findFile(partName)?.delete()
    val copy = to.createFile(partName) ?: return null
    try {
        openInputStream().use { input ->
            copy.openOutputStream().use { output -> input.copyTo(output) }
        }
        if (copy.renameTo(newName)) {
            delete()
            return to.findFile(newName)
        }
    } catch (e: Exception) {
        logcat(LogPriority.ERROR, e) { "Failed to copy $newName" }
    }
    copy.delete()
    return null
}
