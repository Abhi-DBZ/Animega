package eu.kanade.presentation.browse

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction

/**
 * Tells why a search in several sources shows nothing: none was asked, some didn't answer, or there is nothing.
 *
 * @param total how many sources were asked.
 * @param failed how many of them didn't answer.
 * @param onSearchAll asks the sources that aren't pinned too, null if they were asked already.
 * @param onShowFailed shows the sources without a result as well.
 */
@Composable
internal fun GlobalSearchEmptyScreen(
    total: Int,
    failed: Int,
    onSearchAll: (() -> Unit)?,
    onRetry: () -> Unit,
    onShowFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val searchAll = onSearchAll?.let {
        EmptyScreenAction(
            stringRes = TLMR.strings.browse_search_sources,
            icon = Icons.Outlined.Search,
            onClick = it,
        )
    }
    if (failed == 0) {
        EmptyScreen(
            stringRes = when {
                total > 0 -> MR.strings.no_results_found
                onSearchAll != null -> TLMR.strings.search_no_pinned
                else -> TLMR.strings.search_no_sources
            },
            modifier = modifier,
            actions = listOfNotNull(searchAll),
            icon = Icons.Outlined.SearchOff,
        )
        return
    }
    EmptyScreen(
        message = stringResource(TLMR.strings.search_some_failed, failed, total),
        modifier = modifier,
        actions = listOfNotNull(
            EmptyScreenAction(
                stringRes = MR.strings.action_retry,
                icon = Icons.Outlined.Refresh,
                onClick = onRetry,
            ),
            EmptyScreenAction(
                stringRes = TLMR.strings.search_show_failed,
                icon = Icons.Outlined.Visibility,
                onClick = onShowFailed,
            ),
            searchAll,
        ),
        icon = Icons.Outlined.CloudOff,
        heading = if (failed == total) TLMR.strings.search_none_answered else MR.strings.no_results_found,
    )
}
