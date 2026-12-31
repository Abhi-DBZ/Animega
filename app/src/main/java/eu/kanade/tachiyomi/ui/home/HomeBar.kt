package eu.kanade.tachiyomi.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import eu.kanade.domain.ui.model.BarStyle
import eu.kanade.presentation.browse.components.FloatingBarElevation
import eu.kanade.presentation.browse.components.SourceActionBarHeight
import eu.kanade.presentation.components.BarTools
import eu.kanade.presentation.library.components.LibraryFilterButton
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Search
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

/**
 * The bar with the main tabs in the chosen [style], together with the [tools] of the open library. It floats over the
 * page.
 *
 * @param isFolded shrinks [BarStyle.FOLDING] to one row.
 */
@Composable
internal fun HomeBar(
    style: BarStyle,
    tabs: HomeBarTabs,
    tools: BarTools?,
    onSearch: () -> Unit,
    alwaysShowLabel: Boolean,
    modifier: Modifier = Modifier,
    isFolded: Boolean = false,
    onUnfold: () -> Unit = {},
    windowInsets: WindowInsets = NavigationBarDefaults.windowInsets,
) {
    val showsAllLabels = alwaysShowLabel && style.hasRoomForNames(tabs.routes.size)
    val floating = modifier
        .windowInsetsPadding(windowInsets)
        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
        .fillMaxWidth()
    when (style) {
        BarStyle.DEFAULT -> BelowTools(tools = tools, modifier = modifier) {
            BarSurface(shape = RectangleShape, color = NavigationBarDefaults.containerColor) {
                HomeBottomBar(
                    tabs = tabs,
                    alwaysShowLabel = alwaysShowLabel,
                    containerColor = Color.Transparent,
                    windowInsets = windowInsets,
                )
            }
        }

        BarStyle.SLIM -> BelowTools(tools = tools, modifier = modifier) {
            BarSurface(shape = RectangleShape, color = MaterialTheme.colorScheme.background) {
                Column {
                    HorizontalDivider()
                    TabRow(
                        tabs = tabs,
                        look = TabLook.LINE,
                        showsAllLabels = showsAllLabels,
                        modifier = Modifier
                            .windowInsetsPadding(windowInsets)
                            .height(58.dp),
                    )
                }
            }
        }

        BarStyle.FOLDING -> FoldingBar(
            isFolded = isFolded,
            onUnfold = onUnfold,
            tabs = tabs,
            tools = tools,
            showsAllLabels = showsAllLabels,
            modifier = floating,
        )

        BarStyle.ONE_PANEL -> PanelBar(
            tabs = tabs,
            tools = tools,
            showsAllLabels = showsAllLabels,
            modifier = floating,
        )

        BarStyle.ONE_ROW -> SingleRowBar(tabs = tabs, tools = tools, modifier = floating)

        BarStyle.PILL -> Row(modifier = floating, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BarSurface(shape = CircleShape, modifier = Modifier.weight(1f), elevation = FloatingBarElevation) {
                TabRow(
                    tabs = tabs,
                    look = if (tabs.routes.size > BarStyle.MAX_NAMED_TABS) TabLook.ICON else TabLook.ICON_AND_NAME,
                    showsAllLabels = false,
                    modifier = Modifier
                        .height(PillHeight)
                        .padding(5.dp),
                )
            }
            RoundSearchButton(onClick = onSearch, modifier = Modifier.size(PillHeight))
        }

        BarStyle.MIDDLE_SEARCH -> MiddleSearchBar(
            tabs = tabs,
            onSearch = onSearch,
            showsAllLabels = showsAllLabels,
            windowInsets = windowInsets,
            modifier = modifier,
        )

        BarStyle.SIDE_BUTTONS -> Column(
            modifier = floating,
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (tools != null) {
                LibraryFilterButton(hasActiveFilters = tools.hasActiveFilters, onClick = tools.onClickFilter)
                RoundSearchButton(onClick = tools.onSearch, modifier = Modifier.padding(bottom = 4.dp))
            }
            FloatingTabs(tabs = tabs, showsAllLabels = showsAllLabels)
        }
    }
}

/** The search, the menu and the filter float above the bar. */
@Composable
private fun BelowTools(
    tools: BarTools?,
    modifier: Modifier = Modifier,
    bar: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (tools != null) {
            Row(
                modifier = Modifier.padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BarSurface(shape = CircleShape, elevation = FloatingBarElevation) {
                    Row(
                        modifier = Modifier
                            .height(SourceActionBarHeight)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SearchButton(onClick = tools.onSearch)
                        tools.menu()
                    }
                }
                LibraryFilterButton(hasActiveFilters = tools.hasActiveFilters, onClick = tools.onClickFilter)
            }
        }
        bar()
    }
}

