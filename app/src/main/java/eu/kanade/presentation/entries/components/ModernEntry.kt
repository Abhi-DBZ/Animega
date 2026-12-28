package eu.kanade.presentation.entries.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import eu.kanade.tachiyomi.data.coil.useBackground
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.roundedfilled.PlayArrow

private val TopShadeHeight = 140.dp

/**
 * The artwork behind the title, fading into the page.
 *
 * @param data the anime or manga.
 * @param hasBackground whether it comes with wide artwork; its cover is shown otherwise.
 */
@Composable
fun EntryArtwork(
    data: Any,
    hasBackground: Boolean,
    modifier: Modifier = Modifier,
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
        onError = { showBackground = false },
        modifier = modifier.drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    0f to pageColor.copy(alpha = 0.45f),
                    0.25f to pageColor.copy(alpha = 0.3f),
                    0.55f to pageColor.copy(alpha = 0.75f),
                    1f to pageColor,
                ),
            )
            // Bright artwork would hide the clock and the buttons at the top otherwise
            val shadeHeight = TopShadeHeight.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    0f to pageColor.copy(alpha = 0.85f),
                    0.55f to pageColor.copy(alpha = 0.55f),
                    1f to pageColor.copy(alpha = 0f),
                    startY = 0f,
                    endY = shadeHeight,
                ),
                size = Size(size.width, shadeHeight.coerceAtMost(size.height)),
            )
        },
    )
}

@Composable
fun EntryContinueButton(
    label: String,
    itemName: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 12.dp, end = 16.dp)
            .heightIn(min = 52.dp),
    ) {
        Icon(
            imageVector = MaterialSymbols.RoundedFilled.PlayArrow,
            contentDescription = null,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (itemName == null) label else "$label  ·  $itemName",
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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

/** Draws how much was watched along the bottom edge of a card. */
@Composable
fun Modifier.entryProgress(progress: Float?): Modifier {
    if (progress == null) return this
    val color = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    return drawWithContent {
        drawContent()
        val thickness = 3.dp.toPx()
        val start = 16.dp.toPx()
        val length = size.width - start * 2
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
