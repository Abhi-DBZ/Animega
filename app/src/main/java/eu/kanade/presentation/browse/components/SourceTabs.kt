package eu.kanade.presentation.browse.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.fadeTrailingEdge
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull

/** One of the lists a source has, like the popular titles. */
internal data class SourceTab(val key: String, val title: String, val icon: ImageVector? = null)

/**
 * The lists of a source in a floating bar, the shown one filled with the primary colour. Two of them share the width,
 * more can be scrolled.
 *
 * @param selectedIndex the shown list, or -1 for the results of a search.
 */
@Composable
internal fun SourceTabRow(
    tabs: List<SourceTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val shareWidth = tabs.size == 2
    FloatingBar(modifier = modifier) {
        Row(
            modifier = Modifier
                .then(
                    if (shareWidth) {
                        Modifier.fillMaxWidth()
                    } else {
                        Modifier
                            .fadeTrailingEdge(visible = scrollState.canScrollForward)
                            .horizontalScroll(scrollState)
                    },
                )
                .padding(4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEachIndexed { index, tab ->
                SourceTabButton(
                    tab = tab,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    modifier = if (shareWidth) Modifier.weight(1f) else Modifier,
                )
            }
        }
    }
}

@Composable
private fun SourceTabButton(
    tab: SourceTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(if (selected) colors.primary else colors.primary.copy(alpha = 0f))
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant)
    // It can be off screen when its list is opened from elsewhere or swiped to
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) {
        if (selected) requester.bringIntoView()
    }
    Row(
        modifier = modifier
            .bringIntoViewRequester(requester)
            .height(40.dp)
            .clip(CircleShape)
            .background(background)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tab.icon != null) {
            Icon(imageVector = tab.icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = content)
        }
        Text(
            text = tab.title,
            color = content,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The lists of a source side by side, to swipe between them.
 *
 * @param selectedIndex the list that should be shown.
 * @param onSwipe called with the list that was swiped to.
 */
@Composable
internal fun SourceTabPager(
    state: PagerState,
    tabs: List<SourceTab>,
    selectedIndex: Int,
    onSwipe: (Int) -> Unit,
    content: @Composable (Int) -> Unit,
) {
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    LaunchedEffect(state, selectedIndex) {
        if (state.currentPage != selectedIndex) state.animateScrollToPage(selectedIndex)
    }
    LaunchedEffect(state) {
        snapshotFlow { state.currentPage.takeUnless { state.isScrollInProgress } }
            .filterNotNull()
            // The first one is where it starts, which nobody swiped to
            .drop(1)
            .collect { page -> if (page != currentSelectedIndex) currentOnSwipe(page) }
    }
    HorizontalPager(
        state = state,
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.Top,
        key = { tabs.getOrNull(it)?.key ?: it },
    ) { page ->
        if (page in tabs.indices) content(page)
    }
}
