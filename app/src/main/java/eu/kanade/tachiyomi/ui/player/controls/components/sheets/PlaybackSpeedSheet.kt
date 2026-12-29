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

package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.SwitchRow
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.presentation.player.components.PlayerSheet
import `is`.xyz.mpv.MPV
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import java.text.DecimalFormat
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
fun PlaybackSpeedSheet(
    mpv: MPV,
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appGraph = remember(context) { context.appGraph }
    val presetsPreference = remember { appGraph.playerPreferences.speedPresets() }
    val savedSpeedPreference = remember { appGraph.playerPreferences.playerSpeed() }
    val pitchPreference = remember { appGraph.audioPreferences.enablePitchCorrection() }
    val presets by presetsPreference.collectAsState()
    val savedSpeed by savedSpeedPreference.collectAsState()
    val keepsPitch by pitchPreference.collectAsState()

    PlayerSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = MaterialTheme.padding.medium),
        ) {
            TrackSheetTitle(title = stringResource(AYMR.strings.player_sheets_speed_slider_label)) {
                TextButton(
                    onClick = {
                        presetsPreference.delete()
                        savedSpeedPreference.delete()
                        onSpeedChange(1f)
                    },
                ) {
                    Text(text = stringResource(MR.strings.action_reset))
                }
            }
            SpeedStepper(speed = speed, onSpeedChange = onSpeedChange)
            SpeedPresets(
                speed = speed,
                presets = presets,
                onSpeedChange = onSpeedChange,
                onAdd = { presetsPreference.set(presets + speed.toFixed(2).toString()) },
                onRemove = { presetsPreference.set(presets - it) },
            )
            SwitchRow(
                title = stringResource(TLMR.strings.speed_keep_voices),
                checked = keepsPitch,
                onCheckedChange = {
                    pitchPreference.set(it)
                    mpv.setPropertyBoolean("audio-pitch-correction", it)
                },
                shape = groupedRowShape(isFirst = true, isLast = false),
                minHeight = PlayerSheetRowHeight,
            )
            val isSaved = savedSpeed.isSameSpeed(speed)
            SwitchRow(
                title = stringResource(TLMR.strings.speed_every_episode),
                checked = isSaved,
                onCheckedChange = {
                    if (it) savedSpeedPreference.set(speed.toFixed(2)) else savedSpeedPreference.delete()
                },
                shape = groupedRowShape(isFirst = false, isLast = true),
                // Normal speed is what every episode starts with anyway
                enabled = !(isSaved && speed.isSameSpeed(1f)),
                minHeight = PlayerSheetRowHeight,
            )
        }
    }
}

@Composable
private fun SpeedStepper(speed: Float, onSpeedChange: (Float) -> Unit) {
    fun change(by: Float) = onSpeedChange((speed + by).toFixed(2).coerceIn(MIN_SHEET_SPEED, MAX_SHEET_SPEED))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = { change(-SHEET_SPEED_STEP) }) {
            Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = stringResource(TLMR.strings.player_button_decrease),
            )
        }
        Text(
            text = speedText(speed),
            modifier = Modifier.widthIn(min = 140.dp),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            style = MaterialTheme.typography.displaySmall,
        )
        FilledTonalIconButton(onClick = { change(SHEET_SPEED_STEP) }) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(TLMR.strings.player_button_increase),
            )
        }
    }
}

/** The speeds one tap away. The button in front keeps the current one, if it isn't there yet. */
@Composable
private fun SpeedPresets(
    speed: Float,
    presets: Set<String>,
    onSpeedChange: (Float) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    val sortedPresets = remember(presets) {
        presets.mapNotNull { preset -> preset.toFloatOrNull()?.let { preset to it } }.sortedBy { it.second }
    }
    val selectedIndex = sortedPresets.indexOfFirst { it.second.isSameSpeed(speed) }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (selectedIndex - 1).coerceAtLeast(0),
    )
    Row(
        modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectedIndex == -1) {
            SheetIconButton(
                icon = Icons.Default.Add,
                label = stringResource(MR.strings.action_add),
                onClick = onAdd,
            )
        }
        LazyRow(
            modifier = Modifier.weight(1f),
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(sortedPresets, key = { it.first }) { (preset, presetSpeed) ->
                SpeedChip(
                    text = speedText(presetSpeed),
                    isSelected = presetSpeed.isSameSpeed(speed),
                    onClick = { onSpeedChange(presetSpeed) },
                    onLongClick = { onRemove(preset) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
    Text(
        text = stringResource(TLMR.strings.speed_hold_to_remove),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun SpeedChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(if (isSelected) colors.primaryContainer else Color.Transparent)
            .border(1.dp, if (isSelected) colors.primaryContainer else colors.outlineVariant, CircleShape)
            .semantics { selected = isSelected }
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = stringResource(MR.strings.action_remove),
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** Without needless zeros, such as 1x and 1.25x. */
private fun speedText(speed: Float): String = "${DecimalFormat("0.##").format(speed)}x"

private fun Float.isSameSpeed(other: Float): Boolean = abs(this - other) < 0.005f

private const val MIN_SHEET_SPEED = 0.05f
private const val MAX_SHEET_SPEED = 6f
private const val SHEET_SPEED_STEP = 0.05f

fun Float.toFixed(precision: Int = 1): Float {
    val factor = 10.0f.pow(precision)
    return (this * factor).roundToInt() / factor
}
