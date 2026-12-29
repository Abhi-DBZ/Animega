package eu.kanade.presentation.reader.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import eu.kanade.presentation.browse.components.CheckFilterChip
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import eu.kanade.tachiyomi.ui.reader.viewer.NavigationSettings
import eu.kanade.tachiyomi.ui.reader.viewer.ViewerNavigation
import eu.kanade.tachiyomi.ui.reader.viewer.navigation.LNavigation
import eu.kanade.tachiyomi.ui.reader.viewer.navigation.RightAndLeftNavigation
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.SettingsChipRow
import tachiyomi.presentation.core.components.SettingsItemsPaddings
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

/**
 * Where to tap for the next and the previous page, as pictures of the screen.
 *
 * @param readingMode what the pages are read in, which decides the sides and what the default is.
 */
@Composable
internal fun TapZonesItems(
    readingMode: ReadingMode,
    selected: Int,
    onSelect: (Int) -> Unit,
    invertMode: ReaderPreferences.TappingInvertMode,
    onSelectInvertMode: (ReaderPreferences.TappingInvertMode) -> Unit,
) {
    HeadingItem(MR.strings.pref_viewer_nav)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ReaderPreferences.TapZones.forEachIndexed { index, labelRes ->
            TapZonesTile(
                navigation = remember(readingMode, index, invertMode) {
                    tapZones(readingMode, ReaderPreferences.NavigationMode.fromValue(index), invertMode)
                },
                label = stringResource(labelRes),
                isSelected = selected == index,
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    TapZonesLegend()

    if (selected != ReaderPreferences.TapZones.lastIndex) {
        SettingsChipRow(MR.strings.pref_read_with_tapping_inverted) {
            ReaderPreferences.TappingInvertMode.entries.map {
                CheckFilterChip(
                    label = stringResource(it.titleRes),
                    checked = it == invertMode,
                    onClick = { onSelectInvertMode(it) },
                )
            }
        }
    }
}

@Composable
private fun TapZonesTile(
    navigation: ViewerNavigation,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val nextColor = colors.primary
    val backColor = colors.backZone
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 46.dp)
                .fillMaxWidth()
                .height(64.dp)
                .border(2.dp, if (isSelected) colors.accent else Color.Transparent, PageFrameShape)
                .padding(4.dp)
                .clip(PageShape)
                .background(colors.surfaceContainerHighest)
                .drawBehind {
                    // The first zone counts where two of them overlap, so it is drawn last
                    navigation.getRegions().asReversed().forEach { region ->
                        val color = when (navigation.actionOf(region.type)) {
                            ViewerNavigation.Action.FORWARD -> nextColor
                            ViewerNavigation.Action.BACKWARD -> backColor
                            ViewerNavigation.Action.MENU -> colors.surfaceContainerHighest
                        }
                        drawRect(
                            color = color,
                            topLeft = Offset(region.rect.left * size.width, region.rect.top * size.height),
                            size = Size(region.rect.width * size.width, region.rect.height * size.height),
                        )
                    }
                },
        )
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 1.dp, vertical = 3.dp),
            color = if (isSelected) colors.accent else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = 12.sp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** Says what the colors of the pictures stand for. */
@Composable
private fun TapZonesLegend() {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.padding(
            horizontal = SettingsItemsPaddings.Horizontal,
            vertical = 6.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        listOf(
            MR.strings.nav_zone_next to colors.primary,
            MR.strings.nav_zone_prev to colors.backZone,
            MR.strings.action_menu to colors.surfaceContainerHighest,
        ).forEach { (labelRes, color) ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(color, CircleShape)
                        .border(1.dp, colors.outlineVariant, CircleShape),
                )
                Text(
                    text = stringResource(labelRes),
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

private fun tapZones(
    readingMode: ReadingMode,
    mode: ReaderPreferences.NavigationMode,
    invertMode: ReaderPreferences.TappingInvertMode,
): ViewerNavigation {
    return NavigationSettings(mode, invertMode).navigator(
        isReversed = readingMode == ReadingMode.RIGHT_TO_LEFT,
        default = if (readingMode.direction == ReadingMode.Direction.Vertical) {
            ::LNavigation
        } else {
            ::RightAndLeftNavigation
        },
    )
}

/** Blue, or amber if the theme itself is blue, so that it never looks like the color for the next page. */
private val ColorScheme.backZone: Color
    get() {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(primary.toArgb(), hsl)
        return if (hsl[0] in 180f..280f && hsl[1] > 0.15f) Color(0xFFF2A73B) else Color(0xFF4F8FE8)
    }

private val PageFrameShape = RoundedCornerShape(10.dp)
private val PageShape = RoundedCornerShape(6.dp)
