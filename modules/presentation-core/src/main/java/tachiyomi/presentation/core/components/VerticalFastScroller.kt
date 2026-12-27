package tachiyomi.presentation.core.components

import android.view.ViewConfiguration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollIndicatorState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastMap
import androidx.compose.ui.util.fastMaxBy
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.sample
import tachiyomi.presentation.core.components.Scroller.STICKY_HEADER_KEY_PREFIX
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

/**
 * Draws vertical fast scroller to a lazy list
 *
 * Set key with [STICKY_HEADER_KEY_PREFIX] prefix to any sticky header item in the list.
 */
@Composable
fun VerticalFastScroller(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    thumbAllowed: () -> Boolean = { true },
    thumbColor: Color = MaterialTheme.colorScheme.primary,
    topContentPadding: Dp = Dp.Hairline,
    bottomContentPadding: Dp = Dp.Hairline,
    endContentPadding: Dp = Dp.Hairline,
    content: @Composable () -> Unit,
) {
    val position = remember(listState) { ListThumbPosition(listState) }
    FastScrollerLayout(
        modifier = modifier,
        content = content,
        scroller = {
            FastScrollerThumb(
                position = position,
                state = listState,
                thumbAllowed = thumbAllowed,
                thumbColor = thumbColor,
                topContentPadding = topContentPadding,
                bottomContentPadding = bottomContentPadding,
                endContentPadding = endContentPadding,
                horizontalPadding = 8.dp,
            )
        },
    )
}

/**
 * Draws vertical fast scroller to a lazy grid
 *
 * @param hasMixedRows whether the rows differ a lot in height, like a tall header above many short rows.
 */
@Composable
fun VerticalGridFastScroller(
    state: LazyGridState,
    modifier: Modifier = Modifier,
    hasMixedRows: Boolean = false,
    thumbAllowed: () -> Boolean = { true },
    thumbColor: Color = MaterialTheme.colorScheme.primary,
    topContentPadding: Dp = Dp.Hairline,
    bottomContentPadding: Dp = Dp.Hairline,
    endContentPadding: Dp = Dp.Hairline,
    content: @Composable () -> Unit,
) {
    val position = remember(state, hasMixedRows) {
        if (hasMixedRows) MixedGridThumbPosition(state) else GridThumbPosition(state)
    }
    FastScrollerLayout(
        modifier = modifier,
        content = content,
        scroller = {
            FastScrollerThumb(
                position = position,
                state = state,
                thumbAllowed = thumbAllowed,
                thumbColor = thumbColor,
                topContentPadding = topContentPadding,
                bottomContentPadding = bottomContentPadding,
                endContentPadding = endContentPadding,
                horizontalPadding = 0.dp,
            )
        },
    )
}

@Composable
private fun FastScrollerLayout(
    modifier: Modifier,
    content: @Composable () -> Unit,
    scroller: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(content, scroller),
        modifier = modifier,
    ) { (contentMeasurables, scrollerMeasurables), constraints ->
        val contentPlaceables = contentMeasurables.fastMap { it.measure(constraints) }
        val contentHeight = contentPlaceables.fastMaxBy { it.height }?.height ?: 0
        val contentWidth = contentPlaceables.fastMaxBy { it.width }?.width ?: 0

        val scrollerConstraints = Constraints(
            maxWidth = constraints.maxWidth,
            minHeight = contentHeight,
            maxHeight = contentHeight,
        )
        val scrollerPlaceables = scrollerMeasurables.fastMap { it.measure(scrollerConstraints) }
        val scrollerWidth = scrollerPlaceables.fastMaxBy { it.width }?.width ?: 0

        layout(contentWidth, contentHeight) {
            contentPlaceables.fastForEach {
                it.place(0, 0)
            }
            scrollerPlaceables.fastForEach {
                it.placeRelative(contentWidth - scrollerWidth, 0)
            }
        }
    }
}

