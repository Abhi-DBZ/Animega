package eu.kanade.presentation.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Floats over the lists of a source and opens its filters.
 *
 * @param hasFilters false if the source has none and only saved searches are behind it.
 * @param activeCount how many filters are on, shown in a corner.
 */
@Composable
internal fun SourceFilterButton(
    hasFilters: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeCount: Int = 0,
) {
    if (activeCount == 0) {
        FilterButton(hasFilters = hasFilters, onClick = onClick, modifier = modifier)
        return
    }
    val activeText = stringResource(TLMR.strings.filters_on_count, activeCount)
    Box {
        FilterButton(
            hasFilters = hasFilters,
            onClick = onClick,
            modifier = modifier.semantics { stateDescription = activeText },
        )
        Badge(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clearAndSetSemantics {},
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
        ) {
            Text(text = activeCount.toString())
        }
    }
}

@Composable
private fun FilterButton(hasFilters: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(SourceActionBarHeight),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = FloatingBarElevation,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.FilterList,
                contentDescription = stringResource(
                    if (hasFilters) MR.strings.action_filter else TLMR.strings.saved_searches,
                ),
            )
        }
    }
}
