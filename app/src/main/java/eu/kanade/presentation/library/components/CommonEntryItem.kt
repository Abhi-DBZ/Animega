package eu.kanade.presentation.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.components.coverDeparture
import eu.kanade.presentation.components.departingCover
import eu.kanade.presentation.components.libraryCoverTitle
import eu.kanade.presentation.entries.components.ItemCover
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.roundedfilled.PlayArrow
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.entries.manga.model.MangaCover
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.BadgeGroup
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.selectedBackground
import tachiyomi.domain.entries.EntryCover as EntryCoverModel

object CommonEntryItemDefaults {
    val GridHorizontalSpacer = 4.dp
    val GridVerticalSpacer = 4.dp

    @Suppress("ConstPropertyName")
    const val BrowseFavoriteCoverAlpha = 0.34f
}

private val ContinueViewingButtonSizeSmall = 28.dp
private val ContinueViewingButtonSizeLarge = 32.dp

private val ContinueViewingButtonIconSizeSmall = 16.dp
private val ContinueViewingButtonIconSizeLarge = 20.dp

private val ContinueViewingButtonGridPadding = 6.dp
private val ContinueViewingButtonListSpacing = 8.dp

private const val GRID_SELECTED_COVER_ALPHA = 0.76f

/** The corners of covers in a grid, and of the box around them that shows the selection. */
internal val GridCoverCorner = 14.dp
internal val GridItemPadding = 4.dp
internal val ListCoverShape = RoundedCornerShape(10.dp)
internal val CoverBadgeShape = RoundedCornerShape(10.dp)

private val GridCoverShape = RoundedCornerShape(GridCoverCorner)
private val GridItemShape = RoundedCornerShape(GridCoverCorner + GridItemPadding)

/**
 * Layout of grid list item with title overlaying the cover.
 * Accepts null [title] for a cover-only view.
 *
 * @param coverPlace where the item is, if its cover should move into the page it opens.
 * @param titleSize the size of the title in sp.
 */
@Composable
fun EntryCompactGridItem(
    coverData: EntryCoverModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isSelected: Boolean = false,
    title: String? = null,
    onClickContinueViewing: (() -> Unit)? = null,
    coverAlpha: Float = 1f,
    coverPlace: String? = null,
    titleSize: Int = LibraryPreferences.DEFAULT_TITLE_TEXT_SIZE,
    coverBadgeStart: @Composable (RowScope.() -> Unit)? = null,
    coverBadgeEnd: @Composable (RowScope.() -> Unit)? = null,
) {
    GridItemSelectable(
        modifier = Modifier.departingEntry(coverPlace, coverData),
        isSelected = isSelected,
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        EntryGridCover(
            cover = {
                ItemCover.Book(
                    modifier = Modifier
                        .departingEntryCover(coverPlace, coverData)
                        .fillMaxWidth()
                        .alpha(if (isSelected) GRID_SELECTED_COVER_ALPHA else coverAlpha),
                    data = coverData,
                    shape = GridCoverShape,
                )
            },
            badgesStart = coverBadgeStart,
            badgesEnd = coverBadgeEnd,
            content = {
                if (title != null) {
                    CoverTextOverlay(
                        title = title,
                        titleSize = titleSize,
                        onClickContinueViewing = onClickContinueViewing,
                    )
                } else if (onClickContinueViewing != null) {
                    ContinueViewingButton(
                        size = ContinueViewingButtonSizeLarge,
                        iconSize = ContinueViewingButtonIconSizeLarge,
                        onClick = onClickContinueViewing,
                        modifier = Modifier
                            .padding(ContinueViewingButtonGridPadding)
                            .align(Alignment.BottomEnd),
                    )
                }
            },
        )
    }
}

/**
 * Title overlay for [EntryCompactGridItem]
 */
