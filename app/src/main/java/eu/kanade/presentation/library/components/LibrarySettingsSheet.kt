package eu.kanade.presentation.library.components

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AdaptiveSheet
import kotlinx.coroutines.launch
import mihon.presentation.core.util.isTabletUi
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.TriState
import tachiyomi.core.common.preference.toggle
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

internal enum class LibrarySettingsPage(val titleRes: StringResource, val icon: ImageVector) {
    Filter(MR.strings.action_filter, Icons.Outlined.FilterList),
    Sort(MR.strings.action_sort, Icons.AutoMirrored.Outlined.Sort),
    Display(MR.strings.action_display, Icons.Outlined.GridView),
    Group(TLMR.strings.group, Icons.Outlined.Layers),
}

/** What the library shows and how. It has the same height on every page, and the pages scroll. */
@Composable
internal fun LibrarySettingsSheet(
    onDismissRequest: () -> Unit,
    onResetFilters: () -> Unit,
    content: @Composable ColumnScope.(LibrarySettingsPage) -> Unit,
) {
    val pages = LibrarySettingsPage.entries
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState { pages.size }
    val isLowScreen = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE && !isTabletUi()

    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        Column(modifier = Modifier.fillMaxHeight(if (isLowScreen) 0.95f else 0.65f)) {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
                    .align(Alignment.CenterHorizontally),
            )
            val page = pages[pagerState.currentPage]
            Row(
                modifier = Modifier
                    .height(56.dp)
                    .padding(start = 24.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(page.titleRes),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (page == LibrarySettingsPage.Filter) {
                    FilledTonalButton(onClick = onResetFilters) {
                        Text(text = stringResource(MR.strings.action_reset))
                    }
                }
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Top,
            ) { index ->
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    content(pages[index])
                }
            }
            PageBar(
                selected = page,
                onSelect = { scope.launch { pagerState.animateScrollToPage(it.ordinal) } },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            )
        }
    }
}

/** The pages of the sheet, at the bottom where the thumb reaches them. */
@Composable
private fun PageBar(
    selected: LibrarySettingsPage,
    onSelect: (LibrarySettingsPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(
            modifier = Modifier
                .padding(4.dp)
                .selectableGroup(),
        ) {
            LibrarySettingsPage.entries.forEach { page ->
                PageTab(page = page, isSelected = page == selected, onClick = { onSelect(page) })
            }
        }
    }
}

@Composable
private fun RowScope.PageTab(page: LibrarySettingsPage, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(if (isSelected) colors.primary else colors.surfaceContainerHighest)
    val content by animateColorAsState(if (isSelected) colors.onPrimary else colors.onSurfaceVariant)
    Row(
        modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .clip(CircleShape)
            .background(background)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = page.icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = content)
        Text(
            text = stringResource(page.titleRes),
            modifier = Modifier.weight(1f, fill = false),
            color = content,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 13.sp),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** A row of the sheet, in colour while it's in use. */
@Composable
private fun SettingsRow(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    icon: @Composable (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .fillMaxWidth(),
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        color = if (isActive) colors.secondaryContainer else colors.surfaceContainerHighest,
        contentColor = if (isActive) colors.onSecondaryContainer else colors.onSurface,
    ) {
        val contentAlpha = if (enabled) 1f else DISABLED_ALPHA
        CompositionLocalProvider(LocalContentColor provides LocalContentColor.current.copy(alpha = contentAlpha)) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icon?.invoke()
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                )
                trailing()
            }
        }
    }
}

/** Goes from any to only to without on every tap. */
@Composable
internal fun LibraryFilterRow(
    label: String,
    icon: ImageVector,
    state: TriState,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    SettingsRow(
        label = label,
        isActive = state != TriState.DISABLED,
        onClick = onClick,
        enabled = enabled,
        icon = { Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
    ) {
        val stateText = stringResource(
            when (state) {
                TriState.DISABLED -> TLMR.strings.filter_any
                TriState.ENABLED_IS -> TLMR.strings.filter_only
                TriState.ENABLED_NOT -> TLMR.strings.filter_without
            },
        )
        if (state == TriState.DISABLED) {
            Text(text = stateText, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        } else {
            val isOnly = state == TriState.ENABLED_IS
            Surface(
                shape = CircleShape,
                color = if (isOnly) colors.primary else colors.errorContainer,
                contentColor = if (isOnly) colors.onPrimary else colors.onErrorContainer,
            ) {
                Text(
                    text = stateText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** @param icon shows the direction while the library is sorted by it. */
@Composable
internal fun LibrarySortRow(label: String, icon: ImageVector?, onClick: () -> Unit) {
    SettingsRow(label = label, isActive = icon != null, onClick = onClick) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun LibraryGroupRow(label: String, icon: Painter, isSelected: Boolean, onClick: () -> Unit) {
    SettingsRow(
        label = label,
        isActive = isSelected,
        onClick = onClick,
        icon = { Icon(painter = icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
    ) {
        if (isSelected) {
            Icon(imageVector = Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

/** Tiles next to each other for something that has a few looks. */
@Composable
internal fun RowScope.LibraryModeTile(label: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        shape = MaterialTheme.shapes.large,
        color = if (isSelected) colors.primary else colors.surfaceContainerHighest,
        contentColor = if (isSelected) colors.onPrimary else colors.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Text(
                text = label,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
internal fun LibraryChips(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
internal fun LibraryToggleChip(label: String, pref: Preference<Boolean>) {
    val isOn by pref.collectAsState()
    FilterChip(
        selected = isOn,
        onClick = { pref.toggle() },
        label = { Text(text = label) },
        leadingIcon = if (isOn) {
            { Icon(imageVector = Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
        } else {
            null
        },
        shape = CircleShape,
    )
}
