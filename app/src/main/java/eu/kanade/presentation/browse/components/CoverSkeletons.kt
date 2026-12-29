package eu.kanade.presentation.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.home.SkeletonBox
import eu.kanade.presentation.library.components.CommonEntryItemDefaults
import eu.kanade.presentation.library.components.GridItemPadding
import eu.kanade.presentation.library.components.ListCoverShape
import eu.kanade.presentation.library.components.LocalCoverCorner
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.util.plus

/** The outlines of the titles of a source while its first page is loading. */
@Composable
internal fun SourceSkeleton(displayMode: LibraryDisplayMode, columns: GridCells, contentPadding: PaddingValues) {
    if (displayMode == LibraryDisplayMode.List) {
        LazyColumn(
            contentPadding = contentPadding + PaddingValues(vertical = 8.dp),
            userScrollEnabled = false,
        ) {
            items(SKELETON_ROWS) { ListItemSkeleton() }
        }
        return
    }
    val hasTitles = displayMode != LibraryDisplayMode.CompactGrid && displayMode != LibraryDisplayMode.CoverOnlyGrid
    LazyVerticalGrid(
        columns = columns,
        contentPadding = contentPadding + PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(CommonEntryItemDefaults.GridVerticalSpacer),
        horizontalArrangement = Arrangement.spacedBy(CommonEntryItemDefaults.GridHorizontalSpacer),
        userScrollEnabled = false,
    ) {
        items(SKELETON_COVERS) { CoverSkeleton(hasTitle = hasTitles) }
    }
}

/** The outlines of a row of search results, as large as the row that takes their place. */
@Composable
internal fun CoverRowSkeleton() {
    LazyRow(
        contentPadding = PaddingValues(MaterialTheme.padding.small),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        userScrollEnabled = false,
    ) {
        items(SKELETON_ROW_COVERS) { CoverSkeleton(hasTitle = true, modifier = Modifier.width(120.dp)) }
    }
}

@Composable
private fun CoverSkeleton(hasTitle: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(GridItemPadding)) {
        SkeletonBox(
            shape = RoundedCornerShape(LocalCoverCorner.current),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ItemCover.Book.ratio),
        )
        if (hasTitle) {
            Column(
                modifier = Modifier
                    .height(48.dp)
                    .padding(horizontal = 6.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                SkeletonBox(shape = CircleShape, modifier = Modifier.fillMaxWidth(0.9f).height(11.dp))
                SkeletonBox(shape = CircleShape, modifier = Modifier.fillMaxWidth(0.55f).height(11.dp))
            }
        }
    }
}

@Composable
private fun ListItemSkeleton() {
    Row(
        modifier = Modifier
            .height(76.dp)
            .padding(horizontal = 16.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBox(
            shape = ListCoverShape,
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(ItemCover.Book.ratio, matchHeightConstraintsFirst = true),
        )
        SkeletonBox(shape = CircleShape, modifier = Modifier.size(width = 180.dp, height = 14.dp))
    }
}

// Enough to fill a large screen
private const val SKELETON_ROWS = 16
private const val SKELETON_COVERS = 40
private const val SKELETON_ROW_COVERS = 10