@Composable
private fun FastScrollerThumb(
    position: ThumbPosition,
    state: ScrollableState,
    thumbAllowed: () -> Boolean,
    thumbColor: Color,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
    endContentPadding: Dp,
    horizontalPadding: Dp,
) {
    val dragInteractionSource = remember { MutableInteractionSource() }
    val isThumbDragged by dragInteractionSource.collectIsDraggedAsState()
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val scrolled = remember {
        MutableSharedFlow<Unit>(
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    }

    // When thumb dragged
    LaunchedEffect(position) {
        snapshotFlow { dragOffsetY }
            .collectLatest { offsetY ->
                if (!isThumbDragged) return@collectLatest
                position.scrollTo(position.proportionAt(offsetY))
                scrolled.tryEmit(Unit)
            }
    }

    // Thumb alpha
    val alpha = remember { Animatable(0f) }
    val isThumbVisible by remember { derivedStateOf { alpha.value > 0f } }
    LaunchedEffect(scrolled, alpha) {
        scrolled
            .sample(0.1.seconds)
            .collectLatest {
                if (thumbAllowed()) {
                    alpha.snapTo(1f)
                    delay(ScrollBarVisibilityDuration)
                    alpha.animateTo(0f, animationSpec = ImmediateFadeOutAnimationSpec)
                } else {
                    alpha.animateTo(0f, animationSpec = ImmediateFadeOutAnimationSpec)
                }
            }
    }

    Box(
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(placeable.width, constraints.maxHeight) {
                    // Read scroll state while placing so scrolling doesn't recompose
                    val visible = position.update(
                        contentHeight = constraints.maxHeight,
                        topPadding = topContentPadding.toPx(),
                        bottomPadding = bottomContentPadding.toPx(),
                        thumbHeight = ThumbLength.toPx(),
                        isThumbDragged = isThumbDragged,
                    )
                    if (!visible) return@layout
                    if (position.reveal) scrolled.tryEmit(Unit)
                    val offsetY = if (isThumbDragged) dragOffsetY else position.thumbOffsetY
                    placeable.place(0, offsetY.roundToInt())
                }
            }
            .then(
                // Recompose opts
                if (isThumbVisible && !state.isScrollInProgress) {
                    Modifier.draggable(
                        interactionSource = dragInteractionSource,
                        orientation = Orientation.Vertical,
                        onDragStarted = { dragOffsetY = position.thumbOffsetY },
                        state = rememberDraggableState { delta ->
                            dragOffsetY = (dragOffsetY + delta).coerceIn(
                                position.trackTop,
                                position.trackTop + position.trackHeight,
                            )
                        },
                    )
                } else {
                    Modifier
                },
            )
            .then(
                // Exclude thumb from gesture area only when needed
                if (isThumbVisible && !isThumbDragged && !state.isScrollInProgress) {
                    Modifier.systemGestureExclusion()
                } else {
                    Modifier
                },
            )
            .height(ThumbLength)
            .padding(horizontal = horizontalPadding)
            .padding(end = endContentPadding)
            .width(ThumbThickness)
            .graphicsLayer { this.alpha = alpha.value }
            .background(color = thumbColor, shape = ThumbShape),
    )
}

private abstract class ThumbPosition {
    var trackTop = 0f
        private set
    var trackHeight = 0f
        private set
    var thumbOffsetY = 0f
        private set
    var reveal = false
        private set
    protected var scrollRange = 0
        private set
    private var lastScrollOffset = -1

    protected abstract val indicator: ScrollIndicatorState?
    protected abstract val afterContentPadding: Int
    protected abstract val isScrollInProgress: Boolean

    /** Scrolls so that [indicator] reports [offset]. */
    protected abstract suspend fun scrollToOffset(offset: Int)

