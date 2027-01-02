package eu.kanade.presentation.more.storage

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.widget.PrefsHorizontalPadding
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.tachiyomi.util.toSize
import mihon.presentation.core.util.isTabletUi
import tachiyomi.domain.category.model.Category
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.plus
import kotlin.random.Random

@Composable
fun StorageScreenContent(
    state: StorageScreenState,
    isManga: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    onCategorySelected: (Category) -> Unit,
    onDelete: (Long) -> Unit,
) {
    when (state) {
        is StorageScreenState.Loading -> {
            LoadingScreen(modifier)
        }

        is StorageScreenState.Success -> {
            val hasNothing = state.items.isEmpty() && !state.isLoading
            if (hasNothing && state.selectedCategory.id == ALL_CATEGORIES_ID) {
                NothingDownloaded(leftOutSize = state.leftOutSize, modifier = modifier.padding(contentPadding))
            } else if (isTabletUi()) {
                Row(modifier = modifier.padding(contentPadding)) {
                    StorageHeader(
                        state = state,
                        onCategorySelected = onCategorySelected,
                        modifier = Modifier.weight(2f),
                    )
                    StorageList(
                        state = state,
                        isManga = isManga,
                        onDelete = onDelete,
                        contentPadding = PaddingValues(top = 8.dp),
                        modifier = Modifier.weight(3f),
                    )
                }
            } else {
                StorageList(
                    state = state,
                    isManga = isManga,
                    onDelete = onDelete,
                    contentPadding = contentPadding,
                    modifier = modifier,
                    header = { StorageHeader(state = state, onCategorySelected = onCategorySelected) },
                )
            }
        }
    }
}

@Composable
private fun StorageHeader(
    state: StorageScreenState.Success,
    onCategorySelected: (Category) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        StorageOverview(items = state.items, leftOutSize = state.leftOutSize)
        SelectStorageCategory(
            selectedCategory = state.selectedCategory,
            categories = state.categories,
            onCategorySelected = onCategorySelected,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        if (state.leftOutSize > 0L) {
            StorageNote(text = stringResource(TLMR.strings.storage_hidden_more, state.leftOutSize.toSize()))
        }
    }
}

@Composable
private fun StorageNote(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .padding(horizontal = PrefsHorizontalPadding + 4.dp)
            .padding(bottom = 12.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NothingDownloaded(leftOutSize: Long, modifier: Modifier = Modifier) {
    val freeBytes = rememberFreeBytes(leftOutSize)
    EmptyScreen(
        message = listOfNotNull(
            stringResource(TLMR.strings.storage_empty_message),
            leftOutSize.takeIf { it > 0L }?.let { stringResource(TLMR.strings.storage_hidden_more, it.toSize()) },
            freeBytes?.let { stringResource(TLMR.strings.downloads_free, it.toSize()) },
        ).joinToString("\n\n"),
        modifier = modifier,
        icon = Icons.Outlined.Download,
        heading = TLMR.strings.storage_empty_title,
    )
}

@Composable
private fun StorageList(
    state: StorageScreenState.Success,
    isManga: Boolean,
    onDelete: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    header: @Composable (() -> Unit)? = null,
) {
    val largestSize = remember(state.items) { state.items.maxOfOrNull { it.size } ?: 0L }
    LazyColumn(modifier = modifier, contentPadding = contentPadding + PaddingValues(bottom = 16.dp)) {
        if (header != null) item { header() }
        if (state.items.isEmpty() && !state.isLoading) {
            item { StorageNote(text = stringResource(TLMR.strings.storage_empty_title)) }
        }
        itemsIndexed(items = state.items, key = { _, item -> item.id }) { index, item ->
            StorageItem(
                item = item,
                isManga = isManga,
                largestSize = largestSize,
                shape = groupedRowShape(isFirst = index == 0, isLast = index == state.items.lastIndex),
                onDelete = onDelete,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StorageScreenContentPreview() {
    val random = remember { Random(0) }
    val categories = remember {
        List(10) {
            Category(
                id = it.toLong(),
                name = "Category $it",
                0L,
                0L,
                false,
            )
        }
    }
    StorageScreenContent(
        state = StorageScreenState.Success(
            items = List(20) { index ->
                StorageItem(
                    id = index.toLong(),
                    title = "Title $index",
                    size = index * 10000000L,
                    thumbnail = null,
                    entriesCount = 100 * index,
                    color = Color(
                        random.nextInt(255),
                        random.nextInt(255),
                        random.nextInt(255),
                    ),
                )
            },
            categories = categories,
            selectedCategory = categories[0],
        ),
        isManga = true,
        contentPadding = PaddingValues(0.dp),
        onCategorySelected = {},
        onDelete = {},
    )
}

@Preview(showBackground = true, device = Devices.DESKTOP)
@Composable
private fun StorageTabletUiScreenContentPreview() {
    val random = remember { Random(0) }
    val categories = remember {
        List(10) {
            Category(
                id = it.toLong(),
                name = "Category $it",
                0L,
                0L,
                false,
            )
        }
    }
    StorageScreenContent(
        state = StorageScreenState.Success(
            items = List(20) { index ->
                StorageItem(
                    id = index.toLong(),
                    title = "Title $index",
                    size = index * 10000000L,
                    thumbnail = null,
                    entriesCount = 100 * index,
                    color = Color(
                        random.nextInt(255),
                        random.nextInt(255),
                        random.nextInt(255),
                    ),
                )
            },
            categories = categories,
            selectedCategory = categories[0],
        ),
        isManga = true,
        contentPadding = PaddingValues(0.dp),
        onCategorySelected = {},
        onDelete = {},
    )
}
