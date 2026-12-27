package eu.kanade.presentation.more.profile

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.min
import kotlin.math.roundToInt

/** Lets the user choose the square part of [picture] to show, by moving and zooming it below a fixed frame. */
@Composable
internal fun ProfilePictureCropDialog(
    picture: Bitmap,
    onDismissRequest: () -> Unit,
    onConfirm: (Rect) -> Unit,
) {
    var crop by remember(picture) { mutableStateOf(SquareCrop(picture.width, picture.height)) }
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
            Column(modifier = Modifier.safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(TLMR.strings.profile_picture_crop),
                    modifier = Modifier.padding(start = 24.dp, top = 24.dp, end = 24.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(TLMR.strings.profile_picture_crop_hint),
                    modifier = Modifier.padding(start = 24.dp, top = 4.dp, end = 24.dp, bottom = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
                CropArea(
                    picture = picture,
                    crop = crop,
                    onMove = { panX, panY, zoomChange -> crop = crop.move(panX, panY, zoomChange) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onDismissRequest,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                    ) {
                        Text(text = stringResource(MR.strings.action_cancel))
                    }
                    Button(
                        onClick = {
                            onConfirm(
                                Rect(crop.left, crop.top, crop.left + crop.sidePixels, crop.top + crop.sidePixels),
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                    ) {
                        Text(text = stringResource(TLMR.strings.profile_picture_use))
                    }
                }
            }
        }
    }
}

@Composable
private fun CropArea(
    picture: Bitmap,
    crop: SquareCrop,
    onMove: (panX: Float, panY: Float, zoomChange: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val image = remember(picture) { picture.asImageBitmap() }
    val frameColor = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = modifier
            .clipToBounds()
            .pointerInput(picture) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    val side = frameSide(size.width.toFloat(), size.height.toFloat())
                    onMove(pan.x / side, pan.y / side, zoomChange)
                }
            },
    ) {
        val side = frameSide(size.width, size.height)
        val scale = side / crop.side
        drawImage(
            image = image,
            dstOffset = IntOffset(
                (center.x - crop.centerX * scale).roundToInt(),
                (center.y - crop.centerY * scale).roundToInt(),
            ),
            dstSize = IntSize((crop.width * scale).roundToInt(), (crop.height * scale).roundToInt()),
        )

        val frame = RoundRect(
            left = center.x - side / 2,
            top = center.y - side / 2,
            right = center.x + side / 2,
            bottom = center.y + side / 2,
            cornerRadius = CornerRadius(16.dp.toPx()),
        )
        val outside = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(androidx.compose.ui.geometry.Rect(Offset.Zero, size))
            addRoundRect(frame)
        }
        drawPath(path = outside, color = Color.Black.copy(alpha = 0.7f))
        // The picture is mostly shown as a circle
        drawCircle(color = Color.White.copy(alpha = 0.5f), radius = side / 2, style = Stroke(width = 1.dp.toPx()))
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(frame.left, frame.top),
            size = Size(side, side),
            cornerRadius = CornerRadius(16.dp.toPx()),
            style = Stroke(width = 3.dp.toPx()),
        )
    }
}

private fun Density.frameSide(width: Float, height: Float): Float {
    return (min(width, height) - 48.dp.toPx()).coerceAtLeast(1f)
}
