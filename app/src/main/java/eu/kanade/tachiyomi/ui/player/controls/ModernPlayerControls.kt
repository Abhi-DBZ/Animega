package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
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
internal fun Modifier.playerBar(shape: Shape = CircleShape): Modifier =
    clip(shape).background(Color.Black.copy(alpha = 0.55f))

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
                .heightIn(min = 52.dp)
                .padding(horizontal = if (isFloating) 20.dp else 8.dp, vertical = 6.dp),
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
                modifier = if (isFloating) Modifier.playerBar() else Modifier,
            )
            if (!isNarrow) names()
        }
        if (isNarrow) names()
    }
}

/**
 * What is in the middle of the video: the play button, or how far a swipe goes, or that it's loading.
 *
 * @param showButtons false if they are in the panel at the bottom.
 */
@Composable
internal fun ModernMiddleControls(
    look: PlayerLook,
    showButtons: Boolean,
    playback: PlaybackButtons,
    isLoading: Boolean,
    gestureSeekAmount: Pair<Int, Int>?,
    enter: EnterTransition,
    exit: ExitTransition,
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
    val buttonModifier = if (look == PlayerLook.Floating) Modifier.playerBar() else Modifier
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(visible = showButtons, enter = enter, exit = exit) {
            PreviousButton(playback = playback, modifier = buttonModifier)
        }
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(64.dp))
        } else {
            AnimatedVisibility(visible = showButtons, enter = enter, exit = exit) {
                PlayButton(
                    playback = playback,
                    size = if (look == PlayerLook.Floating) DpSize(76.dp, 64.dp) else DpSize(92.dp, 60.dp),
                    corner = if (look == PlayerLook.Floating) 24.dp else 30.dp,
                )
            }
        }
        AnimatedVisibility(visible = showButtons, enter = enter, exit = exit) {
            NextButton(playback = playback, modifier = buttonModifier)
        }
    }
}

/** What the buttons for the playback do, wherever they are. */
internal class PlaybackButtons(
    val isPaused: Boolean,
    val hasPrevious: Boolean,
    val hasNext: Boolean,
    val onPlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
)

@Composable
private fun PreviousButton(playback: PlaybackButtons, modifier: Modifier = Modifier) {
    ControlsButton(
        icon = Icons.Filled.SkipPrevious,
        onClick = playback.onPrevious,
        title = stringResource(AYMR.strings.action_previous_episode),
        iconSize = 24.dp,
        enabled = playback.hasPrevious,
        modifier = modifier,
    )
}

@Composable
private fun NextButton(playback: PlaybackButtons, modifier: Modifier = Modifier) {
    ControlsButton(
        icon = Icons.Filled.SkipNext,
        onClick = playback.onNext,
        title = stringResource(AYMR.strings.action_next_episode),
        iconSize = 24.dp,
        enabled = playback.hasNext,
        modifier = modifier,
    )
}

@Composable
private fun PlayButton(playback: PlaybackButtons, size: DpSize, corner: Dp) {
    val clickEvent = LocalPlayerButtonsClickEvent.current
    val icon = AnimatedImageVector.animatedVectorResource(R.drawable.anim_play_to_pause)
    Surface(
        onClick = {
            clickEvent()
            playback.onPlayPause()
        },
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(corner),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = rememberAnimatedVectorPainter(icon, !playback.isPaused),
                contentDescription = stringResource(
                    if (playback.isPaused) TLMR.strings.cast_play else TLMR.strings.cast_pause,
                ),
                modifier = Modifier.size(32.dp),
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimary),
            )
        }
    }
}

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
 * The seek bar with the buttons around it.
 *
 * @param showButtons false while only the seek bar is shown, like during a swipe.
 * @param skipButton skips the opening, or something else the user chose. It can be empty.
 */
