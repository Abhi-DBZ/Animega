package eu.kanade.tachiyomi.data.anilist

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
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

    /** Returns false if [uri] isn't a picture that can be read. */
    suspend fun set(uri: Uri): Boolean = withIOContext {
        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(PICTURE_SIZE)
            .scale(Scale.FILL)
            .allowHardware(false)
            .build()
        val bitmap = context.imageLoader.execute(request).image?.toBitmap() ?: return@withIOContext false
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
