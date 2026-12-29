package eu.kanade.presentation.home

import android.text.format.DateUtils
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryProgress
import eu.kanade.presentation.components.coverDeparture
import eu.kanade.presentation.components.departingCover
import eu.kanade.presentation.components.libraryCoverTitle
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.history.continueActionLabel
import eu.kanade.presentation.history.continueTitle
import eu.kanade.presentation.history.itemLabel
import eu.kanade.presentation.history.progressLabel
import eu.kanade.tachiyomi.data.home.AniListMedia
import eu.kanade.tachiyomi.ui.home.ContinueEntry
import kotlinx.coroutines.launch
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.absoluteValue

/**
 * What was watched and what was read last, each on its own page with its artwork behind the cover and a button to go
 * on. The icons next to the buttons show which page it is and change between them.
 */
@Composable
internal fun HomeHero(
    items: List<ContinueEntry>,
    onResume: (ContinueEntry) -> Unit,
    onOpenTitle: (ContinueEntry) -> Unit,
    topBar: @Composable () -> Unit,
) {
    val newest = items.maxBy { it.entry.viewedAt }
    val pagerState = rememberPagerState(initialPage = items.indexOf(newest)) { items.size }
    val scope = rememberCoroutineScope()

    // Goes to what was used last, but stays on the page the user chose until something else is used
    val newestKey = "${newest.media}_${newest.entry.viewedAt}"
    var shownKey by rememberSaveable { mutableStateOf(newestKey) }
    LaunchedEffect(newestKey) {
        if (shownKey == newestKey) return@LaunchedEffect
        shownKey = newestKey
        pagerState.scrollToPage(items.indexOf(newest))
    }

    Box {
        items.forEachIndexed { index, item ->
            HeroArtwork(
                item = item,
                // The first one stays below, the other one fades in over it
                modifier = Modifier.graphicsLayer {
                    alpha = if (index == 0) 1f else 1f - pagerState.distanceTo(index)
                },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HERO_ARTWORK_HEIGHT)
                .background(heroScrim()),
        )
        Column {
            topBar()
            Spacer(modifier = Modifier.height(24.dp))
            HorizontalPager(
                state = pagerState,
                // Both are measured, so the height is the same on either page
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Bottom,
                key = { items.getOrNull(it)?.media?.name ?: it },
            ) { page ->
                val item = items.getOrNull(page) ?: return@HorizontalPager
                HeroPage(
                    item = item,
                    hasSwitch = items.size > 1,
                    onResume = { onResume(item) },
                    onOpenTitle = { onOpenTitle(item) },
                )
            }
        }
        if (items.size > 1) {
            HeroSwitch(
                media = items.map { it.media },
                selected = pagerState.targetPage,
                onSelect = { scope.launch { pagerState.animateScrollToPage(it) } },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp),
            )
        }
    }
}

@Composable
private fun HeroArtwork(item: ContinueEntry, modifier: Modifier = Modifier) {
    AsyncImage(
        model = item.entry.backdropData ?: item.entry.coverData,
        contentDescription = null,
        modifier = modifier
            .fillMaxWidth()
            .height(HERO_ARTWORK_HEIGHT)
            .blur(HERO_ARTWORK_BLUR),
        contentScale = ContentScale.Crop,
    )
}

@Composable
private fun heroScrim(): Brush {
    val surface = MaterialTheme.colorScheme.surface
    return remember(surface) {
        Brush.verticalGradient(
            // Strong behind the greeting, so it can be read on any picture
            0f to surface.copy(alpha = 0.86f),
            0.34f to surface.copy(alpha = 0.7f),
            0.5f to surface.copy(alpha = 0.36f),
            1f to surface,
        )
    }
}

