package eu.kanade.presentation.library.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.components.PillTabRow
import tachiyomi.domain.category.model.Category
import tachiyomi.presentation.core.components.material.TabText

@Composable
internal fun LibraryTabs(
    categories: List<Category>,
    pagerState: PagerState,
    getNumberOfItemsForCategory: (Category) -> Int?,
    onTabItemClick: (Int) -> Unit,
) {
    val currentPageIndex = pagerState.currentPage.coerceAtMost(categories.lastIndex)
    PillTabRow(
        tabCount = categories.size,
        selectedIndex = currentPageIndex,
        onSelect = onTabItemClick,
    ) { index ->
        val category = categories[index]
        TabText(
            text = category.visualName,
            badgeCount = getNumberOfItemsForCategory(category),
        )
    }
}
