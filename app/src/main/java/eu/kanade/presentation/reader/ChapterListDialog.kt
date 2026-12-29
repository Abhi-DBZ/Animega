package eu.kanade.presentation.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.components.SheetRow
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** The chapters in the order they are read, opened at the [currentChapter]. */
@Composable
fun ChapterListDialog(
    onDismissRequest: () -> Unit,
    chapters: List<ReaderChapter>,
    currentChapter: ReaderChapter?,
    onClickChapter: (ReaderChapter) -> Unit,
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (chapters.indexOf(currentChapter) - CHAPTERS_ABOVE_CURRENT).coerceAtLeast(0),
    )
    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Column {
            Text(
                text = stringResource(MR.strings.chapters),
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 12.dp),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
            )
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = MaterialTheme.padding.medium),
            ) {
                itemsIndexed(chapters) { index, item ->
                    val isCurrent = item == currentChapter
                    SheetRow(
                        title = item.chapter.name,
                        subtitle = item.chapter.scanlator?.takeIf { it.isNotBlank() },
                        shape = groupedRowShape(isFirst = index == 0, isLast = index == chapters.lastIndex),
                        onClick = { onClickChapter(item) },
                        modifier = Modifier.alpha(if (item.chapter.read && !isCurrent) READ_ALPHA else 1f),
                        isSelected = isCurrent,
                        role = Role.RadioButton,
                    )
                }
            }
        }
    }
}

private const val CHAPTERS_ABOVE_CURRENT = 2
private const val READ_ALPHA = 0.6f
