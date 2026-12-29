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

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import eu.kanade.presentation.components.SheetRow
import eu.kanade.tachiyomi.ui.player.PlayerViewModel.VideoTrack
import kotlinx.collections.immutable.ImmutableList
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun SubtitlesSheet(
    tracks: ImmutableList<VideoTrack>,
    selectedTracks: ImmutableList<Int>,
    onSelect: (Int) -> Unit,
    onAddSubtitle: () -> Unit,
    onOpenSubtitleSettings: () -> Unit,
    onOpenSubtitleDelay: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GenericTracksSheet(
        tracks = tracks,
        onDismissRequest = onDismissRequest,
        header = {
            TrackSheetTitle(
                title = stringResource(AYMR.strings.pref_player_subtitle),
                actions = {
                    SheetIconButton(
                        icon = Icons.Default.Palette,
                        label = stringResource(AYMR.strings.player_sheets_track_palette),
                        onClick = onOpenSubtitleSettings,
                    )
                    SheetIconButton(
                        icon = Icons.Default.MoreTime,
                        label = stringResource(AYMR.strings.player_sheets_track_delay),
                        onClick = onOpenSubtitleDelay,
                    )
                },
            )
            AddTrackRow(
                title = stringResource(AYMR.strings.player_sheets_add_ext_sub),
                onClick = onAddSubtitle,
            )
        },
        track = { track, shape ->
            SubtitleTrackRow(
                title = getTrackTitle(track),
                selected = selectedTracks.indexOf(track.id),
                shape = shape,
                onClick = { onSelect(track.id) },
            )
        },
        footer = {
            SheetNote(text = stringResource(AYMR.strings.player_sheets_subtitles_footer_secondary_sid_no_styles))
        },
        modifier = modifier,
    )
}

@Composable
fun SubtitleTrackRow(
    title: String,
    selected: Int, // -1 unselected, otherwise return 0 and 1 for the selected indices
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetRow(
        title = title,
        shape = shape,
        onClick = onClick,
        modifier = modifier,
        minHeight = PlayerSheetRowHeight,
        isSelected = selected > -1,
        role = Role.Checkbox,
        trailing = {
            if (selected > -1) Text(text = "#${selected + 1}", fontWeight = FontWeight.Bold)
        },
    )
}
