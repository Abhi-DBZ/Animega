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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatColorReset
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.alpha
import androidx.core.graphics.blue
import androidx.core.graphics.green
import androidx.core.graphics.red
import eu.kanade.presentation.player.components.TintedSliderItem
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.collectAsState

@Composable
internal fun ColumnScope.SubtitleColorsPage(look: SubtitleLook) {
    // Only one color is mixed at a time, as the sliders take most of the panel
    var mixedType by rememberSaveable { mutableStateOf<SubColorType?>(null) }
    val borderStyle by look.borderStyle.collectAsState()
    SubColorType.entries.forEach { type ->
        val savedColor by look.colorOf(type).collectAsState()
        // Without a box the background is the color of the shadow
        val isShadow = type == SubColorType.Background && borderStyle == SubtitlesBorderStyle.OutlineAndShadow
        val color = if (isShadow) savedColor.copyAsArgb(alpha = 0) else savedColor
        SubtitleColorRow(
            type = type,
            color = color,
            isMixed = mixedType == type,
            onMixedChange = { mixedType = if (it) type else null },
            onColorChange = { look.setColor(type, it) },
        )
    }
}

@Composable
private fun SubtitleColorRow(
    type: SubColorType,
    color: Int,
    isMixed: Boolean,
    onMixedChange: (Boolean) -> Unit,
    onColorChange: (Int) -> Unit,
) {
    Text(
        text = stringResource(type.titleRes),
        modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 6.dp),
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelLarge,
    )
    Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            type.colors.forEach { option ->
                ColorDot(
                    color = option,
                    isSelected = if (option.alpha == 0) color.alpha == 0 else option == color,
                    onClick = { onColorChange(option) },
                )
            }
        }
        FilledTonalIconToggleButton(
            checked = isMixed,
            onCheckedChange = onMixedChange,
            modifier = Modifier.size(DotSize),
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = stringResource(TLMR.strings.subtitle_look_mix_color),
                modifier = Modifier.size(18.dp),
            )
        }
    }
    AnimatedVisibility(visible = isMixed) {
        SubtitleColorSliders(
            color = color,
            onColorChange = onColorChange,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun ColorDot(color: Int, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isTransparent = color.alpha == 0
    val description = if (isTransparent) {
        stringResource(TLMR.strings.subtitle_look_no_background)
    } else {
        color.toColorHexString()
    }
    Box(
        modifier = Modifier
            .size(DotSize)
            .clip(CircleShape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description }
            .border(2.dp, if (isSelected) colors.accent else Color.Transparent, CircleShape)
            .padding(4.dp)
            .background(Color(color), CircleShape)
            .border(1.dp, colors.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (isTransparent) {
            Icon(
                imageVector = Icons.Default.FormatColorReset,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SubtitleColorSliders(
    color: Int,
    onColorChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        TintedSliderItem(
            label = stringResource(AYMR.strings.player_sheets_sub_color_red),
            value = color.red,
            valueText = color.red.toString(),
            onChange = { onColorChange(color.copyAsArgb(red = it)) },
            max = 255,
            tint = Color.Red,
        )
        TintedSliderItem(
            label = stringResource(AYMR.strings.player_sheets_sub_color_green),
            value = color.green,
            valueText = color.green.toString(),
            onChange = { onColorChange(color.copyAsArgb(green = it)) },
            max = 255,
            tint = Color.Green,
        )
        TintedSliderItem(
            label = stringResource(AYMR.strings.player_sheets_sub_color_blue),
            value = color.blue,
            valueText = color.blue.toString(),
            onChange = { onColorChange(color.copyAsArgb(blue = it)) },
            max = 255,
            tint = Color.Blue,
        )
        TintedSliderItem(
            label = stringResource(AYMR.strings.player_sheets_sub_color_alpha),
            value = color.alpha,
            valueText = color.alpha.toString(),
            onChange = { onColorChange(color.copyAsArgb(alpha = it)) },
            max = 255,
            tint = Color.White,
        )
    }
}

private fun Int.copyAsArgb(
    alpha: Int = this.alpha,
    red: Int = this.red,
    green: Int = this.green,
    blue: Int = this.blue,
) = (alpha shl 24) or (red shl 16) or (green shl 8) or blue

private val SubColorType.colors: List<Int>
    get() = when (this) {
        SubColorType.Text -> TextColors
        SubColorType.Border -> BorderColors
        SubColorType.Background -> BackgroundColors
    }

private val TextColors = listOf(0xFFFFFFFF, 0xFFFFEB3B, 0xFF80DEEA, 0xFFA5D6A7, 0xFFFFAB91).map(Long::toInt)
private val BorderColors = listOf(0xFF000000, 0xFF424242, 0xFF1A237E, 0xFFB71C1C, 0xFFFFFFFF).map(Long::toInt)
private val BackgroundColors = listOf(0x00000000, 0x80000000, 0xB3000000, 0xFF000000, 0xB31A237E).map(Long::toInt)

private val DotSize = 38.dp
