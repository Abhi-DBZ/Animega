package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.vivvvek.seeker.Segment
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.player.PlayerLook
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import eu.kanade.tachiyomi.ui.player.controls.components.CurrentChapter
import eu.kanade.tachiyomi.ui.player.controls.components.ModernSeekBar
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.ImmutableList
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.abs

/** Keeps what is on it readable on any video. */
internal fun Modifier.playerBar(shape: Shape = CircleShape, alpha: Float = 0.55f): Modifier =
    clip(shape).background(Color.Black.copy(alpha = alpha))

/**
 * The way back and what is playing.
 *
 * @param isNarrow puts the names below the button, as there's no room next to it.
 */
@Composable
internal fun ModernTitle(
    look: PlayerLook,
    animeTitle: String,
    mediaTitle: String,
    isNarrow: Boolean,
    onTitleClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFloating = look == PlayerLook.Floating
    val names = @Composable {
        Column(
            modifier = Modifier
                .then(if (isFloating) Modifier.playerBar() else Modifier.clip(CircleShape))
                .clickable(onClick = onTitleClick)
                .heightIn(min = TopBarHeight)
                .padding(horizontal = if (isFloating) 18.dp else 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = animeTitle,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = mediaTitle,
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ControlsButton(
                icon = Icons.AutoMirrored.Default.ArrowBack,
                onClick = onBackClick,
                title = stringResource(MR.strings.action_bar_up_description),
                horizontalSpacing = TopBarSpacing,
                verticalSpacing = TopBarSpacing,
                modifier = if (isFloating) Modifier.playerBar() else Modifier,
            )
            if (!isNarrow) names()
        }
        if (isNarrow) names()
    }
}

/**
 * What is in the middle of the video: the buttons for the playback, or how far a swipe goes, or that it's loading.
 *
 * @param showButtons false while the other buttons are hidden too.
 */
@Composable
internal fun ModernMiddleControls(
    look: PlayerLook,
    playback: PlaybackButtons,
    showButtons: Boolean,
    isLoading: Boolean,
    gestureSeekAmount: Pair<Int, Int>?,
    modifier: Modifier = Modifier,
) {
    if (gestureSeekAmount != null) {
        Text(
            text = stringResource(
                AYMR.strings.player_gesture_seek_indicator,
                if (gestureSeekAmount.second >= 0) '+' else '-',
                Utils.prettyTime(abs(gestureSeekAmount.second)),
                Utils.prettyTime(gestureSeekAmount.first + gestureSeekAmount.second),
            ),
            modifier = modifier,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineMedium.copy(shadow = Shadow(Color.Black, blurRadius = 5f)),
        )
        return
    }
    val enter = fadeIn(playerControlsEnterAnimationSpec())
    val exit = fadeOut(playerControlsExitAnimationSpec())
    val hasBars = look == PlayerLook.Floating || look == PlayerLook.Panel
    val skipModifier = if (hasBars) Modifier.playerBar() else Modifier
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(visible = showButtons, enter = enter, exit = exit) {
            ControlsButton(
                icon = Icons.Filled.SkipPrevious,
                onClick = playback.onPrevious,
                title = stringResource(AYMR.strings.action_previous_episode),
                horizontalSpacing = 12.dp,
                verticalSpacing = 12.dp,
                iconSize = 24.dp,
                enabled = playback.hasPrevious,
                modifier = skipModifier,
            )
        }
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(56.dp))
        } else {
            AnimatedVisibility(visible = showButtons, enter = enter, exit = exit) {
                PlayButton(playback = playback, isFilled = look != PlayerLook.Classic)
            }
        }
        AnimatedVisibility(visible = showButtons, enter = enter, exit = exit) {
            ControlsButton(
                icon = Icons.Filled.SkipNext,
                onClick = playback.onNext,
                title = stringResource(AYMR.strings.action_next_episode),
                horizontalSpacing = 12.dp,
                verticalSpacing = 12.dp,
                iconSize = 24.dp,
                enabled = playback.hasNext,
                modifier = skipModifier,
            )
        }
    }
}

/** What the buttons for the playback do. */
internal class PlaybackButtons(
    val isPaused: Boolean,
    val hasPrevious: Boolean,
    val hasNext: Boolean,
    val onPlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
)

/** Where the video is. The seek bar changes it. */
internal class SeekState(
    val playerPosition: Float,
    val seekPosition: Float,
    val isGestureSeeking: Boolean,
    val isSeeking: Boolean,
    val duration: Float,
    val readAhead: Float,
    val chapters: ImmutableList<Segment>,
    /** Whether the second time counts down. */
    val showsRemaining: Boolean,
    val onToggleRemaining: () -> Unit,
    val onSeek: (Float) -> Unit,
    val onSeekFinished: (Float) -> Unit,
)

