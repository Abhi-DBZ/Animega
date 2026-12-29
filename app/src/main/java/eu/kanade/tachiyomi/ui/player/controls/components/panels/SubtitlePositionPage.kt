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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.browse.components.CheckFilterChip
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.presentation.player.components.SliderItem
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.toFixed
import eu.kanade.tachiyomi.ui.player.settings.SubtitleAssOverride
import eu.kanade.tachiyomi.ui.player.settings.SubtitleJustification
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Composable
internal fun ColumnScope.SubtitlePositionPage(look: SubtitleLook) {
    val position by look.position.collectAsState()
    val scale by look.fontScale.collectAsState()
    val justification by look.justification.collectAsState()
    val assOverride by look.assOverride.collectAsState()

    SliderItem(
        label = stringResource(AYMR.strings.player_sheets_sub_position),
        value = position,
        valueText = position.toString(),
        onChange = look::setPosition,
        max = 150,
    )
    SliderItem(
        label = stringResource(AYMR.strings.player_sheets_sub_scale),
        value = scale,
        valueText = scale.toFixed(2).toString(),
        onChange = look::setFontScale,
        max = 5f,
    )
    Text(
        text = stringResource(TLMR.strings.subtitle_look_alignment),
        modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 2.dp),
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelLarge,
    )
    FlowRow(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        alignments.forEach { (option, labelRes) ->
            CheckFilterChip(
                label = stringResource(labelRes),
                checked = option == justification,
                onClick = { look.setJustification(option) },
            )
        }
    }
    MenuRow(
        title = stringResource(AYMR.strings.player_sheets_sub_override_ass),
        options = SubtitleAssOverride.entries,
        selected = assOverride,
        optionText = { stringResource(it.titleRes) },
        onSelect = look::setAssOverride,
        shape = groupedRowShape(isFirst = true, isLast = true),
    )
}

private val alignments: List<Pair<SubtitleJustification, StringResource>> = listOf(
    SubtitleJustification.Auto to MR.strings.zoom_start_automatic,
    SubtitleJustification.Left to MR.strings.zoom_start_left,
    SubtitleJustification.Center to MR.strings.zoom_start_center,
    SubtitleJustification.Right to MR.strings.zoom_start_right,
)
