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

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SurroundSound
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import eu.kanade.presentation.components.timeText
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.presentation.util.formatEpisodeNumber
import eu.kanade.tachiyomi.ui.player.Decoder
import eu.kanade.tachiyomi.ui.player.SleepTimer
import eu.kanade.tachiyomi.ui.player.execute
import eu.kanade.tachiyomi.ui.player.executeLongPress
import eu.kanade.tachiyomi.ui.player.settings.AudioChannels
import eu.kanade.tachiyomi.ui.player.utils.Anime4KMode
import eu.kanade.tachiyomi.ui.player.utils.applyAnime4K
import `is`.xyz.mpv.MPV
import kotlinx.collections.immutable.ImmutableList
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import mihon.app.di.appGraph
import tachiyomi.domain.custombuttons.model.CustomButton
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.components.material.Surface as LongClickSurface

@Composable
fun MoreSheet(
    mpv: MPV,
    selectedDecoder: Decoder,
    onSelectDecoder: (Decoder) -> Unit,
    sleepTimer: SleepTimer?,
    episodeNumber: Double?,
    onStartTimer: (Int) -> Unit,
    onStopAfterEpisode: () -> Unit,
    onDismissRequest: () -> Unit,
    onEnterFiltersPanel: () -> Unit,
    customButtons: ImmutableList<CustomButton>,
    showScreenshotButton: Boolean,
    onOpenScreenshot: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var openChoice by rememberSaveable { mutableStateOf<MoreChoice?>(null) }

    PlayerSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        BackHandler(enabled = openChoice != null) { openChoice = null }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 10.dp),
        ) {
            val onBack = { openChoice = null }
            when (openChoice) {
                null -> {
                    TrackSheetTitle(title = stringResource(AYMR.strings.player_sheets_more_title))
                    SleepTimerRow(timer = sleepTimer, onOpen = { openChoice = MoreChoice.SleepTimer })
                    MenuRow(
                        icon = Icons.Default.Tune,
                        title = stringResource(AYMR.strings.player_sheets_filters_title),
                        onClick = onEnterFiltersPanel,
                    )
                    if (showScreenshotButton) {
                        MenuRow(
                            icon = Icons.Outlined.PhotoCamera,
                            title = stringResource(TLMR.strings.player_sheets_more_screenshot),
                            onClick = onOpenScreenshot,
                        )
                    }
                    MoreChoiceRows(selectedDecoder = selectedDecoder, onOpen = { openChoice = it })
                    if (customButtons.isNotEmpty()) CustomButtons(mpv = mpv, buttons = customButtons)
                }

                MoreChoice.SleepTimer -> SleepTimerChoice(
                    timer = sleepTimer,
                    episodeNumber = episodeNumber,
                    onStart = onStartTimer,
                    onStopAfterEpisode = onStopAfterEpisode,
                    onBack = onBack,
                )

                MoreChoice.Decoding -> DecodingChoice(
                    selected = selectedDecoder,
                    onSelect = onSelectDecoder,
                    onBack = onBack,
                )

                MoreChoice.Sharpness -> SharpnessChoice(mpv = mpv, onBack = onBack)

                MoreChoice.AudioChannels -> AudioChannelsChoice(mpv = mpv, onBack = onBack)

                MoreChoice.Statistics -> StatisticsChoice(mpv = mpv, onBack = onBack)
            }
        }
    }
}

/** What opens its options in place of the list. */
private enum class MoreChoice { SleepTimer, Decoding, Sharpness, AudioChannels, Statistics }

@Composable
private fun SleepTimerRow(timer: SleepTimer?, onOpen: () -> Unit) {
    MenuRow(
        icon = Icons.Outlined.Timer,
        title = stringResource(AYMR.strings.timer_title),
        value = when (timer) {
            null -> null
            is SleepTimer.Time -> DateUtils.formatElapsedTime(timer.secondsLeft.toLong())
            SleepTimer.EndOfEpisode -> stringResource(TLMR.strings.sleep_timer_after_episode)
        },
        opensMore = true,
        onClick = onOpen,
    )
}