/** What the buttons at the bottom do. */
internal class BottomButtons(
    val speed: Float,
    /** Null if it isn't known or the user doesn't want to see it. */
    val chapter: Segment?,
    val isPipAvailable: Boolean,
    val isEpisodeOnline: Boolean,
    /** Whether subtitles, audio and quality are here, and the lock and picture in picture at the top instead. */
    val hasTracks: Boolean,
    val onSpeedChange: (Float) -> Unit,
    val onSpeedLongClick: () -> Unit,
    val onChapterClick: () -> Unit,
    val onLock: () -> Unit,
    val onRotate: () -> Unit,
    val onPip: () -> Unit,
    val onAspect: () -> Unit,
    val onSubtitles: () -> Unit,
    val onSubtitlesLongClick: () -> Unit,
    val onAudio: () -> Unit,
    val onAudioLongClick: () -> Unit,
    val onQuality: () -> Unit,
)

/**
 * One bar with the seek bar and the buttons. In portrait the buttons are below the seek bar.
 *
 * @param showButtons false while only the seek bar is shown, like during a swipe.
 * @param skipButton skips the opening, or something else the user chose. It can be empty.
 */
@Composable
internal fun ModernBottomControls(
    look: PlayerLook,
    seek: SeekState,
    buttons: BottomButtons,
    isPaused: Boolean,
    showButtons: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    skipButton: @Composable () -> Unit,
) {
    var draggedPosition by remember { mutableFloatStateOf(0f) }
    val position = when {
        seek.isGestureSeeking -> seek.seekPosition
        seek.isSeeking -> draggedPosition
        else -> seek.playerPosition
    }.coerceIn(0f, seek.duration.coerceAtLeast(0f))
    val seekBar = @Composable { barModifier: Modifier ->
        TimedSeekBar(
            position = position,
            seek = seek,
            onValueChange = {
                draggedPosition = it
                seek.onSeek(it)
            },
            onValueChangeFinished = { seek.onSeekFinished(draggedPosition) },
            isWavy = look == PlayerLook.Wave,
            isMoving = !isPaused && !seek.isSeeking && !reduceMotion,
            modifier = barModifier,
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isNarrow = maxWidth < NarrowWidth
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showButtons) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (buttons.chapter != null) {
                            CurrentChapter(chapter = buttons.chapter, onClick = buttons.onChapterClick)
                        }
                    }
                    skipButton()
                }
            }
            val barModifier = Modifier.fillMaxWidth().then(look.barModifier())
            if (!showButtons) {
                seekBar(barModifier)
            } else if (isNarrow) {
                Column(modifier = barModifier) {
                    seekBar(Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BarButtons(buttons = buttons)
                    }
                }
            } else {
                Row(modifier = barModifier, verticalAlignment = Alignment.CenterVertically) {
                    seekBar(Modifier.weight(1f).padding(horizontal = 4.dp))
                    BarButtons(buttons = buttons)
                }
            }
        }
    }
}

private fun PlayerLook.barModifier(): Modifier = when (this) {
    PlayerLook.Floating -> Modifier.playerBar(RoundedCornerShape(26.dp)).padding(horizontal = 6.dp)
    PlayerLook.Panel -> Modifier.playerBar(RoundedCornerShape(16.dp), alpha = 0.8f).padding(horizontal = 6.dp)
    PlayerLook.Classic, PlayerLook.Wave -> Modifier
}

@Composable
private fun PlayButton(playback: PlaybackButtons, isFilled: Boolean) {
    val clickEvent = LocalPlayerButtonsClickEvent.current
    val icon = AnimatedImageVector.animatedVectorResource(R.drawable.anim_play_to_pause)
    Surface(
        onClick = {
            clickEvent()
            playback.onPlayPause()
        },
        modifier = Modifier.size(width = 72.dp, height = 56.dp),
        shape = RoundedCornerShape(22.dp),
        color = if (isFilled) MaterialTheme.colorScheme.primary else Color.Transparent,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = rememberAnimatedVectorPainter(icon, !playback.isPaused),
                contentDescription = stringResource(
                    if (playback.isPaused) TLMR.strings.cast_play else TLMR.strings.cast_pause,
                ),
                modifier = Modifier.size(32.dp),
                colorFilter = ColorFilter.tint(
                    if (isFilled) MaterialTheme.colorScheme.onPrimary else Color.White,
                ),
            )
        }
    }
}