@Composable
internal fun ModernBottomControls(
    look: PlayerLook,
    seek: SeekState,
    buttons: BottomButtons,
    playback: PlaybackButtons,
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
        ModernSeekBar(
            position = position,
            duration = seek.duration,
            readAhead = seek.readAhead,
            chapters = seek.chapters,
            onValueChange = {
                draggedPosition = it
                seek.onSeek(it)
            },
            onValueChangeFinished = { seek.onSeekFinished(draggedPosition) },
            modifier = barModifier,
            isWavy = look == PlayerLook.Wave,
            isMoving = !playback.isPaused && !seek.isSeeking && !reduceMotion,
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val width = maxWidth
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (look) {
                PlayerLook.Panel -> {
                    if (showButtons) Box(modifier = Modifier.align(Alignment.End)) { skipButton() }
                    Column(
                        modifier = Modifier
                            .playerBar(RoundedCornerShape(28.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        TimedSeekBar(position = position, seek = seek, seekBar = seekBar)
                        if (showButtons) PanelButtons(buttons = buttons, playback = playback, width = width)
                    }
                }

                PlayerLook.Wave -> {
                    WaveTimes(
                        position = position,
                        seek = seek,
                        chapter = buttons.chapter,
                        onChapterClick = buttons.onChapterClick,
                        skipButton = { if (showButtons) skipButton() },
                    )
                    seekBar(Modifier.padding(horizontal = 8.dp))
                    if (showButtons) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LeftButtons(buttons = buttons)
                            Spacer(modifier = Modifier.weight(1f))
                            RightButtons(buttons = buttons)
                        }
                    }
                }

                else -> {
                    if (showButtons) {
                        val isNarrow = width < NarrowWidth
                        if (isNarrow) Box(modifier = Modifier.align(Alignment.End)) { skipButton() }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.weight(1f)) {
                                Row(modifier = Modifier.playerBar(), verticalAlignment = Alignment.CenterVertically) {
                                    LeftButtons(buttons = buttons)
                                    if (buttons.chapter != null && !isNarrow) {
                                        CurrentChapter(
                                            chapter = buttons.chapter,
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .padding(end = 10.dp),
                                            onClick = buttons.onChapterClick,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.size(8.dp))
                            if (!isNarrow) skipButton()
                            Row(modifier = Modifier.playerBar()) { RightButtons(buttons = buttons) }
                        }
                    }
                    Box(modifier = Modifier.playerBar()) {
                        TimedSeekBar(position = position, seek = seek, seekBar = seekBar)
                    }
                }
            }
        }
    }
}

/** The buttons that have no place in the panel. */
@Composable
internal fun PanelTopButtons(isPipAvailable: Boolean, onLock: () -> Unit, onPip: () -> Unit) {
    ControlsButton(
        icon = Icons.Default.LockOpen,
        onClick = onLock,
        title = stringResource(TLMR.strings.player_button_lock),
        horizontalSpacing = 12.dp,
    )
    if (isPipAvailable) {
        ControlsButton(
            icon = Icons.Default.PictureInPictureAlt,
            onClick = onPip,
            title = stringResource(TLMR.strings.player_button_pip),
            horizontalSpacing = 12.dp,
        )
    }
}

/** The seek bar between how far the video is and how long it is. */
@Composable
private fun TimedSeekBar(position: Float, seek: SeekState, seekBar: @Composable (Modifier) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TimeText(text = Utils.prettyTime(position.toInt()))
        Box(modifier = Modifier.weight(1f)) { seekBar(Modifier) }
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
            .widthIn(min = 72.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        color = Color.White,
        textAlign = TextAlign.Center,
        maxLines = 1,
        style = MaterialTheme.typography.labelLarge,
    )
}

