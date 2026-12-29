package tachiyomi.source.local.io.manga

import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import tachiyomi.domain.storage.service.StorageManager

@Inject
@SingleIn(AppScope::class)
class LocalMangaSourceFileSystem(
    private val storageManager: StorageManager,
) {

    /** Whether there is a manga in the local source, looked up again for every collector. */
    val hasEntries: Flow<Boolean> = storageManager.changes
        .onStart { emit(Unit) }
        .map {
            getFilesInBaseDirectory().any { !it.name.orEmpty().startsWith('.') && it.isDirectory }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    fun getBaseDirectory(): UniFile? {
        return storageManager.getLocalMangaSourceDirectory()
    }

    fun getFilesInBaseDirectory(): List<UniFile> {
        return getBaseDirectory()?.listFiles().orEmpty().toList()
    }

    fun getMangaDirectory(name: String): UniFile? {
        return name
            .split('/', '\\')
            .filter { it.isNotBlank() }
            .fold(getBaseDirectory()) { directory, part ->
                directory
                    ?.findFile(part)
                    ?.takeIf { it.isDirectory }
            }
    }

    fun getFilesInMangaDirectory(name: String): List<UniFile> {
        return getMangaDirectory(name)?.listFiles().orEmpty().toList()
    }
}