    /** Called while placing the thumb; returns whether the thumb should be shown. */
    fun update(
        contentHeight: Int,
        topPadding: Float,
        bottomPadding: Float,
        thumbHeight: Float,
        isThumbDragged: Boolean,
    ): Boolean {
        reveal = false
        val indicator = indicator ?: return false
        val contentSize = indicator.contentSize
        val viewportSize = indicator.viewportSize
        if (contentSize == Int.MAX_VALUE || viewportSize == Int.MAX_VALUE || contentSize <= viewportSize) {
            return false
        }
        val scrollOffset = indicator.scrollOffset
        if (scrollOffset == Int.MAX_VALUE) return false

        scrollRange = contentSize - viewportSize
        trackTop = topPadding
        trackHeight = (contentHeight - topPadding - bottomPadding - afterContentPadding - thumbHeight)
            .coerceAtLeast(0f)
        if (!isThumbDragged) {
            thumbOffsetY = trackTop + trackHeight * (scrollOffset.toFloat() / scrollRange).coerceIn(0f, 1f)
            reveal = scrollOffset != lastScrollOffset && isScrollInProgress
        }
        lastScrollOffset = scrollOffset
        return true
    }

    fun proportionAt(offsetY: Float): Float {
        if (trackHeight == 0f) return 0f
        return ((offsetY - trackTop) / trackHeight).coerceIn(0f, 1f)
    }

    suspend fun scrollTo(proportion: Float) = scrollToOffset((proportion * scrollRange).roundToInt())
}

private class ListThumbPosition(private val state: LazyListState) : ThumbPosition() {
    override val indicator = MeasuredListScrollIndicatorState(state)
    override val afterContentPadding get() = state.layoutInfo.afterContentPadding
    override val isScrollInProgress get() = state.isScrollInProgress

    override suspend fun scrollToOffset(offset: Int) {
        if (state.layoutInfo.totalItemsCount == 0) return
        val startOffset = if (state.layoutInfo.reverseLayout) scrollRange - offset else offset
        val (index, itemOffset) = indicator.itemAt(startOffset)
        state.scrollToItem(index = index, scrollOffset = itemOffset)
    }
}

/**
 * [ScrollIndicatorState] for a layout of type [T] whose items differ a lot in height, like the manga screen's tall
 * header above many short chapter rows. Remembers each item's measured size and estimates unmeasured items from the
 * most common content type, so the thumb moves evenly instead of per item.
 */
private abstract class MeasuredScrollIndicatorState<T : Any> : ScrollIndicatorState {
    // shortcut: sizes are cached by index, so items inserted above stay mis-sized until scrolled past again
    private var sizes = IntArray(0)
    private var types = arrayOfNulls<Any>(0)
    private val typeSizes = HashMap<Any?, IntArray>()
    private var measuredSum = 0L
    private var measuredCount = 0
    private var estimatedSize = 0

    private var lastLayoutInfo: T? = null
    private var _startOffset = 0
    private var _scrollOffset = 0
    private var _contentSize = 0
    private var _viewportSize = 0

    override val scrollOffset: Int get() = sync().let { _scrollOffset }
    override val contentSize: Int get() = sync().let { _contentSize }
    override val viewportSize: Int get() = sync().let { _viewportSize }

    /** The scrolled distance from the start of the content, which is the bottom of a reversed layout. */
    val startOffset: Int get() = sync().let { _startOffset }

    protected abstract val layoutInfo: T

    /** Calls [record] for each visible item. */
    protected abstract fun recordItems(layoutInfo: T)

    protected abstract fun metricsOf(layoutInfo: T): Metrics

    /** Item index and offset into it at [offset] from the start of the content. */
    fun itemAt(offset: Int): Pair<Int, Int> {
        sync()
        var start = 0
        for (i in sizes.indices) {
            val size = sizeAt(i)
            if (start + size > offset || i == sizes.lastIndex) return i to (offset - start).coerceAtLeast(0)
            start += size
        }
        return 0 to 0
    }

    private fun sizeAt(index: Int) = sizes[index].takeIf { it != 0 } ?: estimatedSize

