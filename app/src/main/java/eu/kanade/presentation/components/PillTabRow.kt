package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * Pill-shaped tabs in a row that scrolls when they don't fit, and follows the selected one.
 *
 * @param tab draws the label of the tab with the given index.
 */
@Composable
fun PillTabRow(
    tabCount: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tab: @Composable (Int) -> Unit,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 1).coerceAtLeast(0))
    // Leaves a bit of the previous tab in sight, as a hint that there is one
    val peek = with(LocalDensity.current) { 48.dp.roundToPx() }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) listState.animateScrollToItem(selectedIndex, -peek)
    }
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(tabCount) { index ->
            PillTab(selected = index == selectedIndex, onClick = { onSelect(index) }) { tab(index) }
        }
    }
}

@Composable
private fun PillTab(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(if (selected) colors.primary else colors.surfaceContainerHighest)
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant)

    CompositionLocalProvider(
        LocalContentColor provides content,
        LocalTextStyle provides MaterialTheme.typography.labelLarge,
    ) {
        Box(
            modifier = Modifier
                .height(40.dp)
                .clip(CircleShape)
                .background(background)
                .selectable(selected = selected, role = Role.Tab, onClick = onClick)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            label()
        }
    }
}
