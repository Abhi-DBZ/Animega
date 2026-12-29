package eu.kanade.presentation.entries.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import eu.kanade.tachiyomi.data.coil.useBackground
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.roundedfilled.PlayArrow
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import kotlin.time.Clock
import kotlin.time.Instant

private val TopShadeHeight = 140.dp

private val ArtworkBlur = 6.dp

private val EntryNumberSize = 40.dp

/**
 * The artwork behind the title, fading into the page.
 *
 * @param data the anime or manga.
 * @param hasBackground whether it comes with wide artwork; its cover is shown otherwise.
 * @param isMain shows it clearly down to the title, as there is no cover in front of it.
 */
@Composable
fun EntryArtwork(
    data: Any,
    hasBackground: Boolean,
    modifier: Modifier = Modifier,
    isMain: Boolean = false,
) {
    var showBackground by remember(hasBackground) { mutableStateOf(hasBackground) }
    val pageColor = MaterialTheme.colorScheme.background
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(data)
            .useBackground(showBackground)
            .crossfade(true)
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        // The upper half of a cover shows more of it than its middle
        alignment = if (isMain) BiasAlignment(0f, -0.5f) else Alignment.Center,
        onError = { showBackground = false },
        modifier = modifier.drawWithContent {
            drawContent()
            drawRect(
                brush = if (isMain) {
                    Brush.verticalGradient(
                        0.25f to pageColor.copy(alpha = 0f),
                        0.5f to pageColor.copy(alpha = 0.5f),
                        0.75f to pageColor.copy(alpha = 0.8f),
                        1f to pageColor,
                    )
                } else {
                    Brush.verticalGradient(
                        0f to pageColor.copy(alpha = 0.45f),
                        0.25f to pageColor.copy(alpha = 0.3f),
                        0.55f to pageColor.copy(alpha = 0.75f),
                        1f to pageColor,
                    )
                },
            )
            if (isMain) {
                // The title lies right on the artwork
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to pageColor.copy(alpha = 0.6f),
                        0.75f to pageColor.copy(alpha = 0f),
                    ),
                )
            }
            // Bright artwork would hide the clock and the buttons at the top otherwise
            val shadeHeight = TopShadeHeight.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    0f to pageColor.copy(alpha = if (isMain) 0.6f else 0.85f),
                    0.55f to pageColor.copy(alpha = if (isMain) 0.3f else 0.55f),
                    1f to pageColor.copy(alpha = 0f),
                    startY = 0f,
                    endY = shadeHeight,
                ),
                size = Size(size.width, shadeHeight.coerceAtMost(size.height)),
            )
        }.then(if (isMain) Modifier else Modifier.blur(ArtworkBlur)),
    )
}

