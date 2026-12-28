package eu.kanade.tachiyomi.ui.player.controls.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import dev.vivvvek.seeker.Segment
import kotlinx.collections.immutable.ImmutableList
import kotlin.math.PI
import kotlin.math.sin

/**
 * The seek bar of the modern looks: a thick line with gaps between the chapters and a thin handle.
 *
 * @param isWavy draws what was watched as a wave.
 * @param isMoving lets the wave move and flattens it otherwise.
 */
@Composable
fun ModernSeekBar(
    position: Float,
    duration: Float,
    readAhead: Float,
    chapters: ImmutableList<Segment>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    isWavy: Boolean = false,
    isMoving: Boolean = false,
) {
    val currentDuration by rememberUpdatedState(duration)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)

    val waveHeight by animateFloatAsState(if (isWavy && isMoving) 1f else 0f, label = "wave_height")
    val wavePhase by if (isWavy && isMoving) {
        rememberInfiniteTransition(label = "wave").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 1500, easing = LinearEasing)),
            label = "wave_phase",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val colors = SeekBarColors(
        watched = MaterialTheme.colorScheme.primary,
        loaded = Color.White.copy(alpha = 0.55f),
        rest = Color.White.copy(alpha = 0.3f),
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(TouchHeight)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(position, 0f..duration.coerceAtLeast(1f))
                setProgress { target ->
                    currentOnValueChange(target.coerceIn(0f, currentDuration.coerceAtLeast(0f)))
                    currentOnValueChangeFinished()
                    true
                }
            }
            .pointerInput(Unit) {
                fun seekTo(x: Float) {
                    currentOnValueChange((x / size.width).coerceIn(0f, 1f) * currentDuration)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    seekTo(down.position.x)
                    drag(down.id) { change ->
                        change.consume()
                        seekTo(change.position.x)
                    }
                    currentOnValueChangeFinished()
                }
            },
    ) {
        if (duration <= 0f) {
            drawPart(0f, size.width, colors.rest)
            return@Canvas
        }
        val handle = position / duration * size.width
        val gap = HandleGap.toPx()
        val watchedEnd = handle - gap
        if (isWavy) {
            drawWave(watchedEnd, waveHeight, wavePhase, colors.watched)
        }
        chapterParts(chapters, duration).forEach { part ->
            val start = part.start / duration * size.width
            val end = part.end / duration * size.width - if (part.end < duration) ChapterGap.toPx() else 0f
            val restColor = if (part.color.isSpecified) part.color else colors.rest
            if (!isWavy) drawPart(start, end.coerceAtMost(watchedEnd), colors.watched)
            val restStart = start.coerceAtLeast(handle + gap)
            drawPart(restStart, end, restColor)
            if (!part.color.isSpecified) {
                drawPart(restStart, end.coerceAtMost(readAhead / duration * size.width), colors.loaded)
            }
        }
        val handleSize = Size(HandleWidth.toPx(), HandleHeight.toPx())
        drawRoundRect(
            color = colors.watched,
            topLeft = Offset(handle - handleSize.width / 2, center.y - handleSize.height / 2),
            size = handleSize,
            cornerRadius = CornerRadius(handleSize.width / 2),
        )
    }
}

private fun DrawScope.drawPart(start: Float, end: Float, color: Color) {
    if (end <= start) return
    val thickness = LineHeight.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(start, center.y - thickness / 2),
        size = Size(end - start, thickness),
        cornerRadius = CornerRadius(ChapterGap.toPx()),
    )
}

private fun DrawScope.drawWave(end: Float, height: Float, phase: Float, color: Color) {
    val thickness = WaveThickness.toPx()
    val start = thickness / 2
    if (end <= start) return
    val amplitude = WaveAmplitude.toPx() * height
    val length = WaveLength.toPx()
    fun y(x: Float) = center.y + amplitude * sin((x / length - phase) * 2 * PI.toFloat())
    val path = Path().apply {
        moveTo(start, y(start))
        var x = start
        while (x < end) {
            x = (x + WaveStep.toPx()).coerceAtMost(end)
            lineTo(x, y(x))
        }
    }
    drawPath(path = path, color = color, style = Stroke(width = thickness, cap = StrokeCap.Round))
}

private class SeekBarColors(val watched: Color, val loaded: Color, val rest: Color)

/** @property color set for chapters like openings and endings. */
internal data class ChapterPart(val start: Float, val end: Float, val color: Color)

/** The chapters with their ends, and what comes before the first one. All of the video without chapters. */
internal fun chapterParts(chapters: List<Segment>, duration: Float): List<ChapterPart> {
    val starts = chapters.filter { it.start >= 0f && it.start < duration }.sortedBy { it.start }
    val parts = starts.mapIndexed { index, chapter ->
        ChapterPart(chapter.start, starts.getOrNull(index + 1)?.start ?: duration, chapter.color)
    }
    val firstStart = parts.firstOrNull()?.start ?: duration
    return if (firstStart > 0f) listOf(ChapterPart(0f, firstStart, Color.Unspecified)) + parts else parts
}

private val TouchHeight = 44.dp
private val LineHeight = 6.dp
private val HandleWidth = 4.dp
private val HandleHeight = 20.dp
private val HandleGap = 5.dp
private val ChapterGap = 3.dp
private val WaveThickness = 4.dp
private val WaveAmplitude = 3.dp
private val WaveLength = 28.dp
private val WaveStep = 2.dp
