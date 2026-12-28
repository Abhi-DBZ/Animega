package eu.kanade.presentation.browse.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.UpIcon
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/** Hides the tabs of a source while its list is scrolled down and shows them again on the way up. */
@Stable
internal class SourceTabsVisibility(private val threshold: Float) : NestedScrollConnection {

    var isVisible by mutableStateOf(true)
        private set

    // How far it was scrolled in the same direction
    private var distance = 0f

    fun show() {
        isVisible = true
        distance = 0f
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        // Pulling down counts at the start of the list too, where nothing is left to scroll
        val delta = if (consumed.y == 0f) available.y.coerceAtLeast(0f) else consumed.y
        if (delta != 0f) {
            distance = if (delta > 0f == distance > 0f) distance + delta else delta
            if (distance > threshold) isVisible = true
            if (distance < -threshold) isVisible = false
        }
        return Offset.Zero
    }
}

/** @param shownList a different one starts with its tabs visible. */
@Composable
internal fun rememberSourceTabsVisibility(shownList: Any?): SourceTabsVisibility {
    val threshold = with(LocalDensity.current) { 24.dp.toPx() }
    val visibility = remember(threshold) { SourceTabsVisibility(threshold) }
    LaunchedEffect(visibility, shownList) { visibility.show() }
    return visibility
}

/**
 * The name and the lists of a source, floating over its titles.
 *
 * @param searchQuery the text field for it takes the place of the name, unless it's null.
 * @param selectedTab the shown list, or -1 for the results of a search.
 */
@Composable
internal fun SourceTopBar(
    title: String?,
    navigateUp: () -> Unit,
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    onSearch: (String) -> Unit,
    tabs: List<SourceTab>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    areTabsVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background
    Column(
        modifier = modifier
            .fillMaxWidth()
            // Keeps the status bar readable
            .background(Brush.verticalGradient(listOf(background.copy(alpha = 0.9f), background.copy(alpha = 0f))))
            .windowInsetsPadding(TopAppBarDefaults.windowInsets),
    ) {
        if (searchQuery == null) {
            SourceTitle(title = title, navigateUp = navigateUp)
        } else {
            FloatingBar(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                SearchToolbar(
                    searchQuery = searchQuery,
                    onChangeSearchQuery = onSearchQueryChange,
                    onSearch = onSearch,
                    onClickCloseSearch = navigateUp,
                    backgroundColor = Color.Transparent,
                    expandedHeight = TitleHeight,
                )
            }
        }
        // A single list needs no tab, except to go back to it from the results of a search
        if (tabs.size > 1 || selectedTab < 0) {
            // Keeps its height without the tabs, as the titles would jump otherwise
            Box(modifier = Modifier.height(TabsHeight)) {
                SlidingTabs(isVisible = areTabsVisible) {
                    SourceTabRow(
                        tabs = tabs,
                        selectedIndex = selectedTab,
                        onSelect = onSelectTab,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SlidingTabs(isVisible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
    ) {
        content()
    }
}

@Composable
private fun SourceTitle(title: String?, navigateUp: () -> Unit) {
    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FloatingBar {
            IconButton(onClick = navigateUp, modifier = Modifier.size(TitleHeight)) { UpIcon() }
        }
        FloatingBar(modifier = Modifier.weight(1f, fill = false)) {
            Box(
                modifier = Modifier
                    .height(TitleHeight)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                ProvideTextStyle(MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) {
                    AppBarTitle(title)
                }
            }
        }
    }
}

/**
 * The search and the other actions of a source, floating at the bottom where the thumb reaches them.
 *
 * @param onSearchClick null while the search is open.
 * @param filterButton shown next to them.
 */
@Composable
internal fun SourceActionBar(
    onSearchClick: (() -> Unit)?,
    filterButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FloatingBar {
            Row(
                modifier = Modifier
                    .height(SourceActionBarHeight)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onSearchClick != null) {
                    IconButton(onClick = onSearchClick) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Search,
                            contentDescription = stringResource(MR.strings.action_search),
                        )
                    }
                }
                actions()
            }
        }
        filterButton()
    }
}

@Composable
internal fun FloatingBar(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val color = MaterialTheme.colorScheme.surfaceContainerHigh
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color,
        contentColor = contentColorFor(color),
        shadowElevation = FloatingBarElevation,
        content = content,
    )
}

internal val SourceActionBarHeight = 52.dp
internal val FloatingBarElevation = 4.dp
private val TitleHeight = 48.dp
private val TabsHeight = 56.dp
