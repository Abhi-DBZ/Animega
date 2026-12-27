package eu.kanade.presentation.more.profile

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A square part of a picture of [width] x [height] pixels, which never reaches beyond its edges.
 *
 * @property zoom at 1 the square is as big as fits in the picture.
 * @property centerX the middle of the square in pixels of the picture.
 */
internal data class SquareCrop(
    val width: Int,
    val height: Int,
    val zoom: Float = 1f,
    val centerX: Float = width / 2f,
    val centerY: Float = height / 2f,
) {
    /** The length of the sides of the square in pixels of the picture. */
    val side: Float get() = min(width, height) / zoom

    val sidePixels: Int get() = side.roundToInt().coerceIn(1, min(width, height))
    val left: Int get() = (centerX - side / 2).roundToInt().coerceIn(0, width - sidePixels)
    val top: Int get() = (centerY - side / 2).roundToInt().coerceIn(0, height - sidePixels)

    /** Drags the picture by [panX] and [panY], in lengths of the square, and zooms in by [zoomChange]. */
    fun move(panX: Float, panY: Float, zoomChange: Float): SquareCrop {
        val zoomed = copy(zoom = (zoom * zoomChange).coerceIn(1f, MAX_ZOOM))
        val half = zoomed.side / 2
        return zoomed.copy(
            centerX = (centerX - panX * side).coerceIn(half, width - half),
            centerY = (centerY - panY * side).coerceIn(half, height - half),
        )
    }

    companion object {
        const val MAX_ZOOM = 6f
    }
}
