package eu.kanade.tachiyomi.data.anilist

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import androidx.core.graphics.createBitmap
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.util.lang.withIOContext
import java.io.File

/** The user's own picture. It's only kept in the app, as AniList takes new pictures on its website only. */
@Inject
@SingleIn(AppScope::class)
class ProfilePicture(
    private val context: Context,
    preferenceStore: PreferenceStore,
) {

    // A new name for each picture, so none is shown from the memory of the one before
    private val fileName = preferenceStore.getString(Preference.appStateKey("profile_picture"), "")

    private val folder get() = File(context.filesDir, "profile")

    /** Null to show the one of the account. */
    val current: Flow<File?> = fileName.changes()
        .map { name -> if (name.isEmpty()) null else File(folder, name).takeIf { it.exists() } }
        .flowOn(Dispatchers.IO)

    /** The picture to choose a part of, or null if [uri] isn't one that can be read. */
    suspend fun load(uri: Uri): Bitmap? = withIOContext {
        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(LOADED_SIZE)
            .scale(Scale.FIT)
            .allowHardware(false)
            .build()
        context.imageLoader.execute(request).image?.toBitmap()
    }

    /** Keeps the [part] of [picture], a square. Returns false if it can't be saved. */
    suspend fun set(picture: Bitmap, part: Rect): Boolean = withIOContext {
        val size = part.width().coerceIn(1, PICTURE_SIZE)
        val bitmap = createBitmap(size, size)
        Canvas(bitmap).drawBitmap(picture, part, Rect(0, 0, size, size), Paint(Paint.FILTER_BITMAP_FLAG))
        folder.mkdirs()
        val file = File(folder, "picture_${System.currentTimeMillis()}.png")
        val isSaved = file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (isSaved) replaceBy(file.name) else file.delete()
        isSaved
    }

    suspend fun remove() = withIOContext { replaceBy("") }

    private fun replaceBy(name: String) {
        fileName.set(name)
        folder.listFiles()?.filter { it.name != name }?.forEach { it.delete() }
    }
}

private const val PICTURE_SIZE = 512
private const val LOADED_SIZE = 1536