/** What the large button on the page does, and the [details] below its [label]. */
class EntryContinue(
    val label: String,
    val details: String?,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

/** The button to go on, and round [buttons] as high as it. */
@Composable
fun EntryActions(
    continueAction: EntryContinue,
    modifier: Modifier = Modifier,
    buttons: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 12.dp, end = 16.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Button(
            onClick = continueAction.onClick,
            enabled = continueAction.enabled,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 50.dp),
            contentPadding = PaddingValues(start = 12.dp, top = 4.dp, end = 10.dp, bottom = 4.dp),
        ) {
            Icon(
                imageVector = MaterialSymbols.RoundedFilled.PlayArrow,
                contentDescription = null,
            )
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = continueAction.label,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall,
                )
                if (continueAction.details != null) {
                    Text(
                        text = continueAction.details,
                        letterSpacing = 0.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
        buttons()
    }
}

/** @param isActive fills it with colour, like for titles in the library. */
@Composable
fun EntryCircleButton(
    title: String,
    isActive: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    icon: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
            .clip(CircleShape)
            .background(if (isActive) colors.secondaryContainer else colors.surfaceContainerHigh)
            .combinedClickable(
                role = Role.Button,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .semantics { contentDescription = title },
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}

/** The score, and when the next episode or chapter is expected. */
@Composable
internal fun EntryBadges(
    score: String?,
    nextUpdate: Instant?,
    isUserIntervalMode: Boolean,
    onClickInterval: (() -> Unit)?,
) {
    val days = rememberDaysUntil(nextUpdate)
    if (score == null && days == null) return
    Row(
        modifier = Modifier.padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (score != null) {
            EntryBadge(text = score, icon = Icons.Filled.Star, isActive = true)
        }
        if (days != null) {
            EntryBadge(
                text = nextUpdateText(days),
                icon = Icons.Default.HourglassEmpty,
                isActive = isUserIntervalMode,
                modifier = if (onClickInterval != null) {
                    Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onClickInterval)
                } else {
                    Modifier
                },
            )
        }
    }
}

@Composable
private fun EntryBadge(text: String, icon: ImageVector, isActive: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (isActive) colors.onSecondaryContainer else colors.onSurfaceVariant
    Row(
        modifier = modifier
            .background(if (isActive) colors.secondaryContainer else colors.surfaceContainerHigh, CircleShape)
            .padding(start = 8.dp, top = 4.dp, end = 10.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = contentColor)
        Text(text = text, color = contentColor, maxLines = 1, style = MaterialTheme.typography.labelLarge)
    }
}

/** Null if no update is expected. */
@Composable
internal fun rememberDaysUntil(nextUpdate: Instant?): Int? = remember(nextUpdate) {
    nextUpdate?.let {
        Clock.System.now().daysUntil(it, TimeZone.currentSystemDefault()).coerceAtLeast(0)
    }
}

@Composable
internal fun nextUpdateText(days: Int?): String = when (days) {
    null -> stringResource(MR.strings.not_applicable)
    0 -> stringResource(MR.strings.manga_interval_expected_update_soon)
    else -> pluralStringResource(MR.plurals.day, count = days, days)
}

/** All genres in one row that scrolls to the edges of the screen. */
@Composable
internal fun EntryGenres(genres: List<String>, onClick: (String) -> Unit, modifier: Modifier = Modifier) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(items = genres) { genre ->
            Text(
                text = genre,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(role = Role.Button) { onClick(genre) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/** Shows or hides the rest of the description, on top of the end of its last line. */
@Composable
internal fun EntryDescriptionToggle(isExpanded: Boolean) {
    val pageColor = MaterialTheme.colorScheme.background
    Box(contentAlignment = Alignment.BottomEnd) {
        Text(
            text = stringResource(if (isExpanded) MR.strings.manga_info_collapse else MR.strings.manga_info_expand),
            modifier = Modifier
                .background(Brush.horizontalGradient(0f to pageColor.copy(alpha = 0f), 0.5f to pageColor))
                .padding(start = 48.dp),
            color = MaterialTheme.colorScheme.accent,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** The number in front of an episode or chapter, in colour for the one to go on with. */
@Composable
internal fun EntryNumber(number: String, isNext: Boolean, isDone: Boolean) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (isNext) colors.onPrimary else colors.onSurface
    Box(
        modifier = Modifier
            .padding(end = 12.dp)
            .size(EntryNumberSize)
            .background(if (isNext) colors.primary else colors.surfaceContainerHighest, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number,
            color = contentColor.copy(alpha = if (isDone) DISABLED_ALPHA else 1f),
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.sp,
            maxLines = 1,
            style = if (number.length > 3) {
                MaterialTheme.typography.labelSmall
            } else {
                MaterialTheme.typography.labelLarge
            },
        )
    }
}

@Composable
fun RowScope.EntryActionTile(
    title: String,
    color: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .combinedClickable(
                role = Role.Button,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        icon()
        Text(
            text = title,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Neighbouring cards read as one group: only its outer corners are large. */
fun entryCardShape(isFirst: Boolean, isLast: Boolean): Shape {
    val top = if (isFirst) 20.dp else 6.dp
    val bottom = if (isLast) 20.dp else 6.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

@Composable
fun Modifier.entryCard(shape: Shape): Modifier = this
    .padding(horizontal = 16.dp, vertical = 1.dp)
    .clip(shape)
    .background(MaterialTheme.colorScheme.surfaceContainer)

/** Draws how much was watched along the bottom edge of a card, from [startPadding] on. */
@Composable
fun Modifier.entryProgress(progress: Float?, startPadding: Dp = 16.dp): Modifier {
    if (progress == null) return this
    val color = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    return drawWithContent {
        drawContent()
        val thickness = 3.dp.toPx()
        val start = startPadding.toPx()
        val length = size.width - start - 16.dp.toPx()
        val y = size.height - 5.dp.toPx()
        drawLine(trackColor, Offset(start, y), Offset(start + length, y), thickness, StrokeCap.Round)
        drawLine(
            color = color,
            start = Offset(start, y),
            end = Offset(start + length * progress.coerceIn(0f, 1f), y),
            strokeWidth = thickness,
            cap = StrokeCap.Round,
        )
    }
}

/** Where the text of a card starts that has an [EntryNumber]. */
internal val EntryNumberTextStart = 64.dp
