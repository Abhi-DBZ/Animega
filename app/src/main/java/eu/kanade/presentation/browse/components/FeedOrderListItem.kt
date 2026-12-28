package eu.kanade.presentation.browse.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import eu.kanade.presentation.components.DraggableRow
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Delete
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import tachiyomi.domain.source.anime.model.FeedSavedSearch
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/** A feed in [FeedOrderList]. */
data class FeedOrderItem(
    val feed: FeedSavedSearch,
    val title: String,
    val subtitle: String? = null,
)

/**
 * The feeds as rows to drag into order.
 *
 * @param onChangeOrder called with all feeds once a row is let go, as every change loads the feeds again.
 */
@Composable
fun FeedOrderList(
    items: List<FeedOrderItem>,
    contentPadding: PaddingValues,
    onClickDelete: (FeedSavedSearch) -> Unit,
    onChangeOrder: (List<FeedSavedSearch>) -> Unit,
) {
    val lazyListState = rememberLazyListState()
    val itemsState = remember { items.toMutableStateList() }
    val reorderableState = rememberReorderableLazyListState(lazyListState, contentPadding) { from, to ->
        itemsState.add(to.index, itemsState.removeAt(from.index))
    }

    LaunchedEffect(items) {
        if (!reorderableState.isAnyItemDragging) {
            itemsState.clear()
            itemsState.addAll(items)
        }
    }

    LazyColumn(state = lazyListState, contentPadding = contentPadding) {
        itemsIndexed(items = itemsState, key = { _, item -> item.key }) { index, item ->
            ReorderableItem(reorderableState, item.key) {
                DraggableRow(
                    title = item.title,
                    subtitle = item.subtitle,
                    shape = groupedRowShape(isFirst = index == 0, isLast = index == itemsState.lastIndex),
                    modifier = Modifier.animateItem(),
                    onDragStopped = { onChangeOrder(itemsState.map { it.feed }) },
                ) {
                    IconButton(onClick = { onClickDelete(item.feed) }) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Delete,
                            contentDescription = stringResource(MR.strings.action_delete),
                        )
                    }
                }
            }
        }
    }
}

private val FeedOrderItem.key get() = "feed-${feed.id}"
