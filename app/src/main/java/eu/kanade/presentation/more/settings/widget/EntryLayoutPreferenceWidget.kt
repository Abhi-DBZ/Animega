package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.EntryLayout
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Lets the user pick the look of the anime and manga pages from two small drawings of it. */
@Composable
internal fun EntryLayoutPreferenceWidget(
    value: EntryLayout,
    onItemClick: (EntryLayout) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PrefsHorizontalPadding, vertical = PrefsVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(TLMR.strings.pref_entry_layout),
            style = MaterialTheme.typography.titleLarge,
            fontSize = TitleFontSize,
        )
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            EntryLayout.entries.forEach { layout ->
                EntryLayoutOption(
                    layout = layout,
                    selected = layout == value,
                    onClick = { onItemClick(layout) },
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .widthIn(max = 160.dp),
                )
            }
        }
    }
}

@Composable
private fun EntryLayoutOption(
    layout: EntryLayout,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val preview = PreviewColors(
        artwork = colors.tertiary,
        page = colors.background,
        text = colors.onSurfaceVariant,
        card = colors.surfaceContainerHigh,
        accent = colors.primary,
    )
    Column(
        modifier = modifier
            .clip(shape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.64f)
                .clip(shape)
                .background(colors.background)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) colors.primary else colors.outlineVariant,
                    shape = shape,
                ),
        ) {
            when (layout) {
                EntryLayout.NEW -> drawNewLayout(preview)
                EntryLayout.CLASSIC -> drawClassicLayout(preview)
            }
        }
        Text(
            text = stringResource(layout.titleRes),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

private class PreviewColors(
    val artwork: Color,
    val page: Color,
    val text: Color,
    val card: Color,
    val accent: Color,
)

private fun DrawScope.drawNewLayout(colors: PreviewColors) {
    drawRect(
        brush = Brush.verticalGradient(
            0f to colors.artwork.copy(alpha = 0.7f),
            1f to colors.page,
            endY = size.height * 0.45f,
        ),
        size = Size(size.width, size.height * 0.45f),
    )
    drawHeader(colors, top = 0.17f, coverRadius = 0.05f)
    drawBlock(colors.accent, 0.09f, 0.45f, 0.82f, 0.075f, 0.06f)
    repeat(4) {
        drawBlock(colors.card, 0.09f + it * 0.21f, 0.55f, 0.19f, 0.085f, 0.04f)
    }
    repeat(3) {
        drawBlock(colors.card, 0.09f, 0.675f + it * 0.1f, 0.82f, 0.09f, 0.03f)
        drawBlock(colors.text, 0.14f, 0.71f + it * 0.1f, 0.4f, 0.018f, 0.01f)
    }
}

private fun DrawScope.drawClassicLayout(colors: PreviewColors) {
    drawRect(
        brush = Brush.verticalGradient(
            0f to colors.artwork.copy(alpha = 0.2f),
            1f to colors.page,
            endY = size.height * 0.36f,
        ),
        size = Size(size.width, size.height * 0.36f),
    )
    drawHeader(colors, top = 0.1f, coverRadius = 0.015f)
    repeat(4) {
        drawBlock(colors.text, 0.15f + it * 0.21f, 0.4f, 0.07f, 0.03f, 0.035f)
    }
    repeat(5) {
        drawBlock(colors.text, 0.09f, 0.51f + it * 0.09f, 0.5f, 0.018f, 0.01f)
    }
    drawBlock(colors.accent, 0.62f, 0.86f, 0.3f, 0.08f, 0.05f)
}

private fun DrawScope.drawHeader(colors: PreviewColors, top: Float, coverRadius: Float) {
    drawBlock(colors.artwork, 0.09f, top, 0.28f, 0.24f, coverRadius)
    drawBlock(colors.text, 0.43f, top + 0.07f, 0.44f, 0.03f, 0.015f)
    drawBlock(colors.text.copy(alpha = 0.6f), 0.43f, top + 0.13f, 0.3f, 0.018f, 0.01f)
}

/** Draws a rounded block. Everything is a share of the drawing's size, the corner radius of its width. */
private fun DrawScope.drawBlock(
    color: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    radius: Float,
) {
    drawRoundRect(
        color = color,
        topLeft = Offset(size.width * left, size.height * top),
        size = Size(size.width * width, size.height * height),
        cornerRadius = CornerRadius(size.width * radius),
    )
}