@Composable
private fun HeroPage(
    item: ContinueEntry,
    hasSwitch: Boolean,
    onResume: () -> Unit,
    onOpenTitle: () -> Unit,
) {
    val (media, entry) = item
    val coverTitle = libraryCoverTitle(media, entry.titleId)
    Column(modifier = Modifier.coverDeparture(HERO_PLACE, coverTitle, entry.coverData)) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ItemCover.Book(
                data = entry.coverData,
                modifier = Modifier
                    .departingCover(HERO_PLACE, coverTitle)
                    .width(124.dp)
                    .shadow(elevation = 16.dp, shape = HeroCoverShape),
                contentDescription = entry.title,
                shape = HeroCoverShape,
                onClick = onOpenTitle,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 12.dp),
            ) {
                Text(
                    text = media.continueTitle(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.accent,
                )
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = progressLine(item),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val progress = entry.progress?.takeIf { it.position > 0 && it.total > 0 }
        if (progress != null) {
            HeroTimeline(media = media, progress = progress, onResume = onResume)
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = if (hasSwitch) HERO_SWITCH_ROOM else 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onResume,
                modifier = Modifier.weight(1f, fill = false),
                contentPadding = PaddingValues(start = 16.dp, end = 20.dp),
            ) {
                Icon(imageVector = media.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                HeroButtonText(
                    stringResource(if (entry.progress != null) MR.strings.action_resume else MR.strings.action_start),
                )
            }
            FilledTonalButton(
                onClick = onOpenTitle,
                modifier = Modifier.weight(1f, fill = false),
                contentPadding = PaddingValues(horizontal = 18.dp),
            ) {
                HeroButtonText(
                    when (media) {
                        HistoryMedia.Anime -> stringResource(AYMR.strings.episodes)
                        HistoryMedia.Manga -> stringResource(MR.strings.chapters)
                    },
                )
            }
        }
    }
}

@Composable
private fun HeroButtonText(text: String) {
    Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** A small round icon for each page, the shown one filled. */
@Composable
private fun HeroSwitch(
    media: List<HistoryMedia>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.selectableGroup()) {
        media.forEachIndexed { index, item ->
            val isSelected = index == selected
            val container by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                label = "heroSwitchContainer",
            )
            // The room around the circle belongs to it, so it's easy to hit
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 48.dp)
                    .clip(CircleShape)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (item) {
                        HistoryMedia.Anime -> Icons.Outlined.SmartDisplay
                        HistoryMedia.Manga -> Icons.AutoMirrored.Outlined.MenuBook
                    },
                    contentDescription = stringResource(
                        when (item) {
                            HistoryMedia.Anime -> AYMR.strings.label_anime
                            HistoryMedia.Manga -> AYMR.strings.label_manga
                        },
                    ),
                    modifier = Modifier
                        .background(container, CircleShape)
                        .padding(6.dp)
                        .size(16.dp),
                    tint = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                )
            }
        }
    }
}

/** How far the pager is from [page], from 0 when it's shown to 1 when it's not. */
private fun PagerState.distanceTo(page: Int): Float {
    return (currentPage + currentPageOffsetFraction - page).absoluteValue.coerceAtMost(1f)
}

