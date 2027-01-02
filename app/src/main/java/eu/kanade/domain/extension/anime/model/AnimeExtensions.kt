package eu.kanade.domain.extension.anime.model

import eu.kanade.tachiyomi.extension.anime.model.AnimeExtension
import mihon.domain.extension.model.ExtensionStore

data class AnimeExtensions(
    val updates: List<AnimeExtension.Installed>,
    val loaded: List<AnimeExtension.Loaded>,
    val available: List<AnimeExtension.Available>,
    val notLoaded: List<AnimeExtension.NotLoaded>,
    /** More that could be installed, in languages that are turned off. */
    val otherLanguages: List<AnimeExtension.Available>,
) {
    /** Where all of these come from. */
    val stores: List<ExtensionStore>
        get() {
            val installed = (updates + loaded + notLoaded).mapNotNull { it.store }
            val installable = (available + otherLanguages).map { it.store }
            return (installed + installable).distinctBy { it.indexUrl }
        }

    /** Those of the stores with these addresses, or all for none. Stores that are gone by now don't count. */
    fun ofStores(indexUrls: Set<String>): AnimeExtensions {
        val wanted = indexUrls intersect stores.mapTo(mutableSetOf()) { it.indexUrl }
        if (wanted.isEmpty()) return this
        return AnimeExtensions(
            updates = updates.filter { it.store?.indexUrl in wanted },
            loaded = loaded.filter { it.store?.indexUrl in wanted },
            available = available.filter { it.store.indexUrl in wanted },
            notLoaded = notLoaded.filter { it.store?.indexUrl in wanted },
            otherLanguages = otherLanguages.filter { it.store.indexUrl in wanted },
        )
    }
}
