package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import eu.kanade.tachiyomi.ui.player.PlayerLook
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** A plain drawing of the player: dots for the buttons, on a video of two hills. */
@Composable
internal fun PlayerLookPicture(look: PlayerLook, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Canvas(modifier = modifier.clipToBounds()) {
        val unit = min(size.width / PICTURE_WIDTH, size.height / PICTURE_HEIGHT)
        val sketch = PlayerSketch(
            scope = this,
            width = size.width / unit,
            height = size.height / unit,
            look = look,
            primary = primary,
            onPrimary = onPrimary,
        )
        scale(scale = unit, pivot = Offset.Zero) { sketch.draw() }
    }
}

/** Draws in units of its own, with [PICTURE_WIDTH] or more of them next to each other. */
private class PlayerSketch(
    private val scope: DrawScope,
    private val width: Float,
    private val height: Float,
    private val look: PlayerLook,
    private val primary: Color,
    private val onPrimary: Color,
) {
    private val center = Offset(width / 2, height / 2)

    fun draw() {
        drawVideo()
        drawTop()
        drawMiddle()
        drawBottom()
    }

    private fun drawVideo() {
        scope.drawRect(SkyColor, size = Size(width, height))
        scope.drawCircle(SunColor, radius = 11f, center = Offset(width * 0.7f, height * 0.36f))
        drawHill(Rect(-width * 0.25f, height * 0.62f, width * 0.65f, height * 1.7f), FarHillColor)
        drawHill(Rect(width * 0.3f, height * 0.7f, width * 1.3f, height * 1.8f), NearHillColor)
    }

    private fun drawHill(area: Rect, color: Color) {
        scope.drawOval(color, topLeft = area.topLeft, size = area.size)
    }

    /** The way back, the names and the buttons on the right. Only one look has bars here. */
    private fun drawTop() {
        val hasBars = look == PlayerLook.Floating
        val back = Rect(MARGIN, MARGIN, MARGIN + BAR_HEIGHT, MARGIN + BAR_HEIGHT)
        val names = Rect(back.right + GAP, back.top, back.right + GAP + NAMES_WIDTH, back.bottom)
        val buttons = buttonGroup(right = width - MARGIN, top = MARGIN, count = 4)
        if (hasBars) {
            drawBar(back)
            drawBar(names)
            drawBar(buttons)
        }
        drawBackArrow(back.center)
        val nameStart = names.left + if (hasBars) 5f else 1f
        drawText(Offset(nameStart, names.center.y - 2f), length = 24f, color = Color.White)
        drawText(Offset(nameStart, names.center.y + 2f), length = 16f, color = Color.White.copy(alpha = 0.7f))
        drawButtons(buttons, count = 4)
    }

    private fun drawMiddle() {
        val hasBars = look == PlayerLook.Floating || look == PlayerLook.Panel
        val isFilled = look != PlayerLook.Classic
        if (isFilled) {
            val button = Rect(center.x - 10f, center.y - 7.5f, center.x + 10f, center.y + 7.5f)
            drawBox(button, radius = 6f, color = primary)
        }
        val pauseColor = if (isFilled) onPrimary else Color.White
        floatArrayOf(-2.2f, 2.2f).forEach { x ->
            drawLine(
                start = Offset(center.x + x, center.y - 2.8f),
                end = Offset(center.x + x, center.y + 2.8f),
                color = pauseColor,
                thickness = 2f,
            )
        }
        floatArrayOf(-1f, 1f).forEach { direction ->
            val button = Offset(center.x + direction * 23f, center.y)
            if (hasBars) scope.drawCircle(BarColor, radius = 6.5f, center = button)
            drawSkip(button, direction)
        }
    }

    /** The seek bar, and the buttons above it on both sides. */
    private fun drawBottom() {
        val seek = Rect(MARGIN, height - MARGIN - BAR_HEIGHT, width - MARGIN, height - MARGIN)
        val top = seek.top - GAP - BAR_HEIGHT
        val start = buttonGroup(left = MARGIN, top = top, count = 3)
        val end = buttonGroup(right = width - MARGIN, top = top, count = 2)
        when (look) {
            PlayerLook.Floating -> listOf(seek, start, end).forEach { drawBar(it) }

            PlayerLook.Panel -> listOf(seek, start, end).forEach {
                drawBox(it, radius = PANEL_RADIUS, color = PanelColor)
            }

            PlayerLook.Classic, PlayerLook.Wave -> Unit
        }
        drawButtons(start, count = 3)
        drawButtons(end, count = 2)
        drawSeekBar(seek)
    }

    private fun drawSeekBar(area: Rect) {
        val y = area.center.y
        drawText(Offset(area.left + 4f, y), length = 8f, color = Color.White)
        drawText(Offset(area.right - 12f, y), length = 8f, color = Color.White)
        val start = area.left + 17f
        val end = area.right - 17f
        val handle = start + (end - start) * 0.45f
        if (look == PlayerLook.Wave) {
            drawWave(start, handle - 3f, y)
        } else {
            drawLine(Offset(start, y), Offset(handle - 3f, y), primary, thickness = 2f)
        }
        drawLine(Offset(handle + 3f, y), Offset(end, y), Color.White.copy(alpha = 0.4f), thickness = 2f)
        drawLine(Offset(handle, y - 2.4f), Offset(handle, y + 2.4f), primary, thickness = 1.4f)
    }

    private fun drawWave(start: Float, end: Float, y: Float) {
        val path = Path()
        path.moveTo(start, y)
        var x = start
        while (x < end) {
            x = (x + 0.5f).coerceAtMost(end)
            path.lineTo(x, y + 1.6f * sin((x - start) / WAVE_LENGTH * 2 * PI.toFloat()))
        }
        scope.drawPath(path, color = primary, style = Stroke(width = 1.6f, cap = StrokeCap.Round))
    }

    private fun buttonGroup(top: Float, count: Int, left: Float? = null, right: Float = 0f): Rect {
        val groupWidth = count * BUTTON_WIDTH + 2f
        val groupStart = left ?: (right - groupWidth)
        return Rect(groupStart, top, groupStart + groupWidth, top + BAR_HEIGHT)
    }

    private fun drawButtons(group: Rect, count: Int) {
        repeat(count) { index ->
            val x = group.left + 1f + (index + 0.5f) * BUTTON_WIDTH
            scope.drawCircle(Color.White, radius = 1.9f, center = Offset(x, group.center.y))
        }
    }

    private fun drawBackArrow(center: Offset) {
        val tip = Offset(center.x - 2.4f, center.y)
        drawLine(tip, Offset(center.x + 2.6f, center.y), Color.White)
        drawLine(tip, Offset(center.x, center.y - 2.4f), Color.White)
        drawLine(tip, Offset(center.x, center.y + 2.4f), Color.White)
    }

    /** @param direction 1 for the next episode and -1 for the one before. */
    private fun drawSkip(center: Offset, direction: Float) {
        val path = Path().apply {
            moveTo(center.x - direction * 2.4f, center.y - 2.6f)
            lineTo(center.x + direction * 1.4f, center.y)
            lineTo(center.x - direction * 2.4f, center.y + 2.6f)
            close()
        }
        scope.drawPath(path, color = Color.White)
        val x = center.x + direction * 2.4f
        drawLine(Offset(x, center.y - 2.1f), Offset(x, center.y + 2.1f), Color.White)
    }

    private fun drawText(start: Offset, length: Float, color: Color) {
        drawLine(start, start.copy(x = start.x + length), color, thickness = 1.7f)
    }

    private fun drawBar(area: Rect) = drawBox(area, radius = area.height / 2, color = BarColor)

    private fun drawBox(area: Rect, radius: Float, color: Color) {
        scope.drawRoundRect(color, topLeft = area.topLeft, size = area.size, cornerRadius = CornerRadius(radius))
    }

    private fun drawLine(start: Offset, end: Offset, color: Color, thickness: Float = 1.2f) {
        scope.drawLine(color, start = start, end = end, strokeWidth = thickness, cap = StrokeCap.Round)
    }
}

// The player lies on a video in the light theme too
private val SkyColor = Color(0xFF6B7686)
private val SunColor = Color(0xFF8D98A7)
private val FarHillColor = Color(0xFF596473)
private val NearHillColor = Color(0xFF4C5664)
private val BarColor = Color.Black.copy(alpha = 0.55f)
private val PanelColor = Color.Black.copy(alpha = 0.8f)

private const val PICTURE_WIDTH = 160f
private const val PICTURE_HEIGHT = 90f
private const val MARGIN = 6f
private const val GAP = 3f
private const val BAR_HEIGHT = 11f
private const val BUTTON_WIDTH = 9f
private const val NAMES_WIDTH = 34f
private const val PANEL_RADIUS = 4f
private const val WAVE_LENGTH = 8f
