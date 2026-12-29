package eu.kanade.tachiyomi.ui.player.utils

import android.content.Context
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import `is`.xyz.mpv.MPV
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import java.io.File
import java.io.IOException

private const val CLAMP = "Anime4K_Clamp_Highlights.glsl"
private const val RESTORE_SMALL = "Anime4K_Restore_CNN_S.glsl"
private const val RESTORE_MEDIUM = "Anime4K_Restore_CNN_M.glsl"
private const val UPSCALE_SMALL = "Anime4K_Upscale_CNN_x2_S.glsl"
private const val UPSCALE_MEDIUM = "Anime4K_Upscale_CNN_x2_M.glsl"
private const val DOWNSCALE_X2 = "Anime4K_AutoDownscalePre_x2.glsl"
private const val DOWNSCALE_X4 = "Anime4K_AutoDownscalePre_x4.glsl"

/**
 * How much the lines of an anime are sharpened, with the shaders of https://github.com/bloc97/Anime4K.
 *
 * @param shaders the files in the order they are applied.
 */
enum class Anime4KMode(val titleRes: StringResource, val shaders: List<String>) {
    Off(MR.strings.off, emptyList()),
    Light(TLMR.strings.anime4k_light, listOf(CLAMP, RESTORE_SMALL, UPSCALE_SMALL)),

    /** Mode A of Anime4K for weaker graphics chips. */
    Strong(
        TLMR.strings.anime4k_strong,
        listOf(CLAMP, RESTORE_MEDIUM, UPSCALE_MEDIUM, DOWNSCALE_X2, DOWNSCALE_X4, UPSCALE_SMALL),
    ),
}

internal const val ANIME4K_DIR = "anime4k"

/** Changes only the shaders of Anime4K, so the ones from the mpv.conf of the user stay. */
fun MPV.applyAnime4K(context: Context, mode: Anime4KMode) {
    val directory = context.filesDir.resolve(PlayerActivity.MPV_DIR).resolve(ANIME4K_DIR)
    Anime4KMode.entries.flatMap { it.shaders }.distinct().forEach {
        command("change-list", "glsl-shaders", "remove", directory.resolve(it).path)
    }
    try {
        mode.shaders.map { installShader(context, directory, it) }.forEach {
            command("change-list", "glsl-shaders", "append", it.path)
        }
    } catch (e: IOException) {
        logcat(LogPriority.ERROR, e) { "Could not prepare Anime4K" }
    }
}

/** mpv can't read the files inside the app package. */
private fun installShader(context: Context, directory: File, name: String): File {
    val content = context.assets.open("$ANIME4K_DIR/$name").use { it.readBytes() }
    val file = directory.resolve(name)
    if (file.length() != content.size.toLong()) {
        directory.mkdirs()
        file.writeBytes(content)
    }
    return file
}
