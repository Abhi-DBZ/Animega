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

import android.content.res.Configuration.ORIENTATION_LANDSCAPE
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.PillTabRow
import eu.kanade.tachiyomi.ui.player.controls.CARDS_MAX_WIDTH
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.SheetIconButton
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.TrackSheetTitle
import eu.kanade.tachiyomi.ui.player.controls.panelCardsColors
import `is`.xyz.mpv.MPV
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.i18n.stringResource

private enum class SubtitleSettingsTab(val titleRes: StringResource) {
    Style(TLMR.strings.subtitle_look_style),
    Colors(AYMR.strings.player_sheets_sub_colors_title),
    Position(AYMR.strings.player_sheets_sub_position),
}

/** How the subtitles look. It leaves the video in sight, where each change shows at once. */
@Composable
fun SubtitleSettingsPanel(
    mpv: MPV,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismissRequest)
    val context = LocalContext.current
    val look = remember(mpv) { SubtitleLook(mpv, context.appGraph.subtitlePreferences) }
    var tab by rememberSaveable { mutableStateOf(SubtitleSettingsTab.Style) }
    val isLandscape = LocalConfiguration.current.orientation == ORIENTATION_LANDSCAPE

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(12.dp),
        contentAlignment = if (isLandscape) Alignment.CenterEnd else Alignment.BottomCenter,
    ) {
        Card(
            modifier = if (isLandscape) {
                Modifier
                    .width(340.dp)
                    .fillMaxHeight()
            } else {
                Modifier
                    .widthIn(max = CARDS_MAX_WIDTH)
                    .fillMaxWidth()
                    .fillMaxHeight(PORTRAIT_HEIGHT)
            },
            shape = MaterialTheme.shapes.extraLarge,
            colors = panelCardsColors(),
        ) {
            TrackSheetTitle(title = stringResource(AYMR.strings.player_sheets_subtitles_settings_title)) {
                TextButton(
                    onClick = {
                        when (tab) {
                            SubtitleSettingsTab.Style -> look.resetStyle()
                            SubtitleSettingsTab.Colors -> look.resetColors()
                            SubtitleSettingsTab.Position -> look.resetPosition()
                        }
                    },
                ) {
                    Text(text = stringResource(MR.strings.action_reset))
                }
                SheetIconButton(
                    icon = Icons.Default.Close,
                    label = stringResource(MR.strings.action_close),
                    onClick = onDismissRequest,
                )
            }
            PillTabRow(
                tabCount = SubtitleSettingsTab.entries.size,
                selectedIndex = tab.ordinal,
                onSelect = { tab = SubtitleSettingsTab.entries[it] },
            ) {
                Text(text = stringResource(SubtitleSettingsTab.entries[it].titleRes), maxLines = 1)
            }
            key(tab) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                ) {
                    when (tab) {
                        SubtitleSettingsTab.Style -> SubtitleStylePage(look)
                        SubtitleSettingsTab.Colors -> SubtitleColorsPage(look)
                        SubtitleSettingsTab.Position -> SubtitlePositionPage(look)
                    }
                }
            }
        }
    }
}

/** How much of the screen the panel takes in portrait, so that the video stays in sight. */
private const val PORTRAIT_HEIGHT = 0.5f