@Composable
private fun BoxScope.CoverTextOverlay(
    title: String,
    titleSize: Int,
    onClickContinueViewing: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(bottomStart = GridCoverCorner, bottomEnd = GridCoverCorner))
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.5f to Color(0x99000000),
                    1f to Color(0xE6000000),
                ),
            )
            .fillMaxHeight(0.5f)
            .fillMaxWidth()
            .align(Alignment.BottomCenter),
    )
    Row(
        modifier = Modifier.align(Alignment.BottomStart),
        verticalAlignment = Alignment.Bottom,
    ) {
        GridItemTitle(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, top = 8.dp, end = 8.dp, bottom = 12.dp),
            title = title,
            titleSize = titleSize,
            style = MaterialTheme.typography.titleSmall.copy(
                color = Color.White,
                shadow = Shadow(
                    color = Color.Black,
                    blurRadius = 4f,
                ),
            ),
            minLines = 1,
        )
        if (onClickContinueViewing != null) {
            ContinueViewingButton(
                size = ContinueViewingButtonSizeSmall,
                iconSize = ContinueViewingButtonIconSizeSmall,
                onClick = onClickContinueViewing,
                modifier = Modifier.padding(
                    end = ContinueViewingButtonGridPadding + 2.dp,
                    bottom = ContinueViewingButtonGridPadding + 4.dp,
                ),
            )
        }
    }
}

/**
 * Layout of grid list item with title below the cover.
 */
@Composable
fun EntryComfortableGridItem(
    isSelected: Boolean = false,
    title: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    titleMaxLines: Int = 2,
    coverData: EntryCoverModel,
    coverAlpha: Float = 1f,
    coverPlace: String? = null,
    titleSize: Int = LibraryPreferences.DEFAULT_TITLE_TEXT_SIZE,
    coverBadgeStart: (@Composable RowScope.() -> Unit)? = null,
    coverBadgeEnd: (@Composable RowScope.() -> Unit)? = null,
    onClickContinueViewing: (() -> Unit)? = null,
) {
    GridItemSelectable(
        modifier = Modifier.departingEntry(coverPlace, coverData),
        isSelected = isSelected,
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        Column {
            EntryGridCover(
                cover = {
                    ItemCover.Book(
                        modifier = Modifier
                            .departingEntryCover(coverPlace, coverData)
                            .fillMaxWidth()
                            .alpha(if (isSelected) GRID_SELECTED_COVER_ALPHA else coverAlpha),
                        data = coverData,
                        shape = GridCoverShape,
                    )
                },
                badgesStart = coverBadgeStart,
                badgesEnd = coverBadgeEnd,
                content = {
                    if (onClickContinueViewing != null) {
                        ContinueViewingButton(
                            size = ContinueViewingButtonSizeLarge,
                            iconSize = ContinueViewingButtonIconSizeLarge,
                            onClick = onClickContinueViewing,
                            modifier = Modifier
                                .padding(ContinueViewingButtonGridPadding)
                                .align(Alignment.BottomEnd),
                        )
                    }
                },
            )
            GridItemTitle(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                title = title,
                titleSize = titleSize,
                style = MaterialTheme.typography.titleSmall,
                minLines = 2,
                maxLines = titleMaxLines,
            )
        }
    }
}

/**
 * Common cover layout to add contents to be drawn on top of the cover.
 */
@Composable
private fun EntryGridCover(
    modifier: Modifier = Modifier,
    cover: @Composable BoxScope.() -> Unit = {},
    badgesStart: (@Composable RowScope.() -> Unit)? = null,
    badgesEnd: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (BoxScope.() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ItemCover.Book.ratio),
    ) {
        cover()
        content?.invoke(this)
        if (badgesStart != null) {
            BadgeGroup(
                modifier = Modifier
                    .padding(8.dp)
                    .align(Alignment.TopStart),
                shape = CoverBadgeShape,
                content = badgesStart,
            )
        }

        if (badgesEnd != null) {
            BadgeGroup(
                modifier = Modifier
                    .padding(8.dp)
                    .align(Alignment.TopEnd),
                shape = CoverBadgeShape,
                content = badgesEnd,
            )
        }
    }
}

