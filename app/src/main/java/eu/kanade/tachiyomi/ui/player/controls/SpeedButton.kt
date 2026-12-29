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

package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import eu.kanade.tachiyomi.ui.player.controls.components.PlaybackSpeedDropdown
import mihon.app.di.appGraph
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

/** Opens a small slider for the speed above it. */
@Composable
internal fun SpeedButton(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    onLongClick: () -> Unit,
    horizontalSpacing: Dp,
    verticalSpacing: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val playerPreferences = remember { context.appGraph.playerPreferences }
    var isMenuExpanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        ControlsButton(
            text = stringResource(AYMR.strings.player_speed, speed),
            onClick = { isMenuExpanded = true },
            onLongClick = onLongClick,
            horizontalSpacing = horizontalSpacing,
            verticalSpacing = verticalSpacing,
        )
        PlaybackSpeedDropdown(
            expanded = isMenuExpanded,
            speed = speed,
            onSpeedChange = {
                onSpeedChange(it)
                playerPreferences.playerSpeed().set(it)
            },
            onDismissRequest = { isMenuExpanded = false },
        )
    }
}