@Composable
private fun FoldingBar(
    isFolded: Boolean,
    onUnfold: () -> Unit,
    tabs: HomeBarTabs,
    tools: BarTools?,
    showsAllLabels: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = isFolded,
        modifier = modifier,
        transitionSpec = { (fadeIn() togetherWith fadeOut()).using(SizeTransform(clip = false)) },
        contentAlignment = Alignment.BottomCenter,
        label = "foldingBar",
    ) { folded ->
        if (folded) {
            FoldedRow(onUnfold = onUnfold, tabs = tabs, tools = tools)
        } else {
            BelowTools(tools = tools) { FloatingTabs(tabs = tabs, showsAllLabels = showsAllLabels) }
        }
    }
}

/** The open tab, the search and the filter. */
@Composable
private fun FoldedRow(onUnfold: () -> Unit, tabs: HomeBarTabs, tools: BarTools?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val openTab = tabs.routes.firstOrNull { it == tabs.open }
        if (openTab != null) {
            BarSurface(shape = CircleShape, elevation = FloatingBarElevation) {
                IconButton(onClick = onUnfold, modifier = Modifier.size(SourceActionBarHeight)) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.accent) {
                        NavigationIconItem(openTab, openTab.options(isSelected = true))
                    }
                }
            }
        }
        if (tools != null) {
            BarSurface(shape = CircleShape, modifier = Modifier.weight(1f), elevation = FloatingBarElevation) {
                Row(
                    modifier = Modifier
                        .height(SourceActionBarHeight)
                        .padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchHint(onClick = tools.onSearch, modifier = Modifier.weight(1f))
                    tools.menu()
                }
            }
            LibraryFilterButton(hasActiveFilters = tools.hasActiveFilters, onClick = tools.onClickFilter)
        }
    }
}

/** The tabs on their own, away from the edges. */
@Composable
private fun FloatingTabs(tabs: HomeBarTabs, showsAllLabels: Boolean) {
    BarSurface(shape = CircleShape, elevation = FloatingBarElevation) {
        TabRow(
            tabs = tabs,
            look = TabLook.FILLED,
            showsAllLabels = showsAllLabels,
            modifier = Modifier
                .height(64.dp)
                .padding(5.dp),
        )
    }
}

/** The tools share a panel with the tabs. */
@Composable
private fun PanelBar(
    tabs: HomeBarTabs,
    tools: BarTools?,
    showsAllLabels: Boolean,
    modifier: Modifier = Modifier,
) {
    BarSurface(shape = RoundedCornerShape(32.dp), modifier = modifier, elevation = FloatingBarElevation) {
        Column(modifier = Modifier.padding(5.dp)) {
            if (tools != null) {
                Row(
                    modifier = Modifier.padding(start = 2.dp, end = 2.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchHint(
                        onClick = tools.onSearch,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(fieldColor),
                    )
                    tools.menu()
                    LibraryFilterButton(
                        hasActiveFilters = tools.hasActiveFilters,
                        onClick = tools.onClickFilter,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
            TabRow(
                tabs = tabs,
                look = TabLook.FILLED,
                showsAllLabels = showsAllLabels,
                modifier = Modifier.height(54.dp),
            )
        }
    }
}

/** Everything next to each other, or the tools above the tabs if there are too many of those. */
@Composable
private fun SingleRowBar(tabs: HomeBarTabs, tools: BarTools?, modifier: Modifier = Modifier) {
    val hasOwnRow = tabs.routes.size > BarStyle.MAX_NAMED_TABS
    val buttons = @Composable {
        if (tools != null) {
            RoundSearchButton(onClick = tools.onSearch)
            LibraryFilterButton(hasActiveFilters = tools.hasActiveFilters, onClick = tools.onClickFilter)
        }
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hasOwnRow && tools != null) {
            Row(
                modifier = Modifier.align(Alignment.End),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                buttons()
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BarSurface(shape = CircleShape, modifier = Modifier.weight(1f), elevation = FloatingBarElevation) {
                TabRow(
                    tabs = tabs,
                    look = TabLook.ICON,
                    showsAllLabels = false,
                    modifier = Modifier
                        .height(SourceActionBarHeight)
                        .padding(4.dp),
                )
            }
            if (!hasOwnRow) buttons()
        }
    }
}

/** The search has a place of its own between the tabs, at their height. */
@Composable
private fun MiddleSearchBar(
    tabs: HomeBarTabs,
    onSearch: () -> Unit,
    showsAllLabels: Boolean,
    windowInsets: WindowInsets,
    modifier: Modifier = Modifier,
) {
    BarSurface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier,
        color = NavigationBarDefaults.containerColor,
    ) {
        Row(
            modifier = Modifier
                .windowInsetsPadding(windowInsets)
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 6.dp),
        ) {
            val middle = (tabs.routes.size + 1) / 2
            tabs.routes.forEachIndexed { index, tab ->
                if (index == middle) MiddleSearchButton(onClick = onSearch)
                BarTabItem(tab = tab, tabs = tabs, look = TabLook.PLAIN, showsAllLabels = showsAllLabels)
            }
        }
    }
}

/** As wide as a tab. The area behind the icon tells that it opens something instead of being one. */
@Composable
private fun RowScope.MiddleSearchButton(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .widthIn(max = 56.dp)
                .fillMaxWidth()
                .height(40.dp)
                .clip(CircleShape)
                .background(fieldColor)
                .indication(interactionSource, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            SearchIcon()
        }
    }
}

@Composable
private fun RoundSearchButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    BarSurface(shape = CircleShape, modifier = modifier, elevation = FloatingBarElevation) {
        IconButton(onClick = onClick, modifier = Modifier.size(SourceActionBarHeight)) { SearchIcon() }
    }
}