    private fun sync() {
        val layoutInfo = this.layoutInfo
        if (layoutInfo === lastLayoutInfo) return
        lastLayoutInfo = layoutInfo

        val metrics = metricsOf(layoutInfo)
        resize(metrics.itemsCount)
        recordItems(layoutInfo)
        // Unmeasured items are most likely the repeated rows; until one repeats there's nothing to estimate from
        estimatedSize = typeSizes.values.maxByOrNull { it[1] }?.takeIf { it[1] > 1 }?.let { it[0] / it[1] } ?: 0

        _viewportSize = metrics.viewportSize
        if (metrics.firstIndex == -1 || (estimatedSize == 0 && measuredCount < sizes.size)) {
            _contentSize = 0
            _startOffset = 0
            _scrollOffset = 0
            return
        }
        val itemsSize = measuredSum + (sizes.size - measuredCount).toLong() * estimatedSize - metrics.spacing
        _contentSize = (itemsSize + metrics.contentPadding).coerceAtMost(Int.MAX_VALUE - 1L).toInt()
        var start = 0
        for (i in 0..<metrics.firstIndex) start += sizeAt(i)
        _startOffset = start - metrics.firstOffset
        _scrollOffset = if (metrics.isReversed) _contentSize - _viewportSize - _startOffset else _startOffset
    }

    private fun resize(count: Int) {
        if (count == sizes.size) return
        for (i in count..<sizes.size) forget(i)
        sizes = sizes.copyOf(count)
        types = types.copyOf(count)
    }

    protected fun record(index: Int, size: Int, type: Any?) {
        if (index !in sizes.indices || (sizes[index] == size && types[index] == type)) return
        forget(index)
        sizes[index] = size
        types[index] = type
        typeSizes.getOrPut(type) { IntArray(2) }.let {
            it[0] += size
            it[1]++
        }
        measuredSum += size
        measuredCount++
    }

    private fun forget(index: Int) {
        val size = sizes[index]
        if (size == 0) return
        typeSizes[types[index]]?.let {
            it[0] -= size
            it[1]--
        }
        measuredSum -= size
        measuredCount--
        sizes[index] = 0
    }

    /** @property firstIndex the first visible item, or -1 if there's none. */
    class Metrics(
        val itemsCount: Int,
        val viewportSize: Int,
        val contentPadding: Int,
        val spacing: Int,
        val isReversed: Boolean,
        val firstIndex: Int,
        val firstOffset: Int,
    )
}

private class MeasuredListScrollIndicatorState(
    private val state: LazyListState,
) : MeasuredScrollIndicatorState<LazyListLayoutInfo>() {

    override val layoutInfo get() = state.layoutInfo

    override fun recordItems(layoutInfo: LazyListLayoutInfo) {
        val spacing = layoutInfo.mainAxisItemSpacing
        layoutInfo.visibleItemsInfo.fastForEach { record(it.index, it.size + spacing, it.contentType) }
    }

    override fun metricsOf(layoutInfo: LazyListLayoutInfo): Metrics {
        val first = layoutInfo.visibleItemsInfo.fastFirstOrNull { !it.isStickyHeader }
            ?: layoutInfo.visibleItemsInfo.firstOrNull()
        return Metrics(
            itemsCount = layoutInfo.totalItemsCount,
            viewportSize = layoutInfo.viewportSize.height,
            contentPadding = layoutInfo.beforeContentPadding + layoutInfo.afterContentPadding,
            spacing = layoutInfo.mainAxisItemSpacing,
            isReversed = layoutInfo.reverseLayout,
            firstIndex = first?.index ?: -1,
            firstOffset = first?.offset ?: 0,
        )
    }
}

