package eu.kanade.domain.extension.manga.model

import eu.kanade.tachiyomi.extension.manga.model.MangaExtension
import mihon.domain.extension.model.ExtensionStore

data class MangaExtensions(
    val updates: List<MangaExtension.Installed>,
    val loaded: List<MangaExtension.Loaded>,
    val available: List<MangaExtension.Available>,
    val notLoaded: List<MangaExtension.NotLoaded>,
    /** More that could be installed, in languages that are turned off. */
    val otherLanguages: List<MangaExtension.Available>,
) {
    /** Where all of these come from. */
    val stores: List<ExtensionStore>
        get() {
            val installed = (updates + loaded + notLoaded).mapNotNull { it.store }
            val installable = (available + otherLanguages).map { it.store }
            return (installed + installable).distinctBy { it.indexUrl }
        }

    /** Those of the stores with these addresses, or all for none. Stores that are gone by now don't count. */
    fun ofStores(indexUrls: Set<String>): MangaExtensions {
        val wanted = indexUrls intersect stores.mapTo(mutableSetOf()) { it.indexUrl }
        if (wanted.isEmpty()) return this
        return MangaExtensions(
            updates = updates.filter { it.store?.indexUrl in wanted },
            loaded = loaded.filter { it.store?.indexUrl in wanted },
            available = available.filter { it.store.indexUrl in wanted },
            notLoaded = notLoaded.filter { it.store?.indexUrl in wanted },
            otherLanguages = otherLanguages.filter { it.store.indexUrl in wanted },
        )
    }
}
