package eu.kanade.presentation.browse.anime

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.runtime.Composable
import eu.kanade.presentation.browse.components.FeedOrderItem
import eu.kanade.presentation.browse.components.FeedOrderList
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.tachiyomi.ui.browse.anime.source.feed.SourceFeedState
import kotlinx.collections.immutable.persistentListOf
import tachiyomi.domain.source.anime.model.FeedSavedSearch
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.plus

@Composable
fun SourceFeedOrderScreen(
    state: SourceFeedState,
    onClickDelete: (FeedSavedSearch) -> Unit,
    onChangeOrder: (List<FeedSavedSearch>) -> Unit,
    onClickSortAlphabetically: () -> Unit,
    navigateUp: (() -> Unit)? = null,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                titleContent = {
                    AppBarTitle(stringResource(TLMR.strings.action_sort_feed))
                },
                navigateUp = navigateUp,
                actions = {
                    AppBarActions(
                        persistentListOf(
                            AppBar.Action(
                                title = stringResource(MR.strings.action_sort),
                                icon = Icons.Outlined.SortByAlpha,
                                onClick = onClickSortAlphabetically,
                            ),
                        ),
                    )
                },
                isActionMode = false,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        val feeds = state.items.filterIsInstance<SourceFeedUI.SourceSavedSearch>()
        when {
            state.isLoading -> LoadingScreen()

            feeds.isEmpty() -> EmptyScreen(
                stringRes = MR.strings.empty_screen,
            )

            else -> FeedOrderList(
                items = feeds.map { FeedOrderItem(it.feed, it.title) },
                contentPadding = paddingValues + topSmallPaddingValues,
                onClickDelete = onClickDelete,
                onChangeOrder = onChangeOrder,
            )
        }
    }
}
