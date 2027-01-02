package eu.kanade.presentation.browse.components

import androidx.compose.runtime.Immutable
import mihon.domain.extension.model.ExtensionStore

/**
 * What the list of extensions can be narrowed down to.
 *
 * @param selectedStores the addresses of the stores to show, empty for all.
 * @param languageCounts how many extensions can be installed in each language, with the ones that are turned off.
 */
@Immutable
data class ExtensionFilters(
    val stores: List<ExtensionStore> = emptyList(),
    val selectedStores: Set<String> = emptySet(),
    val languages: List<String> = emptyList(),
    val enabledLanguages: Set<String> = emptySet(),
    val languageCounts: Map<String, Int> = emptyMap(),
) {
    /** The languages aren't counted, as some are always off. */
    val activeCount: Int
        get() = stores.count { it.indexUrl in selectedStores }
}