/** Each item counts with its share of the height of its row. */
private class MeasuredGridScrollIndicatorState(
    private val state: LazyGridState,
) : MeasuredScrollIndicatorState<LazyGridLayoutInfo>() {

    override val layoutInfo get() = state.layoutInfo

    override fun recordItems(layoutInfo: LazyGridLayoutInfo) {
        val items = layoutInfo.visibleItemsInfo
        var start = 0
        while (start < items.size) {
            var end = start
            var height = 0
            while (end < items.size && items[end].row == items[start].row) {
                height = max(height, items[end].size.height)
                end++
            }
            height += layoutInfo.mainAxisItemSpacing
            val count = end - start
            for (i in start..<end) {
                // The first one also takes what can't be shared evenly
                val share = height / count + if (i == start) height % count else 0
                record(items[i].index, share, items[i].contentType)
            }
            start = end
        }
    }

    override fun metricsOf(layoutInfo: LazyGridLayoutInfo): Metrics {
        val first = layoutInfo.visibleItemsInfo.firstOrNull()
        return Metrics(
            itemsCount = layoutInfo.totalItemsCount,
            viewportSize = layoutInfo.viewportSize.height,
            contentPadding = layoutInfo.beforeContentPadding + layoutInfo.afterContentPadding,
            spacing = layoutInfo.mainAxisItemSpacing,
            isReversed = layoutInfo.reverseLayout,
            firstIndex = first?.index ?: -1,
            firstOffset = first?.offset?.y ?: 0,
        )
    }
}

private val LazyListItemInfo.isStickyHeader: Boolean
    get() = (key as? String)?.startsWith(STICKY_HEADER_KEY_PREFIX) == true

private class MixedGridThumbPosition(private val state: LazyGridState) : ThumbPosition() {
    override val indicator = MeasuredGridScrollIndicatorState(state)
    override val afterContentPadding get() = state.layoutInfo.afterContentPadding
    override val isScrollInProgress get() = state.isScrollInProgress

    override suspend fun scrollToOffset(offset: Int) {
        if (state.layoutInfo.totalItemsCount == 0) return
        val startOffset = if (state.layoutInfo.reverseLayout) scrollRange - offset else offset
        state.scrollToItem(indicator.itemAt(startOffset).first)
        // The item may be anywhere in its row, so the rest is only known now
        state.dispatchRawDelta((startOffset - indicator.startOffset).toFloat())
    }
}

// The rows of other grids are regular enough for the built-in estimate
private class GridThumbPosition(private val state: LazyGridState) : ThumbPosition() {
    override val indicator get() = state.scrollIndicatorState
    override val afterContentPadding get() = state.layoutInfo.afterContentPadding
    override val isScrollInProgress get() = state.isScrollInProgress

    // Inverse of the scrollIndicatorState offset estimate
    override suspend fun scrollToOffset(offset: Int) {
        val layoutInfo = state.layoutInfo
        if (layoutInfo.totalItemsCount == 0) return
        val reference = layoutInfo.visibleItemsInfo.fastFirstOrNull { it.row != -1 } ?: return
        val lineSize = layoutInfo.averageLineSize()
        if (lineSize <= 0) return
        val startOffset = if (layoutInfo.reverseLayout) scrollRange - offset else offset
        val line = startOffset / lineSize
        val index = (reference.index + (line - reference.row) * layoutInfo.maxSpan)
            .coerceIn(0, layoutInfo.totalItemsCount - 1)
        state.scrollToItem(index = index, scrollOffset = startOffset - line * lineSize)
    }
}

private fun LazyGridLayoutInfo.averageLineSize(): Int {
    var totalSize = 0
    var lines = 0
    var row = -1
    var rowSize = 0
    visibleItemsInfo.fastForEach { item ->
        if (item.row == -1) return@fastForEach
        if (item.row != row) {
            if (row != -1) {
                totalSize += rowSize
                lines++
            }
            row = item.row
            rowSize = 0
        }
        rowSize = max(rowSize, item.size.height)
    }
    if (row != -1) {
        totalSize += rowSize
        lines++
    }
    return if (lines == 0) 0 else totalSize / lines + mainAxisItemSpacing
}

object Scroller {
    const val STICKY_HEADER_KEY_PREFIX = "sticky:"
}

private val ThumbLength = 48.dp
private val ThumbThickness = 12.dp
private val ThumbShape = RoundedCornerShape(ThumbThickness / 2)
private val ScrollBarVisibilityDuration = 2.seconds
private val ImmediateFadeOutAnimationSpec = tween<Float>(
    durationMillis = ViewConfiguration.getScrollBarFadeDuration(),
)
