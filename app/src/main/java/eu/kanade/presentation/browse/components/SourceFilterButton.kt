package eu.kanade.presentation.browse.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.ExtendedFloatingActionButton
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Floats over the lists of a source and opens its filters.
 *
 * @param hasFilters false if the source has none and only saved searches are behind it.
 */
@Composable
internal fun SourceFilterButton(hasFilters: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        text = {
            Text(text = stringResource(if (hasFilters) MR.strings.action_filter else TLMR.strings.saved_searches))
        },
        icon = { Icon(imageVector = Icons.Outlined.FilterList, contentDescription = null) },
        onClick = onClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    )
}
