package eu.kanade.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.presentation.util.rememberResourceBitmapPainter
import eu.kanade.tachiyomi.R
import kotlinx.coroutines.delay
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

private const val HERO_ITEMS = 7
private const val HERO_SCROLL_DELAY = 5000L
private val HeroShape = RoundedCornerShape(32.dp)

/**
 * The featured entries at the top of the home screen: one large cover, with the next ones peeking in beside it.
 */
@Composable
fun HeroMediaCarousel(
    heroList: List<HomeItemData>,
    onItemClick: (HomeItemData) -> Unit,
    modifier: Modifier = Modifier,
    autoScrollHero: Boolean = true,
) {
    if (heroList.isEmpty()) return

    val items = remember(heroList) { heroList.take(HERO_ITEMS) }

    // The carousel keeps its position by index, which may no longer exist once a filter shortens the list
    key(items.size) {
        val state = rememberCarouselState { items.size }

        LaunchedEffect(state, autoScrollHero) {
            while (autoScrollHero && items.size > 1) {
                delay(HERO_SCROLL_DELAY)
                if (!state.isScrollInProgress) state.animateScrollToItem((state.currentItem + 1) % items.size)
            }
        }

        HorizontalMultiBrowseCarousel(
            state = state,
            preferredItemWidth = 260.dp,
            modifier = modifier
                .fillMaxWidth()
                .height(236.dp),
            itemSpacing = 8.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) { index ->
            val item = items.getOrNull(index) ?: return@HorizontalMultiBrowseCarousel
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .maskClip(HeroShape)
                    .clickable { onItemClick(item) },
            ) {
                AsyncImage(
                    model = item.coverData ?: item.coverUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceContainerHigh),
                    error = rememberResourceBitmapPainter(id = R.drawable.cover_error),
                )
                HeroLabel(
                    item = item,
                    modifier = Modifier
                        .fillMaxSize()
                        // Only the large cover has room for its title
                        .graphicsLayer {
                            val info = carouselItemDrawInfo
                            val range = info.maxSize - info.minSize
                            val shown = if (range > 0f) (info.size - info.minSize) / range else 1f
                            alpha = ((shown - 0.6f) / 0.4f).coerceIn(0f, 1f)
                        },
                )
            }
        }
    }
}

@Composable
private fun HeroLabel(
    item: HomeItemData,
    modifier: Modifier = Modifier,
) {
    val isManga = item.mediaType == MediaType.MANGA
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                0.4f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.85f),
            ),
        ),
        contentAlignment = Alignment.BottomStart,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.genres.ifBlank { item.subtitle },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
            ) {
                Icon(
                    imageVector = if (isManga) Icons.Default.Book else Icons.Default.PlayArrow,
                    contentDescription = stringResource(
                        if (isManga) MR.strings.action_read_now else MR.strings.action_watch_now,
                    ),
                    modifier = Modifier
                        .padding(11.dp)
                        .size(24.dp),
                )
            }
        }
    }
}