/** The times and the chapter above the wave. */
@Composable
private fun WaveTimes(
    position: Float,
    seek: SeekState,
    chapter: Segment?,
    onChapterClick: () -> Unit,
    skipButton: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = Utils.prettyTime(position.toInt()),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = " / ${seek.endTime(position)}",
                modifier = Modifier.clickable(onClick = seek.onToggleRemaining),
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (chapter != null) {
                Text(
                    text = "  ·  ${chapter.name.ifBlank { Utils.prettyTime(chapter.start.toInt()) }}",
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable(onClick = onChapterClick),
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        skipButton()
    }
}

@Composable
private fun LeftButtons(buttons: BottomButtons) {
    ControlsButton(
        icon = Icons.Default.LockOpen,
        onClick = buttons.onLock,
        title = stringResource(TLMR.strings.player_button_lock),
    )
    ControlsButton(
        icon = Icons.Default.ScreenRotation,
        onClick = buttons.onRotate,
        title = stringResource(TLMR.strings.player_button_rotate),
    )
    SpeedButton(
        speed = buttons.speed,
        onSpeedChange = buttons.onSpeedChange,
        onLongClick = buttons.onSpeedLongClick,
    )
}

@Composable
private fun RightButtons(buttons: BottomButtons) {
    if (buttons.isPipAvailable) {
        ControlsButton(
            icon = Icons.Default.PictureInPictureAlt,
            onClick = buttons.onPip,
            title = stringResource(TLMR.strings.player_button_pip),
        )
    }
    ControlsButton(
        icon = Icons.Default.AspectRatio,
        onClick = buttons.onAspect,
        title = stringResource(TLMR.strings.player_button_aspect),
    )
}

@Composable
private fun PanelButtons(buttons: BottomButtons, playback: PlaybackButtons, width: Dp) {
    if (width < NarrowWidth) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            PanelPlayback(playback = playback)
            Row(verticalAlignment = Alignment.CenterVertically) {
                PanelViewButtons(buttons = buttons)
                PanelTracks(buttons = buttons, showLabels = false)
            }
        }
        return
    }
    Row(modifier = Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            PanelViewButtons(buttons = buttons)
            if (buttons.chapter != null) {
                CurrentChapter(
                    chapter = buttons.chapter,
                    modifier = Modifier.weight(1f, fill = false),
                    onClick = buttons.onChapterClick,
                )
            }
        }
        PanelPlayback(playback = playback)
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PanelTracks(buttons = buttons, showLabels = width >= LabelWidth)
        }
    }
}

@Composable
private fun PanelPlayback(playback: PlaybackButtons) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PreviousButton(playback = playback)
        PlayButton(playback = playback, size = DpSize(68.dp, 44.dp), corner = 18.dp)
        NextButton(playback = playback)
    }
}

@Composable
private fun PanelViewButtons(buttons: BottomButtons) {
    ControlsButton(
        icon = Icons.Default.ScreenRotation,
        onClick = buttons.onRotate,
        title = stringResource(TLMR.strings.player_button_rotate),
        horizontalSpacing = 12.dp,
    )
    ControlsButton(
        icon = Icons.Default.AspectRatio,
        onClick = buttons.onAspect,
        title = stringResource(TLMR.strings.player_button_aspect),
        horizontalSpacing = 12.dp,
    )
    SpeedButton(
        speed = buttons.speed,
        onSpeedChange = buttons.onSpeedChange,
        onLongClick = buttons.onSpeedLongClick,
    )
}

@Composable
private fun RowScope.PanelTracks(buttons: BottomButtons, showLabels: Boolean) {
    TrackButton(
        icon = Icons.Default.Subtitles,
        label = stringResource(AYMR.strings.pref_player_subtitle),
        showLabel = showLabels,
        onClick = buttons.onSubtitles,
        onLongClick = buttons.onSubtitlesLongClick,
    )
    TrackButton(
        icon = Icons.Default.Audiotrack,
        label = stringResource(AYMR.strings.pref_player_audio),
        showLabel = showLabels,
        onClick = buttons.onAudio,
        onLongClick = buttons.onAudioLongClick,
    )
    if (buttons.isEpisodeOnline) {
        TrackButton(
            icon = Icons.Default.HighQuality,
            label = stringResource(TLMR.strings.cast_quality),
            showLabel = showLabels,
            onClick = buttons.onQuality,
            onLongClick = buttons.onQuality,
        )
    }
}

@Composable
private fun RowScope.TrackButton(
    icon: ImageVector,
    label: String,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    if (!showLabel) {
        ControlsButton(
            icon = icon,
            onClick = onClick,
            onLongClick = onLongClick,
            title = label,
            horizontalSpacing = 12.dp,
        )
        return
    }
    val clickEvent = LocalPlayerButtonsClickEvent.current
    Row(
        modifier = Modifier
            .weight(1f, fill = false)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .combinedClickable(
                onClick = {
                    clickEvent()
                    onClick()
                },
                onLongClick = onLongClick,
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
        Text(
            text = label,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** Below it not everything fits next to each other, like in portrait. */
private val NarrowWidth = 560.dp

/** From it on the tracks in the panel have names. */
private val LabelWidth = 720.dp