/** @param episodeNumber of the episode that plays, null or negative if it has none. */
@Composable
private fun SleepTimerChoice(
    timer: SleepTimer?,
    episodeNumber: Double?,
    onStart: (Int) -> Unit,
    onStopAfterEpisode: () -> Unit,
    onBack: () -> Unit,
) {
    var isDialogShown by rememberSaveable { mutableStateOf(false) }
    val minutes = (timer as? SleepTimer.Time)?.let { it.seconds / 60 }

    TrackSheetTitle(title = stringResource(AYMR.strings.timer_title), onBack = onBack)
    FlowRow(
        modifier = Modifier.padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        TimerChip(
            text = stringResource(TLMR.strings.sleep_timer_after_episode),
            isSelected = timer == SleepTimer.EndOfEpisode,
            onClick = onStopAfterEpisode,
        )
        SLEEP_TIMER_MINUTES.forEach {
            TimerChip(text = durationText(it), isSelected = it == minutes, onClick = { onStart(it * 60) })
        }
        TimerChip(
            text = stringResource(TLMR.strings.sleep_timer_other),
            isSelected = minutes != null && minutes !in SLEEP_TIMER_MINUTES,
            onClick = { isDialogShown = true },
        )
    }
    if (timer != null) SleepTimerEnd(timer, episodeNumber, onTurnOff = { onStart(0) })
    if (isDialogShown) {
        TimePickerDialog(
            remainingTime = (timer as? SleepTimer.Time)?.secondsLeft ?: 0,
            onDismissRequest = { isDialogShown = false },
            onTimeSelect = onStart,
        )
    }
}

@Composable
private fun TimerChip(text: String, isSelected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = isSelected, onClick = onClick, label = { Text(text = text) })
}

/** Says when the player stops, with a button to let it play on. */
@Composable
private fun SleepTimerEnd(timer: SleepTimer, episodeNumber: Double?, onTurnOff: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, top = 4.dp, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Timer,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.accent,
        )
        Text(
            text = when (timer) {
                is SleepTimer.Time -> stringResource(
                    TLMR.strings.sleep_timer_stops_at,
                    timeText(timer.endsAt.toLocalDateTime(TimeZone.currentSystemDefault()).time),
                )

                SleepTimer.EndOfEpisode -> if (episodeNumber != null && episodeNumber >= 0) {
                    stringResource(TLMR.strings.sleep_timer_stops_after, formatEpisodeNumber(episodeNumber))
                } else {
                    stringResource(TLMR.strings.sleep_timer_stops_after_this)
                }
            },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onTurnOff) { Text(text = stringResource(TLMR.strings.sleep_timer_turn_off)) }
    }
}

/** "15 min", "1.5 hours" */
@Composable
private fun durationText(minutes: Int): String {
    val locale = LocalLocale.current.platformLocale
    return remember(minutes, locale) {
        if (minutes < 60) {
            MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT)
                .format(Measure(minutes, MeasureUnit.MINUTE))
        } else {
            MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE)
                .format(Measure(minutes / 60.0, MeasureUnit.HOUR))
        }
    }
}

@Composable
private fun MoreChoiceRows(selectedDecoder: Decoder, onOpen: (MoreChoice) -> Unit) {
    val context = LocalContext.current
    val appGraph = remember(context) { context.appGraph }
    val anime4K by remember { appGraph.decoderPreferences.anime4K() }.collectAsState()
    val audioChannels by remember { appGraph.audioPreferences.audioChannels() }.collectAsState()
    val statisticsPage by remember { appGraph.advancedPlayerPreferences.playerStatisticsPage() }.collectAsState()

    MenuRow(
        icon = Icons.Outlined.Memory,
        title = stringResource(AYMR.strings.player_hwdec_mode),
        value = selectedDecoder.title,
        opensMore = true,
        onClick = { onOpen(MoreChoice.Decoding) },
    )
    MenuRow(
        icon = Icons.Outlined.AutoAwesome,
        title = stringResource(TLMR.strings.pref_anime4k),
        value = stringResource(anime4K.titleRes),
        opensMore = true,
        onClick = { onOpen(MoreChoice.Sharpness) },
    )
    MenuRow(
        icon = Icons.Outlined.SurroundSound,
        title = stringResource(AYMR.strings.pref_audio_channels),
        value = stringResource(audioChannels.titleRes),
        opensMore = true,
        onClick = { onOpen(MoreChoice.AudioChannels) },
    )
    MenuRow(
        icon = Icons.Outlined.BarChart,
        title = stringResource(AYMR.strings.player_sheets_stats_page_title),
        value = statisticsPageName(statisticsPage),
        opensMore = true,
        onClick = { onOpen(MoreChoice.Statistics) },
    )
}

