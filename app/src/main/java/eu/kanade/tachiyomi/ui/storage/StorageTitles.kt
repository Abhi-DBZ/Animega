package eu.kanade.tachiyomi.ui.storage

import eu.kanade.tachiyomi.ui.library.SecretCategoryFilter
import tachiyomi.domain.category.model.Category

/**
 * What the storage page lists.
 *
 * @property categories the ones to pick from.
 * @property selected the picked one, null for all.
 * @property shown the titles of the picked category, each once.
 * @property leftOut the titles that no category to pick from has.
 */
internal data class StorageTitles<T>(
    val categories: List<Category>,
    val selected: Category?,
    val shown: List<T>,
    val leftOut: List<T>,
)

/**
 * @param rows a title has one for each of its categories.
 * @param hideHidden leaves the hidden categories out.
 * @param unlocked shows the secret categories too.
 */
@Suppress("LongParameterList")
internal fun <T> storageTitles(
    allCategories: List<Category>,
    rows: List<T>,
    selectedId: Long,
    hideHidden: Boolean,
    unlocked: Boolean,
    entryId: (T) -> Long,
    categoryId: (T) -> Long,
): StorageTitles<T> {
    val categories = allCategories.filter { !(hideHidden && it.hidden) && (unlocked || !it.secret) }
    val categoryIds = categories.mapTo(HashSet()) { it.id }
    val unlockedRows = if (unlocked) {
        rows
    } else {
        SecretCategoryFilter.withoutSecretEntries(allCategories, rows, entryId, categoryId)
    }
    val visibleRows = unlockedRows.filter { categoryId(it) in categoryIds }
    val visibleIds = visibleRows.mapTo(HashSet(), entryId)
    val selected = categories.find { it.id == selectedId }
    return StorageTitles(
        categories = categories,
        selected = selected,
        shown = visibleRows.filter { selected == null || categoryId(it) == selected.id }.distinctBy(entryId),
        leftOut = rows.filterNot { entryId(it) in visibleIds }.distinctBy(entryId),
    )
}