/** The buttons that make room for the tracks in the bar. */
@Composable
internal fun PanelTopButtons(isPipAvailable: Boolean, onLock: () -> Unit, onPip: () -> Unit) {
    ControlsButton(
        icon = Icons.Default.LockOpen,
        onClick = onLock,
        title = stringResource(TLMR.strings.player_button_lock),
        horizontalSpacing = TopBarSpacing,
        verticalSpacing = TopBarSpacing,
    )
    if (isPipAvailable) {
        ControlsButton(
            icon = Icons.Default.PictureInPictureAlt,
            onClick = onPip,
            title = stringResource(TLMR.strings.player_button_pip),
            horizontalSpacing = TopBarSpacing,
            verticalSpacing = TopBarSpacing,
        )
    }
}

/** The seek bar between how far the video is and how long it is. */
@Composable
private fun TimedSeekBar(
    position: Float,
    seek: SeekState,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    isWavy: Boolean,
    isMoving: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimeText(text = Utils.prettyTime(position.toInt()))
        ModernSeekBar(
            position = position,
            duration = seek.duration,
            readAhead = seek.readAhead,
            chapters = seek.chapters,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            modifier = Modifier.weight(1f),
            isWavy = isWavy,
            isMoving = isMoving,
        )
        TimeText(text = seek.endTime(position), onClick = seek.onToggleRemaining)
    }
}

private fun SeekState.endTime(position: Float): String {
    return if (showsRemaining) {
        Utils.prettyTime((position - duration).toInt(), true)
    } else {
        Utils.prettyTime(duration.toInt())
    }
}

@Composable
private fun TimeText(text: String, onClick: (() -> Unit)? = null) {
    val clickEvent = LocalPlayerButtonsClickEvent.current
    Text(
        text = text,
        modifier = Modifier
            .clip(CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        clickEvent()
                        onClick()
                    }
                } else {
                    Modifier
                },
            )
            .widthIn(min = 48.dp)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        color = Color.White,
        textAlign = TextAlign.Center,
        maxLines = 1,
        style = MaterialTheme.typography.labelLarge,
    )
}

@Composable
private fun BarButtons(buttons: BottomButtons) {
    val spacing = 11.dp
    SpeedButton(
        speed = buttons.speed,
        onSpeedChange = buttons.onSpeedChange,
        onLongClick = buttons.onSpeedLongClick,
        horizontalSpacing = spacing,
    )
    if (!buttons.hasTracks) {
        ControlsButton(
            icon = Icons.Default.LockOpen,
            onClick = buttons.onLock,
            title = stringResource(TLMR.strings.player_button_lock),
            horizontalSpacing = spacing,
        )
    }
    ControlsButton(
        icon = Icons.Default.ScreenRotation,
        onClick = buttons.onRotate,
        title = stringResource(TLMR.strings.player_button_rotate),
        horizontalSpacing = spacing,
    )
    if (!buttons.hasTracks && buttons.isPipAvailable) {
        ControlsButton(
            icon = Icons.Default.PictureInPictureAlt,
            onClick = buttons.onPip,
            title = stringResource(TLMR.strings.player_button_pip),
            horizontalSpacing = spacing,
        )
    }
    ControlsButton(
        icon = Icons.Default.AspectRatio,
        onClick = buttons.onAspect,
        title = stringResource(TLMR.strings.player_button_aspect),
        horizontalSpacing = spacing,
    )
    if (buttons.hasTracks) TrackButtons(buttons = buttons, spacing = spacing)
}

@Composable
private fun TrackButtons(buttons: BottomButtons, spacing: Dp) {
    ControlsButton(
        icon = Icons.Default.Subtitles,
        onClick = buttons.onSubtitles,
        onLongClick = buttons.onSubtitlesLongClick,
        title = stringResource(AYMR.strings.pref_player_subtitle),
        horizontalSpacing = spacing,
    )
    ControlsButton(
        icon = Icons.Default.Audiotrack,
        onClick = buttons.onAudio,
        onLongClick = buttons.onAudioLongClick,
        title = stringResource(AYMR.strings.pref_player_audio),
        horizontalSpacing = spacing,
    )
    if (buttons.isEpisodeOnline) {
        ControlsButton(
            icon = Icons.Default.HighQuality,
            onClick = buttons.onQuality,
            onLongClick = buttons.onQuality,
            title = stringResource(TLMR.strings.cast_quality),
            horizontalSpacing = spacing,
        )
    }
}

/** Below it the seek bar needs a line of its own, like in portrait. */
private val NarrowWidth = 600.dp

/** From this width of the screen on the tracks fit into the bar of [PlayerLook.Panel]. */
internal const val PANEL_MIN_WIDTH_DP = 680

private val TopBarHeight = 44.dp

/** Around the icons at the top, which makes the buttons as high as [TopBarHeight]. */
internal val TopBarSpacing = 12.dp
