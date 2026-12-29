package eu.kanade.presentation.entries.manga.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.RowSheet
import eu.kanade.presentation.components.RowText
import eu.kanade.presentation.components.SheetRow
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import tachiyomi.domain.items.chapter.model.PageBookmark
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Opens the list of pages that are bookmarked in the manga. */
@Composable
internal fun PageBookmarksRow(
    bookmarks: List<PageBookmark>,
    onOpen: (PageBookmark) -> Unit,
    onRemove: (PageBookmark) -> Unit,
) {
    var isListShown by rememberSaveable { mutableStateOf(false) }
    PreferenceCard(
        shape = groupedRowShape(isFirst = true, isLast = true),
        modifier = Modifier.padding(vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .clickable { isListShown = true }
                .heightIn(min = 54.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = Icons.Outlined.Bookmarks, contentDescription = null)
            RowText(
                title = stringResource(TLMR.strings.page_bookmarks),
                subtitle = null,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = bookmarks.size.toString(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (isListShown) {
        PageBookmarksSheet(
            bookmarks = bookmarks,
            onDismissRequest = { isListShown = false },
            onOpen = onOpen,
            onRemove = onRemove,
        )
    }
}

@Composable
private fun PageBookmarksSheet(
    bookmarks: List<PageBookmark>,
    onDismissRequest: () -> Unit,
    onOpen: (PageBookmark) -> Unit,
    onRemove: (PageBookmark) -> Unit,
) {
    RowSheet(title = stringResource(TLMR.strings.page_bookmarks), onDismissRequest = onDismissRequest) {
        bookmarks.forEachIndexed { index, bookmark ->
            SheetRow(
                title = bookmark.chapterName,
                shape = groupedRowShape(isFirst = index == 0, isLast = index == bookmarks.lastIndex),
                onClick = {
                    onDismissRequest()
                    onOpen(bookmark)
                },
                subtitle = stringResource(TLMR.strings.page_bookmark_position, bookmark.page + 1),
            ) {
                IconButton(onClick = { onRemove(bookmark) }) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkRemove,
                        contentDescription = stringResource(TLMR.strings.page_bookmark_remove),
                    )
                }
            }
        }
    }
}
