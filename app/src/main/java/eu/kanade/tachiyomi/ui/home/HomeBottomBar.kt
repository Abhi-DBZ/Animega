package eu.kanade.tachiyomi.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.navigation3.runtime.result.LocalResultEventBus
import mihon.core.navigation.Navigator
import tachiyomi.presentation.core.theme.accent

/** How much wider the open tab is than the others, to make room for its label. */
private const val OPEN_TAB_WEIGHT = 2.5f

/** How many tabs have room for their labels below their icons. */
private const val MAX_LABELED_TABS = 5

/**
 * A docked bar for the [tabs].
 */
@Composable
internal fun HomeBottomBar(
    tabs: List<TopLevelRoute>,
    tabNavigator: Navigator,
    alwaysShowLabel: Boolean,
) {
    if (tabs.size > MAX_LABELED_TABS) {
        CompactBottomBar(tabs = tabs, tabNavigator = tabNavigator)
        return
    }
    NavigationBar {
        tabs.fastForEach { tab ->
            LabeledBottomBarItem(tab = tab, tabNavigator = tabNavigator, alwaysShowLabel = alwaysShowLabel)
        }
    }
}

@Composable
private fun RowScope.LabeledBottomBarItem(
    tab: TopLevelRoute,
    tabNavigator: Navigator,
    alwaysShowLabel: Boolean,
) {
    val resultEventBus = LocalResultEventBus.current
    val selected = tabNavigator.current == tab
    val options = tab.options(selected)
    NavigationBarItem(
        selected = selected,
        onClick = {
            if (selected) {
                resultEventBus.sendResult(resultKey = tab.reselectEventKey, result = Unit)
            } else {
                tabNavigator.replaceAll(tab)
            }
        },
        icon = { NavigationIconItem(tab, options) },
        label = {
            Text(
                text = options.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        alwaysShowLabel = alwaysShowLabel,
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
            selectedTextColor = MaterialTheme.colorScheme.accent,
            indicatorColor = MaterialTheme.colorScheme.primary,
        ),
    )
}

/**
 * Has room for every tab: only the open one shows its label, beside its icon.
 */
@Composable
private fun CompactBottomBar(
    tabs: List<TopLevelRoute>,
    tabNavigator: Navigator,
) {
    Surface(color = NavigationBarDefaults.containerColor) {
        Row(
            modifier = Modifier
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 6.dp)
                .selectableGroup(),
        ) {
            tabs.fastForEach { HomeBottomBarItem(tab = it, tabNavigator = tabNavigator) }
        }
    }
}

@Composable
private fun RowScope.HomeBottomBarItem(
    tab: TopLevelRoute,
    tabNavigator: Navigator,
) {
    val resultEventBus = LocalResultEventBus.current
    val isOpen = tabNavigator.current == tab
    val options = tab.options(isOpen)
    val interactionSource = remember { MutableInteractionSource() }

    val colors = MaterialTheme.colorScheme
    val weight by animateFloatAsState(targetValue = if (isOpen) OPEN_TAB_WEIGHT else 1f, label = "tabWeight")
    val pillColor by animateColorAsState(
        targetValue = if (isOpen) colors.primary else colors.primary.copy(alpha = 0f),
        label = "tabPill",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isOpen) colors.onPrimary else colors.onSurfaceVariant,
        label = "tabContent",
    )

    fun reselect() = resultEventBus.sendResult(resultKey = tab.reselectEventKey, result = Unit)

    Box(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .semantics { selected = isOpen }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onLongClick = {
                    if (!isOpen) tabNavigator.replaceAll(tab)
                    reselect()
                },
                onClick = { if (isOpen) reselect() else tabNavigator.replaceAll(tab) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(40.dp)
                .clip(CircleShape)
                .background(pillColor)
                .indication(interactionSource, ripple())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                NavigationIconItem(tab, options)
                AnimatedVisibility(
                    visible = isOpen,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally(),
                ) {
                    Text(
                        text = options.title,
                        modifier = Modifier.padding(start = 6.dp, end = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