@Composable
private fun GridItemTitle(
    title: String,
    titleSize: Int,
    style: TextStyle,
    minLines: Int,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
) {
    Text(
        modifier = modifier,
        text = title,
        fontSize = titleSize.sp,
        lineHeight = (titleSize + 4).sp,
        fontWeight = FontWeight.SemiBold,
        minLines = minLines,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = style,
    )
}

/**
 * Wrapper for grid items to handle selection state, click and long click.
 */
@Composable
private fun GridItemSelectable(
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(GridItemShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .selectedOutline(isSelected = isSelected, color = MaterialTheme.colorScheme.secondary)
            .padding(GridItemPadding),
    ) {
        val contentColor = if (isSelected) {
            MaterialTheme.colorScheme.onSecondary
        } else {
            LocalContentColor.current
        }
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * @see GridItemSelectable
 */
private fun Modifier.selectedOutline(
    isSelected: Boolean,
    color: Color,
) = drawBehind { if (isSelected) drawRect(color = color) }

/**
 * Layout of list item.
 */
@Composable
fun EntryListItem(
    isSelected: Boolean = false,
    title: String,
    coverData: EntryCoverModel,
    coverAlpha: Float = 1f,
    coverPlace: String? = null,
    titleSize: Int = LibraryPreferences.DEFAULT_TITLE_TEXT_SIZE,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    badge: @Composable (RowScope.() -> Unit),
    onClickContinueViewing: (() -> Unit)? = null,
    entries: Int = 0,
    containerHeight: Int = 0,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .selectedBackground(isSelected)
            .height(
                when (entries) {
                    0 -> 76.dp

                    else -> {
                        val density = LocalDensity.current
                        with(density) { (containerHeight / entries).toDp() } - (3 / entries).dp
                    }
                },
            )
            .departingEntry(coverPlace, coverData)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 16.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemCover.Book(
            modifier = Modifier
                .departingEntryCover(coverPlace, coverData)
                .fillMaxHeight()
                .alpha(coverAlpha),
            data = coverData,
            shape = ListCoverShape,
        )
        Text(
            text = title,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .weight(1f),
            // There is more room than in a grid
            fontSize = (titleSize + 2).sp,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge,
        )
        BadgeGroup(shape = CoverBadgeShape, content = badge)
        if (onClickContinueViewing != null) {
            ContinueViewingButton(
                size = ContinueViewingButtonSizeSmall,
                iconSize = ContinueViewingButtonIconSizeSmall,
                onClick = onClickContinueViewing,
                modifier = Modifier.padding(start = ContinueViewingButtonListSpacing),
            )
        }
    }
}

/** For the whole item, see [coverDeparture]. */
@Composable
private fun Modifier.departingEntry(place: String?, cover: EntryCoverModel): Modifier {
    val title = cover.flightTitle
    return if (place != null && title != null) coverDeparture(place, title, cover) else this
}

/** For the cover of the item, see [departingCover]. */
@Composable
private fun Modifier.departingEntryCover(place: String?, cover: EntryCoverModel): Modifier {
    val title = cover.flightTitle
    return if (place != null && title != null) departingCover(place, title) else this
}

private val EntryCoverModel.flightTitle: String?
    get() = when (this) {
        is AnimeCover -> libraryCoverTitle(HistoryMedia.Anime, animeId)
        is MangaCover -> libraryCoverTitle(HistoryMedia.Manga, mangaId)
        else -> null
    }

@Composable
private fun ContinueViewingButton(
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        FilledIconButton(
            onClick = onClick,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                contentColor = contentColorFor(MaterialTheme.colorScheme.primaryContainer),
            ),
            modifier = Modifier.size(size),
        ) {
            Icon(
                imageVector = MaterialSymbols.RoundedFilled.PlayArrow,
                contentDescription = stringResource(MR.strings.action_resume),
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