/** Where the episode or chapter was left, like in the player. Tapping it goes on from there. */
@Composable
private fun HeroTimeline(media: HistoryMedia, progress: HistoryProgress, onResume: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(start = 8.dp, top = 8.dp, end = 8.dp)
            .fillMaxWidth()
            .clip(CircleShape)
            .clickable(
                onClickLabel = stringResource(MR.strings.action_resume),
                role = Role.Button,
                onClick = onResume,
            )
            .heightIn(min = 40.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = when (media) {
                HistoryMedia.Anime -> DateUtils.formatElapsedTime(progress.position / 1000)
                HistoryMedia.Manga -> media.progressLabel(progress).orEmpty()
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.accent,
        )
        LinearProgressIndicator(
            progress = { progress.fraction ?: 0f },
            modifier = Modifier.weight(1f),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            drawStopIndicator = {},
        )
        Text(
            text = when (media) {
                HistoryMedia.Anime -> DateUtils.formatElapsedTime(progress.total / 1000)
                HistoryMedia.Manga -> progress.total.toString()
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * A section title. With [onClick] it leads to everything of that section.
 */
@Composable
internal fun HomeSectionHeader(
    title: String,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The other titles to continue with, side by side. Holding one opens the title's page.
 */
@Composable
internal fun ContinueRow(
    items: List<ContinueEntry>,
    onResume: (ContinueEntry) -> Unit,
    onOpenTitle: (ContinueEntry) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = items, key = { "${it.media}_${it.entry.titleId}" }) { item ->
            ArtworkCard(
                artwork = item.entry.backdropData ?: item.entry.coverData,
                title = item.entry.title,
                subtitle = progressLine(item),
                modifier = Modifier.size(width = 220.dp, height = 124.dp),
                onClick = { onResume(item) },
                onLongClick = { onOpenTitle(item) },
                progress = item.entry.progress?.fraction,
            ) {
                Icon(
                    imageVector = item.media.icon,
                    contentDescription = item.media.continueActionLabel(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .padding(8.dp)
                        .size(20.dp),
                    tint = Color.White,
                )
            }
        }
    }
}

/**
 * Wide numbered cards for what's popular right now.
 */
@Composable
internal fun TrendingRow(
    items: List<AniListMedia>,
    onClick: (AniListMedia) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(items = items, key = { _, item -> item.id }) { index, item ->
            ArtworkCard(
                artwork = item.bannerImage ?: item.coverUrl,
                title = item.title,
                subtitle = item.nextAiringEpisode?.let { airingLabel(it) },
                modifier = Modifier.size(width = 280.dp, height = 144.dp),
                onClick = { onClick(item) },
            ) {
                Text(
                    text = (index + 1).toString(),
                    modifier = Modifier
                        .padding(12.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

/**
 * Covers side by side, each with a title and what's new about it.
 *
 * @param place tells the covers from the same ones in another row.
 */
@Composable
internal fun PosterRow(place: String, posters: List<Poster>) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = posters, key = { it.id }) { poster ->
            PosterCard(place = place, poster = poster, modifier = Modifier.width(116.dp))
        }
    }
}

/** A cover with its title and what's new about it below. */
@Composable
internal fun PosterCard(place: String, poster: Poster, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .coverDeparture(place, poster.coverTitle, poster.cover)
            .clickable(onClick = poster.onClick)
            .padding(bottom = 4.dp),
    ) {
        ItemCover.Book(
            data = poster.cover,
            modifier = Modifier
                .departingCover(place, poster.coverTitle)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = poster.title,
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (poster.subtitle != null) {
            Text(
                text = poster.subtitle,
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** @property coverTitle what the page it opens knows the cover by. */
internal data class Poster(
    val id: Long,
    val title: String,
    val subtitle: String?,
    val cover: Any?,
    val coverTitle: String,
    val onClick: () -> Unit,
)

/** "Jul 2027", or only the year if that's all that is known. */
@Composable
internal fun startLabel(date: AniListMedia.StartDate?): String? {
    val year = date?.year ?: return null
    val month = date.month ?: return year.toString()
    return remember(year, month) {
        YearMonth.of(year, month).format(DateTimeFormatter.ofPattern("LLL yyyy"))
    }
}

/** A picture with its text on top of it. */
@Composable
internal fun ArtworkCard(
    artwork: Any?,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    progress: Float? = null,
    badge: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(onLongClick = onLongClick, onClick = onClick),
    ) {
        AsyncImage(
            model = artwork,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.25f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.85f),
                    ),
                ),
        )
        badge()
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .fillMaxWidth(),
                    trackColor = Color.White.copy(alpha = 0.3f),
                    drawStopIndicator = {},
                )
            }
        }
    }
}

private val HistoryMedia.icon: ImageVector
    get() = when (this) {
        HistoryMedia.Anime -> Icons.Default.PlayArrow
        HistoryMedia.Manga -> Icons.Default.Book
    }

/** "Episode 14 • 12 min left" */
@Composable
internal fun progressLine(item: ContinueEntry): String {
    return listOfNotNull(
        item.media.itemLabel(item.entry),
        item.entry.progress?.let { item.media.progressLabel(it) },
    ).joinToString(" • ")
}

/** "Episode 8 • In 2 days" */
@Composable
private fun airingLabel(airing: AniListMedia.AiringEpisode): String {
    return "${stringResource(AYMR.strings.display_mode_episode, airing.episode.toString())} • ${airingIn(airing)}"
}

/** "In 2 days" */
@Composable
internal fun airingIn(airing: AniListMedia.AiringEpisode): String {
    return remember(airing.airingAt) {
        val now = System.currentTimeMillis()
        DateUtils.getRelativeTimeSpanString(airing.airingAt * 1000, now, DateUtils.MINUTE_IN_MILLIS).toString()
    }
}

private const val HERO_PLACE = "hero"
private val HERO_ARTWORK_HEIGHT = 300.dp

/** A little, so the cover in front stands out. Only drawn from Android 12 on. */
private val HERO_ARTWORK_BLUR = 4.dp

/** What the buttons leave free for the two icons to change the page. */
private val HERO_SWITCH_ROOM = 92.dp
private val HeroCoverShape = RoundedCornerShape(22.dp)