@Composable
private fun DecodingChoice(selected: Decoder, onSelect: (Decoder) -> Unit, onBack: () -> Unit) {
    TrackSheetTitle(title = stringResource(AYMR.strings.player_hwdec_mode), onBack = onBack)
    Decoder.entries.minus(Decoder.Auto).forEach { decoder ->
        OptionRow(
            title = decoder.title,
            isSelected = decoder == selected,
            onClick = { onSelect(decoder) },
        )
    }
}

@Composable
private fun SharpnessChoice(mpv: MPV, onBack: () -> Unit) {
    val context = LocalContext.current
    val preference = remember(context) { context.appGraph.decoderPreferences.anime4K() }
    val anime4K by preference.collectAsState()
    TrackSheetTitle(title = stringResource(TLMR.strings.pref_anime4k), onBack = onBack)
    Anime4KMode.entries.forEach { mode ->
        OptionRow(
            title = stringResource(mode.titleRes),
            isSelected = mode == anime4K,
            onClick = {
                preference.set(mode)
                mpv.applyAnime4K(context, mode)
            },
        )
    }
    SheetNote(text = stringResource(TLMR.strings.pref_anime4k_summary))
}

@Composable
private fun AudioChannelsChoice(mpv: MPV, onBack: () -> Unit) {
    val context = LocalContext.current
    val preference = remember(context) { context.appGraph.audioPreferences.audioChannels() }
    val audioChannels by preference.collectAsState()
    TrackSheetTitle(title = stringResource(AYMR.strings.pref_audio_channels), onBack = onBack)
    AudioChannels.entries.forEach {
        OptionRow(
            title = stringResource(it.titleRes),
            isSelected = audioChannels == it,
            onClick = {
                preference.set(it)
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

@Composable
private fun StatisticsChoice(mpv: MPV, onBack: () -> Unit) {
    val context = LocalContext.current
    val preference = remember(context) { context.appGraph.advancedPlayerPreferences.playerStatisticsPage() }
    val statisticsPage by preference.collectAsState()
    TrackSheetTitle(title = stringResource(AYMR.strings.player_sheets_stats_page_title), onBack = onBack)
    repeat(STATISTICS_PAGES + 1) { page ->
        OptionRow(
            title = statisticsPageName(page),
            isSelected = statisticsPage == page,
            onClick = {
                if ((page == 0) xor (statisticsPage == 0)) {
                    mpv.command("script-binding", "stats/display-stats-toggle")
                }
                if (page != 0) {
                    mpv.command("script-binding", "stats/display-page-$page")
                }
                preference.set(page)
            },
        )
    }
}

/** @param page 0 if the statistics are off. */
@Composable
private fun statisticsPageName(page: Int): String = if (page == 0) {
    stringResource(AYMR.strings.player_sheets_tracks_off)
} else {
    stringResource(AYMR.strings.player_sheets_stats_page_chip, page)
}

@Composable
private fun CustomButtons(mpv: MPV, buttons: ImmutableList<CustomButton>) {
    Text(
        text = stringResource(AYMR.strings.player_sheets_custom_buttons_title),
        modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 6.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelLarge,
    )
    FlowRow(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        maxItemsInEachRow = Int.MAX_VALUE,
    ) {
        buttons.forEach { button ->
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

/**
 * @param value what is set now.
 * @param opensMore shows an arrow, as there are options behind it.
 */
@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    value: String? = null,
    opensMore: Boolean = false,
) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.accent,
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (value != null) {
            Text(
                text = value,
                modifier = Modifier.widthIn(max = 110.dp),
                color = secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (opensMore) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = secondary,
            )
        }
    }
}

@Composable
private fun OptionRow(title: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(20.dp)) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.accent,
                )
            }
        }
        Text(
            text = title,
            fontWeight = if (isSelected) FontWeight.SemiBold else null,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private const val STATISTICS_PAGES = 5
private val SLEEP_TIMER_MINUTES = listOf(15, 30, 45, 60, 90)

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
