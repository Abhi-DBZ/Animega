package eu.kanade.presentation.browse

import androidx.compose.runtime.Composable
import eu.kanade.presentation.browse.components.FeedOrderItem
import eu.kanade.presentation.browse.components.FeedOrderList
import eu.kanade.tachiyomi.ui.browse.feed.FeedScreenState
import tachiyomi.domain.source.anime.model.FeedSavedSearch
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun FeedOrderScreen(
    state: FeedScreenState,
    onClickDelete: (FeedSavedSearch) -> Unit,
    onChangeOrder: (List<FeedSavedSearch>) -> Unit,
) {
    when {
        state.isLoading -> LoadingScreen()

        state.isEmpty -> EmptyScreen(
            stringRes = MR.strings.empty_screen,
        )

        else -> FeedOrderList(
            items = state.items.orEmpty().map { FeedOrderItem(it.feed, it.title, it.subtitle) },
            contentPadding = topSmallPaddingValues,
            onClickDelete = onClickDelete,
            onChangeOrder = onChangeOrder,
        )
    }
}
