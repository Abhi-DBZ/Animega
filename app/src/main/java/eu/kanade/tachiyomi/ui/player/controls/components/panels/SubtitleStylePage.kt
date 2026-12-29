/*
 * Copyright 2024 Abdallah Mehiz
 * https://github.com/abdallahmehiz/mpvKt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package eu.kanade.tachiyomi.ui.player.controls.components.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yubyf.truetypeparser.TTFFile
import eu.kanade.presentation.components.SheetRow
import eu.kanade.presentation.components.SwitchRow
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.presentation.player.components.SliderItem
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.PlayerSheetRowHeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.PopupMenu
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.collectAsState

@Composable
internal fun ColumnScope.SubtitleStylePage(look: SubtitleLook) {
    val fontSize by look.fontSize.collectAsState()
    val borderSize by look.borderSize.collectAsState()
    val shadowOffset by look.shadowOffset.collectAsState()
    val borderStyle by look.borderStyle.collectAsState()
    val isBold by look.isBold.collectAsState()
    val isItalic by look.isItalic.collectAsState()

    SubtitlePresets(look)
    SliderItem(
        label = stringResource(AYMR.strings.player_sheets_sub_typography_font_size),
        value = fontSize,
        valueText = fontSize.toString(),
        onChange = look::setFontSize,
        max = 100,
        min = 1,
    )
    SliderItem(
        label = stringResource(AYMR.strings.player_sheets_sub_typography_border_size),
        value = borderSize,
        valueText = borderSize.toString(),
        onChange = look::setBorderSize,
        max = remember { borderSize.coerceAtLeast(MAX_BORDER_SIZE) },
    )
    SliderItem(
        label = stringResource(AYMR.strings.player_sheets_subtitles_shadow_offset),
        value = shadowOffset,
        valueText = shadowOffset.toString(),
        onChange = look::setShadowOffset,
        max = remember { shadowOffset.coerceAtLeast(MAX_BORDER_SIZE) },
    )
    FontRow(look = look, shape = groupedRowShape(isFirst = true, isLast = false))
    MenuRow(
        title = stringResource(AYMR.strings.player_sheets_sub_typography_border_style),
        options = SubtitlesBorderStyle.entries,
        selected = borderStyle,
        optionText = { stringResource(it.titleRes) },
        onSelect = look::setBorderStyle,
        shape = groupedRowShape(isFirst = false, isLast = false),
    )
    SwitchRow(
        title = stringResource(TLMR.strings.subtitle_look_bold),
        checked = isBold,
        onCheckedChange = look::setBold,
        shape = groupedRowShape(isFirst = false, isLast = false),
        minHeight = PlayerSheetRowHeight,
    )
    SwitchRow(
        title = stringResource(TLMR.strings.subtitle_look_italic),
        checked = isItalic,
        onCheckedChange = look::setItalic,
        shape = groupedRowShape(isFirst = false, isLast = true),
        minHeight = PlayerSheetRowHeight,
    )
}

/** The ready looks, each with a small picture of it. */
@Composable
private fun SubtitlePresets(look: SubtitleLook) {
    val textColor by look.textColor.collectAsState()
    val backgroundColor by look.backgroundColor.collectAsState()
    val borderStyle by look.borderStyle.collectAsState()
    val borderSize by look.borderSize.collectAsState()
    val isBold by look.isBold.collectAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SubtitlePreset.entries.forEach { preset ->
            PresetTile(
                preset = preset,
                isSelected = preset.textColor == textColor &&
                    preset.backgroundColor == backgroundColor &&
                    preset.borderStyle == borderStyle &&
                    preset.borderSize == borderSize &&
                    preset.isBold == isBold,
                onClick = { look.setPreset(preset) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PresetTile(
    preset: SubtitlePreset,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(TileShape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(TileShape)
                .background(TileBackground)
                .border(2.dp, if (isSelected) colors.accent else Color.Transparent, TileShape),
            contentAlignment = Alignment.Center,
        ) {
            val style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (preset.isBold) FontWeight.Black else FontWeight.Medium,
            )
            Box(
                modifier = Modifier
                    .background(Color(preset.backgroundColor), RoundedCornerShape(3.dp))
                    .padding(horizontal = 7.dp),
            ) {
                if (preset.borderSize > 0) {
                    val outline = with(LocalDensity.current) { preset.borderSize.dp.toPx() }
                    Text(
                        text = SAMPLE,
                        color = Color.Black,
                        style = style.copy(drawStyle = Stroke(width = outline, join = StrokeJoin.Round)),
                    )
                }
                Text(text = SAMPLE, color = Color(preset.textColor), style = style)
            }
        }
        Text(
            text = stringResource(preset.titleRes),
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
            color = if (isSelected) colors.accent else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 12.sp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** The fonts of the fonts folder, which are looked up in the background. */
@Composable
private fun FontRow(look: SubtitleLook, shape: Shape) {
    val font by look.font.collectAsState()
    val context = LocalContext.current
    val folderFonts by produceState<List<String>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            context.appGraph.storageManager.getFontsDirectory()?.listFiles().orEmpty()
                .filter { it.name?.lowercase()?.matches(FontFileRegex) == true }
                .mapNotNull { file ->
                    runCatching { TTFFile.open(file.openInputStream()).families.values.first() }.getOrNull()
                }
        }
    }
    MenuRow(
        title = stringResource(AYMR.strings.player_sheets_sub_typography_font),
        options = remember(folderFonts) { (listOf(look.font.defaultValue()) + folderFonts.orEmpty()).distinct() },
        selected = font,
        optionText = { it },
        onSelect = look::setFont,
        shape = shape,
        isLoading = folderFonts == null,
    )
}

/** Shows the option that is set, and the others in a menu. */
@Composable
internal fun <T> MenuRow(
    title: String,
    options: List<T>,
    selected: T,
    optionText: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    shape: Shape,
    isLoading: Boolean = false,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    Box {
        SheetRow(
            title = title,
            shape = shape,
            onClick = { isMenuOpen = true },
            subtitle = optionText(selected),
            minHeight = PlayerSheetRowHeight,
            trailing = {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                }
            },
        )
        PopupMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(text = optionText(option)) },
                    onClick = {
                        isMenuOpen = false
                        onSelect(option)
                    },
                    trailingIcon = {
                        if (option == selected) Icon(imageVector = Icons.Default.Check, contentDescription = null)
                    },
                )
            }
        }
    }
}

private val FontFileRegex = Regex(""".*\.[ot]tf$""")

private val TileShape = RoundedCornerShape(12.dp)

/** Like a video, so it stays dark in every theme. */
private val TileBackground = Color(0xFF3C4A5C)

private const val SAMPLE = "Aa"

private const val MAX_BORDER_SIZE = 30
