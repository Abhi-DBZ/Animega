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

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.alpha
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.player.settings.SubtitleAssOverride
import eu.kanade.tachiyomi.ui.player.settings.SubtitleJustification
import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import `is`.xyz.mpv.MPV
import tachiyomi.core.common.preference.Preference
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR

enum class SubtitlesBorderStyle(
    val value: String,
    val titleRes: StringResource,
) {
    OutlineAndShadow("outline-and-shadow", AYMR.strings.player_sheets_subtitles_border_style_outline_and_shadow),
    OpaqueBox("opaque-box", AYMR.strings.player_sheets_subtitles_border_style_opaque_box),
    BackgroundBox("background-box", AYMR.strings.player_sheets_subtitles_border_style_background_box),
}

enum class SubColorType(val titleRes: StringResource) {
    Text(AYMR.strings.player_sheets_subtitles_color_text),
    Border(AYMR.strings.player_sheets_subtitles_color_border),
    Background(AYMR.strings.player_sheets_subtitles_color_background),
}

/** A ready look, which sets everything but the font and its size. */
internal enum class SubtitlePreset(
    val titleRes: StringResource,
    val textColor: Int = Color.White.toArgb(),
    val backgroundColor: Int = Color.Transparent.toArgb(),
    val borderStyle: SubtitlesBorderStyle = SubtitlesBorderStyle.OutlineAndShadow,
    val borderSize: Int = 3,
    val shadowOffset: Int = 0,
    val isBold: Boolean = false,
) {
    Classic(TLMR.strings.subtitle_look_classic),
    Yellow(TLMR.strings.subtitle_look_yellow, textColor = 0xFFFFEB3B.toInt()),
    Box(
        TLMR.strings.subtitle_look_box,
        backgroundColor = 0xB3000000.toInt(),
        borderStyle = SubtitlesBorderStyle.BackgroundBox,
        borderSize = 0,
        shadowOffset = BOX_PADDING,
    ),
    Bold(TLMR.strings.subtitle_look_bold, borderSize = 4, isBold = true),
}

/** Changes how the subtitles look, in the preferences and in the video that plays. */
internal class SubtitleLook(private val mpv: MPV, preferences: SubtitlePreferences) {
    val font = preferences.subtitleFont()
    val fontSize = preferences.subtitleFontSize()
    val fontScale = preferences.subtitleFontScale()
    val isBold = preferences.boldSubtitles()
    val isItalic = preferences.italicSubtitles()
    val borderSize = preferences.subtitleBorderSize()
    val borderStyle = preferences.borderStyleSubtitles()
    val shadowOffset = preferences.shadowOffsetSubtitles()
    val textColor = preferences.textColorSubtitles()
    val borderColor = preferences.borderColorSubtitles()
    val backgroundColor = preferences.backgroundColorSubtitles()
    val position = preferences.subtitlePos()
    val justification = preferences.subtitleJustification()
    val assOverride = preferences.overrideSubsASS()

    fun setFont(value: String) {
        font.set(value)
        mpv.setPropertyString("sub-font", value)
    }

    fun setFontSize(value: Int) {
        fontSize.set(value)
        mpv.setPropertyInt("sub-font-size", value)
    }

    fun setFontScale(value: Float) {
        fontScale.set(value)
        mpv.setPropertyDouble("sub-scale", value.toDouble())
    }

    fun setBold(value: Boolean) {
        isBold.set(value)
        mpv.setPropertyBoolean("sub-bold", value)
    }

    fun setItalic(value: Boolean) {
        isItalic.set(value)
        mpv.setPropertyBoolean("sub-italic", value)
    }

    fun setBorderSize(value: Int) {
        borderSize.set(value)
        mpv.setPropertyInt("sub-outline-size", value)
    }

    fun setBorderStyle(value: SubtitlesBorderStyle) {
        borderStyle.set(value)
        mpv.setPropertyString("sub-border-style", value.value)
    }

