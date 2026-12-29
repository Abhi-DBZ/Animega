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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.SheetRow
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.tachiyomi.ui.player.PlayerViewModel.VideoTrack
import kotlinx.collections.immutable.ImmutableList
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** @param track a row with the shape it has in the group of all tracks. */
@Composable
fun <T> GenericTracksSheet(
    tracks: ImmutableList<T>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissEvent: Boolean = false,
    header: @Composable () -> Unit = {},
    track: @Composable (T, Shape) -> Unit = { _, _ -> },
    footer: @Composable () -> Unit = {},
) {
    PlayerSheet(onDismissRequest, dismissEvent = dismissEvent) {
        Column(modifier) {
            header()
            LazyColumn(contentPadding = PaddingValues(bottom = MaterialTheme.padding.medium)) {
                itemsIndexed(tracks) { index, item ->
                    track(item, groupedRowShape(isFirst = index == 0, isLast = index == tracks.lastIndex))
                }
                item {
                    footer()
                }
            }
        }
    }
}

@Composable
fun AddTrackRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetRow(
        title = title,
        shape = groupedRowShape(isFirst = true, isLast = true),
        onClick = onClick,
        modifier = modifier.padding(bottom = 6.dp),
        icon = Icons.Default.Add,
        minHeight = PlayerSheetRowHeight,
    )
}

@Composable
fun getTrackTitle(track: VideoTrack): String {
    return when {
        track.id == -1 -> {
            track.name
        }

        track.language.isNullOrBlank() && track.name.isNotBlank() -> {
            stringResource(AYMR.strings.player_sheets_track_title_wo_lang, track.id, track.name)
        }

        !track.language.isNullOrBlank() && track.name.isNotBlank() -> {
            stringResource(AYMR.strings.player_sheets_track_title_w_lang, track.id, track.name, track.language)
        }

        !track.language.isNullOrBlank() && track.name.isBlank() -> {
            stringResource(AYMR.strings.player_sheets_track_lang_wo_title, track.id, track.language)
        }

        else -> stringResource(AYMR.strings.player_sheets_track_title_wo_lang, track.id, track.name)
    }
}

/** @param onBack shows a button for it, if the sheet was at something else before. */
@Composable
fun TrackSheetTitle(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = if (onBack == null) 20.dp else 8.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
            .heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            SheetIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                label = stringResource(MR.strings.action_bar_up_description),
                onClick = onBack,
            )
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
        actions()
    }
}

/** A small button next to the title of a sheet, or in one of its rows. */
@Composable
fun SheetIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, modifier = modifier.size(36.dp), enabled = enabled) {
        Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(20.dp))
    }
}

/** The height of the rows in the sheets of the player. */
internal val PlayerSheetRowHeight = 44.dp

/** Something to know about what is above it. */
@Composable
fun SheetNote(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
