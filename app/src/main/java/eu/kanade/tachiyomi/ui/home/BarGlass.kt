package eu.kanade.tachiyomi.ui.home

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Whether the phone can blur what is behind the bar. */
internal val canBlurBehindBar: Boolean
    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** The page below the bar as a picture, for the glass to blur. */
@Stable
internal class BarBackdrop(val layer: GraphicsLayer) : NestedScrollConnection {

    var position by mutableStateOf(Offset.Zero)

    /** Changes with every scrolled step, as the glass isn't drawn again otherwise. */
    var scrolledSteps by mutableIntStateOf(0)
        private set

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (consumed != Offset.Zero) scrolledSteps++
        return Offset.Zero
    }
}

/** Null while the bar isn't made of glass. */
private val LocalBarBackdrop = staticCompositionLocalOf<BarBackdrop?> { null }

internal val isBarOfGlass: Boolean
    @Composable
    get() = LocalBarBackdrop.current != null

/** A page with a [bar] floating over it. */
@Composable
internal fun BarStage(
    hasGlass: Boolean,
    bar: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    page: @Composable () -> Unit,
) {
    val layer = rememberGraphicsLayer()
    val backdrop = remember(layer, hasGlass) { if (hasGlass && canBlurBehindBar) BarBackdrop(layer) else null }
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.backdropOf(backdrop) else Modifier),
        ) {
            page()
        }
        CompositionLocalProvider(LocalBarBackdrop provides backdrop) { bar() }
    }
}

private fun Modifier.backdropOf(backdrop: BarBackdrop): Modifier = this
    .nestedScroll(backdrop)
    .onGloballyPositioned { backdrop.position = it.positionInRoot() }
    .drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }

/** Everything that floats: plain with a shadow, or glass. */
@Composable
internal fun BarSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    elevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val backdrop = LocalBarBackdrop.current
    if (backdrop == null) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = color,
            contentColor = colors.onSurface,
            shadowElevation = elevation,
            content = content,
        )
        return
    }
    CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
        Box(
            modifier = modifier
                .clip(shape)
                .glass(backdrop, tint = colors.background.copy(alpha = GLASS_TINT_ALPHA))
                .rim(shape = shape, color = colors.onSurface.copy(alpha = GLASS_RIM_ALPHA))
                // Keeps touches off the page below, like a surface does
                .pointerInput(Unit) {},
            propagateMinConstraints = true,
        ) {
            content()
        }
    }
}

@Composable
private fun Modifier.glass(backdrop: BarBackdrop, tint: Color): Modifier {
    val blurred = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { position = it.positionInRoot() }
        .drawBehind {
            // Read to be drawn again
            backdrop.scrolledSteps
            val offset = backdrop.position - position
            val radius = GlassBlur.toPx()
            blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            blurred.record {
                translate(left = offset.x, top = offset.y) { drawLayer(backdrop.layer) }
            }
            drawLayer(blurred)
            drawRect(tint)
        }
}

/** The edge of the glass. A bar from side to side only has one at the top, as its other sides are off the screen. */
private fun Modifier.rim(shape: Shape, color: Color): Modifier {
    if (shape != RectangleShape) return border(width = RimWidth, color = color, shape = shape)
    return drawWithContent {
        drawContent()
        drawRect(color, size = size.copy(height = RimWidth.toPx()))
    }
}

private val GlassBlur = 14.dp
private val RimWidth = 1.dp
private const val GLASS_TINT_ALPHA = 0.62f
private const val GLASS_RIM_ALPHA = 0.16f
