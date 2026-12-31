package eu.kanade.presentation.browse.components

import eu.kanade.tachiyomi.animesource.model.AnimeFilter
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList

/**
 * How many filters differ from [defaults], the ones of the source before the user changed anything. The order
 * isn't counted, as it leaves nothing out.
 */
internal fun AnimeFilterList.activeCount(defaults: AnimeFilterList): Int = countActive(this, defaults)

/** Same as for the filters of an anime source. */
internal fun FilterList.activeCount(defaults: FilterList): Int = countActive(this, defaults)

private fun countActive(filters: List<*>, defaults: List<*>): Int =
    filters.withIndex().sumOf { (index, filter) -> countActive(filter, defaults.getOrNull(index)) }

private fun countActive(filter: Any?, default: Any?): Int = when (filter) {
    is AnimeFilter.Group<*> -> countActive(filter.state, (default as? AnimeFilter.Group<*>)?.state.orEmpty())

    is Filter.Group<*> -> countActive(filter.state, (default as? Filter.Group<*>)?.state.orEmpty())

    is AnimeFilter.AutoComplete -> filter.state.size

    is AnimeFilter.Select<*>, is AnimeFilter.Text, is AnimeFilter.CheckBox, is AnimeFilter.TriState ->
        isChanged((filter as AnimeFilter<*>).state, (default as? AnimeFilter<*>)?.state)

    is Filter.Select<*>, is Filter.Text, is Filter.CheckBox, is Filter.TriState ->
        isChanged((filter as Filter<*>).state, (default as? Filter<*>)?.state)

    else -> 0
}

private fun isChanged(state: Any?, default: Any?): Int = if (state == (default ?: emptyStateLike(state))) 0 else 1

private fun emptyStateLike(state: Any?): Any? = when (state) {
    is Int -> 0
    is Boolean -> false
    is String -> ""
    else -> null
}