@Composable
private fun SearchButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) { SearchIcon() }
}

@Composable
private fun SearchIcon() {
    Icon(
        imageVector = MaterialSymbols.Rounded.Search,
        contentDescription = stringResource(MR.strings.action_search),
    )
}

/** Behind a search that is part of a bar. */
private val fieldColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.run {
        if (isBarOfGlass) onSurface.copy(alpha = GLASS_MARK_ALPHA) else surfaceContainerHighest
    }

/** Looks like a text field, which only opens in its place. */
@Composable
private fun SearchHint(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = MaterialSymbols.Rounded.Search, contentDescription = null)
        Text(
            text = stringResource(MR.strings.action_search),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** How a tab looks and how the open one is marked. */
private enum class TabLook {
    /** Colored icon and name. */
    PLAIN,

    /** Like [PLAIN], with a line at the top. */
    LINE,

    /** On a colored area. */
    FILLED,

    /** On a colored area, without a name. */
    ICON,

    /** On a colored area with the name next to the icon, the others without one. */
    ICON_AND_NAME,
    ;

    val isFilled get() = this == FILLED || this == ICON || this == ICON_AND_NAME
}

@Composable
private fun TabRow(
    tabs: HomeBarTabs,
    look: TabLook,
    showsAllLabels: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        tabs.routes.fastForEach { tab ->
            BarTabItem(tab = tab, tabs = tabs, look = look, showsAllLabels = showsAllLabels)
        }
    }
}

@Composable
private fun RowScope.BarTabItem(
    tab: TopLevelRoute,
    tabs: HomeBarTabs,
    look: TabLook,
    showsAllLabels: Boolean,
) {
    val isOpen = tabs.open == tab
    val options = tab.options(isOpen)
    val interactionSource = remember { MutableInteractionSource() }

    val colors = MaterialTheme.colorScheme
    val markColor = if (isBarOfGlass) colors.onSurface.copy(alpha = GLASS_MARK_ALPHA) else colors.primaryContainer
    val openColor = if (look.isFilled && !isBarOfGlass) colors.onPrimaryContainer else colors.accent
    val background by animateColorAsState(
        targetValue = if (isOpen && look.isFilled) markColor else markColor.copy(alpha = 0f),
        label = "tabBackground",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isOpen) openColor else colors.onSurfaceVariant,
        label = "tabContent",
    )
    val weight by animateFloatAsState(
        targetValue = if (isOpen && look == TabLook.ICON_AND_NAME) OPEN_TAB_WEIGHT else 1f,
        label = "tabWeight",
    )

    Box(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .clip(if (look.isFilled) CircleShape else RectangleShape)
            .background(background)
            .indication(interactionSource, ripple())
            .semantics { selected = isOpen }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onLongClick = {
                    if (!isOpen) tabs.onOpen(tab)
                    tabs.onReselect(tab)
                },
                onClick = { if (isOpen) tabs.onReselect(tab) else tabs.onOpen(tab) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isOpen && look == TabLook.LINE) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = 32.dp, height = 3.dp)
                    .background(colors.accent, RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)),
            )
        }
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            when (look) {
                TabLook.ICON -> NavigationIconItem(tab, options)

                TabLook.ICON_AND_NAME -> Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NavigationIconItem(tab, options)
                    AnimatedVisibility(
                        visible = isOpen,
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally(),
                    ) {
                        Text(
                            text = options.title,
                            modifier = Modifier.padding(start = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                else -> Column(
                    modifier = Modifier.padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    NavigationIconItem(tab, options)
                    if (isOpen || showsAllLabels) {
                        Text(
                            text = options.title,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private val PillHeight = 56.dp
private const val OPEN_TAB_WEIGHT = 2.5f
private const val GLASS_MARK_ALPHA = 0.14f