    fun setShadowOffset(value: Int) {
        // The shadow has the color of the background, so it can't be seen without one
        if (borderStyle.get() != SubtitlesBorderStyle.BackgroundBox) {
            if (value > 0 && backgroundColor.get().alpha == 0) {
                setBackgroundColor(SHADOW_COLOR)
            } else if (value == 0 && backgroundColor.get() == SHADOW_COLOR) {
                setBackgroundColor(backgroundColor.defaultValue())
            }
        }
        applyShadowOffset(value)
    }

    fun colorOf(type: SubColorType): Preference<Int> = when (type) {
        SubColorType.Text -> textColor
        SubColorType.Border -> borderColor
        SubColorType.Background -> backgroundColor
    }

    /** A background needs a style that draws a box for it, so this switches to one if necessary. */
    fun setColor(type: SubColorType, value: Int) {
        when (type) {
            SubColorType.Text -> {
                textColor.set(value)
                mpv.setPropertyString("sub-color", value.toColorHexString())
            }

            SubColorType.Border -> {
                borderColor.set(value)
                mpv.setPropertyString("sub-outline-color", value.toColorHexString())
            }

            SubColorType.Background -> {
                setBackgroundColor(value)
                if (value.alpha > 0 && borderStyle.get() == SubtitlesBorderStyle.OutlineAndShadow) {
                    setBorderStyle(SubtitlesBorderStyle.BackgroundBox)
                    applyShadowOffset(shadowOffset.get().coerceAtLeast(BOX_PADDING))
                } else if (value.alpha == 0 && borderStyle.get() == SubtitlesBorderStyle.BackgroundBox) {
                    setBorderStyle(SubtitlesBorderStyle.OutlineAndShadow)
                    applyShadowOffset(0)
                }
            }
        }
    }

    fun setPosition(value: Int) {
        position.set(value)
        mpv.setPropertyInt("sub-pos", value)
    }

    fun setJustification(value: SubtitleJustification) {
        justification.set(value)
        mpv.setPropertyBoolean("sub-ass-justify", value != SubtitleJustification.Auto)
        mpv.setPropertyString("sub-justify", value.value)
    }

    fun setAssOverride(value: SubtitleAssOverride) {
        assOverride.set(value)
        mpv.setPropertyString("sub-ass-override", value.value)
        mpv.setPropertyBoolean("sub-ass-justify", value != SubtitleAssOverride.No)
    }

    fun setPreset(preset: SubtitlePreset) {
        setBold(preset.isBold)
        setBorderSize(preset.borderSize)
        setBorderStyle(preset.borderStyle)
        applyShadowOffset(preset.shadowOffset)
        setColor(SubColorType.Text, preset.textColor)
        setColor(SubColorType.Border, borderColor.defaultValue())
        setBackgroundColor(preset.backgroundColor)
    }

    fun resetStyle() {
        setPreset(SubtitlePreset.Classic)
        setItalic(isItalic.defaultValue())
        setFont(font.defaultValue())
        setFontSize(fontSize.defaultValue())
    }

    fun resetColors() {
        SubColorType.entries.forEach { setColor(it, colorOf(it).defaultValue()) }
    }

    fun resetPosition() {
        setPosition(position.defaultValue())
        setFontScale(fontScale.defaultValue())
        setJustification(justification.defaultValue())
        setAssOverride(assOverride.defaultValue())
    }

    private fun applyShadowOffset(value: Int) {
        shadowOffset.set(value)
        mpv.setPropertyInt("sub-shadow-offset", value)
    }

    private fun setBackgroundColor(value: Int) {
        backgroundColor.set(value)
        mpv.setPropertyString("sub-back-color", value.toColorHexString())
    }
}

@OptIn(ExperimentalStdlibApi::class)
fun Int.toColorHexString() = "#" + this.toHexString().uppercase()

/** With a box the shadow offset is how far it reaches around the text. */
private const val BOX_PADDING = 4

private const val SHADOW_COLOR = 0x99000000.toInt()
