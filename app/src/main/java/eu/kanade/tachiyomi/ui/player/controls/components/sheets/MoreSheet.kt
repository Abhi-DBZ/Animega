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

import android.text.format.DateUtils
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import eu.kanade.presentation.browse.components.CheckFilterChip
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.tachiyomi.ui.player.Decoder
import eu.kanade.tachiyomi.ui.player.execute
import eu.kanade.tachiyomi.ui.player.executeLongPress
import eu.kanade.tachiyomi.ui.player.settings.AudioChannels
import eu.kanade.tachiyomi.ui.player.utils.Anime4KMode
import eu.kanade.tachiyomi.ui.player.utils.applyAnime4K
import `is`.xyz.mpv.MPV
import kotlinx.collections.immutable.ImmutableList
import mihon.app.di.appGraph
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.components.material.Surface as LongClickSurface

@Composable
fun MoreSheet(
    mpv: MPV,
    selectedDecoder: Decoder,
    onSelectDecoder: (Decoder) -> Unit,
    remainingTime: Int,
    onStartTimer: (Int) -> Unit,
    onDismissRequest: () -> Unit,
    onEnterFiltersPanel: () -> Unit,
    customButtons: ImmutableList<CustomButton>,
    showScreenshotButton: Boolean,
    onOpenScreenshot: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val appGraph = remember(context) { context.appGraph }
    val advancedPreferences = remember { appGraph.advancedPlayerPreferences }
    val audioPreferences = remember { appGraph.audioPreferences }
    val decoderPreferences = remember { appGraph.decoderPreferences }
    val statisticsPage by advancedPreferences.playerStatisticsPage().collectAsState()

    PlayerSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.padding.medium)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            Text(
                text = stringResource(AYMR.strings.player_sheets_more_title),
                modifier = Modifier.padding(horizontal = 8.dp),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                var isSleepTimerDialogShown by remember { mutableStateOf(false) }
                SheetActionButton(
                    icon = Icons.Outlined.Timer,
                    label = if (remainingTime == 0) {
                        stringResource(AYMR.strings.timer_title)
                    } else {
                        stringResource(
                            AYMR.strings.timer_remaining,
                            DateUtils.formatElapsedTime(remainingTime.toLong()),
                        )
                    },
                    onClick = { isSleepTimerDialogShown = true },
                    modifier = Modifier.weight(1f),
                )
                if (isSleepTimerDialogShown) {
                    TimePickerDialog(
                        remainingTime = remainingTime,
                        onDismissRequest = { isSleepTimerDialogShown = false },
                        onTimeSelect = onStartTimer,
                    )
                }
                SheetActionButton(
                    icon = Icons.Default.Tune,
                    label = stringResource(AYMR.strings.player_sheets_filters_title),
                    onClick = onEnterFiltersPanel,
                    modifier = Modifier.weight(1f),
                )
                if (showScreenshotButton) {
                    SheetActionButton(
                        icon = Icons.Outlined.PhotoCamera,
                        label = stringResource(TLMR.strings.player_sheets_more_screenshot),
                        onClick = onOpenScreenshot,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SheetLabel(stringResource(AYMR.strings.player_hwdec_mode))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                items(Decoder.entries.minus(Decoder.Auto)) { decoder ->
                    CheckFilterChip(
                        label = decoder.title,
                        checked = decoder == selectedDecoder,
                        onClick = { onSelectDecoder(decoder) },
                    )
                }
            }

            val anime4K by decoderPreferences.anime4K().collectAsState()
            SheetLabel(stringResource(TLMR.strings.pref_anime4k))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                items(Anime4KMode.entries) { mode ->
                    CheckFilterChip(
                        label = stringResource(mode.titleRes),
                        checked = mode == anime4K,
                        onClick = {
                            decoderPreferences.anime4K().set(mode)
                            mpv.applyAnime4K(context, mode)
                        },
                    )
                }
            }
            Text(
                text = stringResource(TLMR.strings.pref_anime4k_summary),
                modifier = Modifier.padding(horizontal = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )

            SheetLabel(stringResource(AYMR.strings.player_sheets_stats_page_title))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                items(6) { page ->
                    CheckFilterChip(
                        label = if (page == 0) {
                            stringResource(AYMR.strings.player_sheets_tracks_off)
                        } else {
                            stringResource(AYMR.strings.player_sheets_stats_page_chip, page)
                        },
                        checked = statisticsPage == page,
                        onClick = {
                            if ((page == 0) xor (statisticsPage == 0)) {
                                mpv.command("script-binding", "stats/display-stats-toggle")
                            }
                            if (page != 0) {
                                mpv.command("script-binding", "stats/display-page-$page")
                            }
                            advancedPreferences.playerStatisticsPage().set(page)
                        },
                    )
                }
            }

            if (customButtons.isNotEmpty()) {
                SheetLabel(stringResource(AYMR.strings.player_sheets_custom_buttons_title))
                FlowRow(
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                    maxItemsInEachRow = Int.MAX_VALUE,
                ) {
                    customButtons.forEach { button ->
                        LongClickSurface(
                            onClick = { button.execute(mpv) },
                            onLongClick = { button.executeLongPress(mpv) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ) {
                            Box(
                                modifier = Modifier.heightIn(min = 32.dp).padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = button.name, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
            SheetLabel(stringResource(AYMR.strings.pref_audio_channels))
            val audioChannels by audioPreferences.audioChannels().collectAsState()
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                items(AudioChannels.entries) {
                    CheckFilterChip(
                        label = stringResource(it.titleRes),
                        checked = audioChannels == it,
                        onClick = {
                            audioPreferences.audioChannels().set(it)
                            if (it == AudioChannels.ReverseStereo) {
                                mpv.setPropertyString(AudioChannels.AutoSafe.property, AudioChannels.AutoSafe.value)
                            } else {
                                mpv.setPropertyString(AudioChannels.ReverseStereo.property, "")
                            }
                            mpv.setPropertyString(it.property, it.value)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.titleSmall,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    onTimeSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    remainingTime: Int = 0,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = modifier.padding(MaterialTheme.padding.medium),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .width(IntrinsicSize.Max)
                    .animateContentSize()
                    .padding(MaterialTheme.padding.medium),
            ) {
                var currentLayoutType by rememberSaveable { mutableIntStateOf(0) }
                Text(
                    text = stringResource(
                        if (currentLayoutType == 1) {
                            AYMR.strings.timer_picker_pick_time
                        } else {
                            AYMR.strings.timer_picker_enter_timer
                        },
                    ),
                )

                val state = rememberTimePickerState(
                    remainingTime / 3600,
                    (remainingTime % 3600) / 60,
                    is24Hour = true,
                )
                Box(
                    contentAlignment = Alignment.Center,
                ) {
                    if (currentLayoutType == 1) {
                        TimePicker(state = state)
                    } else {
                        TimeInput(state = state)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(onClick = { currentLayoutType = if (currentLayoutType == 0) 1 else 0 }) {
                        Icon(
                            imageVector = if (currentLayoutType ==
                                0
                            ) {
                                Icons.Outlined.Schedule
                            } else {
                                Icons.Default.KeyboardAlt
                            },
                            contentDescription = stringResource(TLMR.strings.player_timer_input),
                        )
                    }
                    Row {
                        if (remainingTime > 0) {
                            TextButton(onClick = {
                                onTimeSelect(0)
                                onDismissRequest()
                            }) {
                                Text(stringResource(AYMR.strings.timer_cancel_timer))
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                onTimeSelect(state.hour * 3600 + state.minute * 60)
                                onDismissRequest()
                            },
                        ) {
                            Text(stringResource(MR.strings.action_ok))
                        }
                    }
                }
            }
        }
    }
}
