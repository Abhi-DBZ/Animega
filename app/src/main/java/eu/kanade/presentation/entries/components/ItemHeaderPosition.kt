package eu.kanade.presentation.entries.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import eu.kanade.presentation.entries.EntryScreenItem

/**
 * Whether the heading of the episodes, with its button for the filter, is scrolled away.
 *
 * @param toolbarHeight how much of the list the toolbar covers, in pixels.
 */
@Composable
internal fun rememberIsItemHeaderGone(state: LazyGridState, toolbarHeight: () -> Int): State<Boolean> {
    return remember(state) {
        derivedStateOf {
            val layout = state.layoutInfo
            val items = layout.visibleItemsInfo
            isItemHeaderGone(
                firstKey = items.firstOrNull()?.key,
                headerBottom = items.firstOrNull { it.key == EntryScreenItem.ITEM_HEADER }
                    ?.let { it.offset.y + it.size.height - layout.viewportStartOffset },
                toolbarHeight = toolbarHeight(),
            )
        }
    }
}

/** The same for the chapters. */
@Composable
internal fun rememberIsItemHeaderGone(state: LazyListState, toolbarHeight: () -> Int): State<Boolean> {
    return remember(state) {
        derivedStateOf {
            val layout = state.layoutInfo
            val items = layout.visibleItemsInfo
            isItemHeaderGone(
                firstKey = items.firstOrNull()?.key,
                headerBottom = items.firstOrNull { it.key == EntryScreenItem.ITEM_HEADER }
                    ?.let { it.offset + it.size - layout.viewportStartOffset },
                toolbarHeight = toolbarHeight(),
            )
        }
    }
}

/**
 * @param firstKey of the first item on the screen, null while there is none.
 * @param headerBottom where the heading ends, from the top of the screen. Null if it isn't on the screen.
 */
internal fun isItemHeaderGone(firstKey: Any?, headerBottom: Int?, toolbarHeight: Int): Boolean = when {
    headerBottom != null -> headerBottom <= toolbarHeight
    firstKey == null -> false
    else -> !isAboveItemHeader(firstKey)
}

private fun isAboveItemHeader(key: Any): Boolean = when (key) {
    EntryScreenItem.INFO_BOX,
    EntryScreenItem.ACTION_ROW,
    EntryScreenItem.DESCRIPTION_WITH_TAG,
    EntryScreenItem.PAGE_BOOKMARKS,
    EntryScreenItem.RELATED_ANIMES,
    EntryScreenItem.RELATED_MANGAS,
    CAST_ROW_KEY,
    -> true

    else -> key is String && key.startsWith(RELATED_DIVIDER_KEY)
}

internal const val CAST_ROW_KEY = "cast_row"
internal const val RELATED_DIVIDER_KEY = "divider_related"
