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

package eu.kanade.presentation.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.components.material.padding
import kotlin.math.roundToInt

/**
 * A slider between its name and its value.
 *
 * @param isCentered fills the slider from the middle, for values that go both ways.
 */
@Composable
fun SliderItem(
    label: String,
    value: Int,
    valueText: String,
    onChange: (Int) -> Unit,
    max: Int,
    modifier: Modifier = Modifier,
    min: Int = 0,
    isCentered: Boolean = false,
    colors: SliderColors = SliderDefaults.colors(),
    icon: @Composable (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    SliderRow(
        label = label,
        value = value.toFloat(),
        valueText = valueText,
        onChange = {
            val newValue = it.roundToInt()
            if (newValue != value) {
                onChange(newValue)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        },
        range = min.toFloat()..max.toFloat(),
        isCentered = isCentered,
        colors = colors,
        modifier = modifier,
        icon = icon,
    )
}

@Composable
fun SliderItem(
    label: String,
    value: Float,
    valueText: String,
    onChange: (Float) -> Unit,
    max: Float,
    modifier: Modifier = Modifier,
    min: Float = 0f,
    icon: @Composable (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    SliderRow(
        label = label,
        value = value,
        valueText = valueText,
        onChange = {
            if (it != value) {
                onChange(it)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        },
        range = min..max,
        isCentered = false,
        colors = SliderDefaults.colors(),
        modifier = modifier,
        icon = icon,
    )
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    valueText: String,
    onChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    isCentered: Boolean,
    colors: SliderColors,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
) {
    val state = key(range) { rememberSliderState(value = value, trackRange = range) }
    state.value = value
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MaterialTheme.padding.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        icon?.invoke()
        Text(
            text = label,
            modifier = Modifier.weight(0.45f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )
        Slider(
            state = state,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            colors = colors,
            track = {
                if (isCentered) {
                    SliderDefaults.CenteredTrack(sliderState = it, colors = colors)
                } else {
                    SliderDefaults.Track(sliderState = it, colors = colors)
                }
            },
        )
        Text(
            text = valueText,
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .widthIn(min = 52.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            textAlign = TextAlign.Center,
            maxLines = 1,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
