package eu.kanade.presentation.more.settings.screen.appearance

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.LayoutDirection
import eu.kanade.domain.ui.model.BarStyle
import eu.kanade.domain.ui.model.rememberBarTabs
import mihon.app.di.appGraph
import tachiyomi.presentation.core.theme.accent
import tachiyomi.presentation.core.util.collectAsState
import kotlin.math.min

/** A plain drawing of the bar: blocks for the titles, dots for the tabs and one color for the open one. */
@Composable
internal fun BarStylePicture(
    style: BarStyle,
    modifier: Modifier = Modifier,
    hasGlass: Boolean = false,
    isFolded: Boolean = false,
) {
    val context = LocalContext.current
    val alwaysShowLabel by remember(context) { context.appGraph.uiPreferences.bottomBarLabels }.collectAsState()
    val tabCount = rememberBarTabs().inBar.size
    val page = MaterialTheme.colorScheme.background
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.accent

    Canvas(modifier = modifier.background(page)) {
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val unit = min(size.width / PICTURE_WIDTH, size.height / PICTURE_HEIGHT)
        val sketch = BarSketch(
            scope = this,
            width = size.width / unit,
            height = size.height / unit,
            tabCount = tabCount,
            showsAllNames = alwaysShowLabel && style.hasRoomForNames(tabCount),
            hasGlass = hasGlass,
            page = page,
            ink = ink,
            accent = accent,
        )
        withTransform(
            {
                if (isRtl) scale(scaleX = -1f, scaleY = 1f)
                scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero)
            },
        ) {
            sketch.draw(style, isFolded)
        }
    }
}

/** How the open tab is marked. */
private enum class SketchMark { COLOR, LINE, AREA, ICON_AREA }

/** Draws in units of its own, with [PICTURE_WIDTH] or more of them next to each other. */
private class BarSketch(
    private val scope: DrawScope,
    private val width: Float,
    private val height: Float,
    private val tabCount: Int,
    private val showsAllNames: Boolean,
    private val hasGlass: Boolean,
    private val page: Color,
    ink: Color,
    private val accent: Color,
) {
    private val blockColor = ink.copy(alpha = 0.07f)
    private val barColor = ink.copy(alpha = 0.15f).let { if (hasGlass) it else it.compositeOver(page) }
    private val fieldColor = ink.copy(alpha = 0.12f)
    private val iconColor = ink.copy(alpha = 0.55f)
    private val edgeColor = ink.copy(alpha = 0.3f)

    private val hasManyTabs = tabCount > BarStyle.MAX_NAMED_TABS
    private val floatingBottom = height - MARGIN

    fun draw(style: BarStyle, isFolded: Boolean) {
        drawPage()
        when (style) {
            BarStyle.DEFAULT -> {
                val bar = Rect(0f, height - BAR_HEIGHT, width, height)
                drawToolsAbove(bar.top)
                drawPanel(bar, radius = 0f)
                if (hasManyTabs) {
                    drawTabs(bar.deflate(4f), SketchMark.AREA, namesBeside = true)
                } else {
                    drawTabs(bar, SketchMark.ICON_AREA)
                }
            }

            BarStyle.SLIM -> {
                val bar = Rect(0f, height - BAR_HEIGHT + 3f, width, height)
                drawToolsAbove(bar.top)
                if (!hasGlass) drawPanel(bar, radius = 0f, color = page)
                drawLine(Offset(0f, bar.top), Offset(width, bar.top), edgeColor, thickness = 0.8f)
                drawTabs(bar, SketchMark.LINE)
            }

            BarStyle.FOLDING -> if (isFolded) drawFoldedRow() else drawToolsAbove(drawFloatingTabs().top)

            BarStyle.ONE_PANEL -> {
                val panel = Rect(MARGIN, floatingBottom - 42f, width - MARGIN, floatingBottom)
                drawPanel(panel, radius = 12f)
                val field = Rect(panel.left + 3f, panel.top + 3f, panel.right - 21f, panel.top + 18f)
                drawPanel(field, radius = 7.5f, color = fieldColor)
                drawSearch(Offset(field.left + 9f, field.center.y))
                drawFilter(Offset(panel.right - 11f, field.center.y))
                drawTabs(Rect(panel.left + 3f, field.bottom + 2f, panel.right - 3f, panel.bottom - 3f), SketchMark.AREA)
            }

            BarStyle.ONE_ROW -> drawOneRow()

            BarStyle.PILL -> {
                val button = roundButton(right = width - MARGIN)
                drawSearchButton(button)
                val bar = Rect(MARGIN, button.top, button.left - GAP, button.bottom)
                drawPanel(bar)
                drawTabs(bar.deflate(2.5f), SketchMark.AREA, hasNames = !hasManyTabs, namesBeside = !hasManyTabs)
            }

            BarStyle.MIDDLE_SEARCH -> {
                val bar = Rect(0f, height - BAR_HEIGHT, width, height)
                // The lower corners are outside of the picture
                drawPanel(bar.copy(bottom = height + 12f), radius = 10f)
                drawTabs(bar, SketchMark.COLOR, hasSearch = true)
            }

            BarStyle.SIDE_BUTTONS -> {
                val tabs = drawFloatingTabs()
                val search = roundButton(right = width - MARGIN, bottom = tabs.top - GAP)
                drawSearchButton(search)
                drawFilterButton(roundButton(right = width - MARGIN, bottom = search.top - GAP))
            }
        }
    }

    private fun drawPage() {
        val blockWidth = (width - 2 * MARGIN - 2 * GAP) / BLOCKS_PER_ROW
        var top = MARGIN
        while (top < height) {
            repeat(BLOCKS_PER_ROW) { column ->
                val left = MARGIN + column * (blockWidth + GAP)
                drawPanel(Rect(left, top, left + blockWidth, top + BLOCK_HEIGHT), radius = 5f, color = blockColor)
            }
            top += BLOCK_HEIGHT + GAP
        }
    }

    private fun drawOneRow() {
        val bottom = if (hasManyTabs) floatingBottom - BUTTON_SIZE - GAP else floatingBottom
        val filter = roundButton(right = width - MARGIN, bottom = bottom)
        val search = roundButton(right = filter.left - GAP, bottom = bottom)
        drawFilterButton(filter)
        drawSearchButton(search)
        val right = if (hasManyTabs) width - MARGIN else search.left - GAP
        val bar = Rect(MARGIN, floatingBottom - BUTTON_SIZE, right, floatingBottom)
        drawPanel(bar)
        drawTabs(bar.deflate(2.5f), SketchMark.AREA, hasNames = false)
    }

    private fun drawFoldedRow() {
        val tab = roundButton(right = MARGIN + BUTTON_SIZE)
        drawPanel(tab)
        drawDot(tab.center, accent)
        val filter = roundButton(right = width - MARGIN)
        drawFilterButton(filter)
        val search = Rect(tab.right + GAP, tab.top, filter.left - GAP, tab.bottom)
        drawPanel(search)
        drawSearch(Offset(search.left + 11f, search.center.y))
    }

    private fun drawFloatingTabs(): Rect {
        val bar = Rect(MARGIN, floatingBottom - BAR_HEIGHT, width - MARGIN, floatingBottom)
        drawPanel(bar)
        drawTabs(bar.deflate(2.5f), SketchMark.AREA)
        return bar
    }

    /** The search and the filter in the middle above the bar. */
    private fun drawToolsAbove(barTop: Float) {
        val bottom = barTop - GAP
        val left = (width - TOOLS_WIDTH - GAP - TOOLS_HEIGHT) / 2
        val search = Rect(left, bottom - TOOLS_HEIGHT, left + TOOLS_WIDTH, bottom)
        drawPanel(search)
        drawSearch(search.center)
        drawFilterButton(Rect(search.right + GAP, search.top, search.right + GAP + TOOLS_HEIGHT, bottom))
    }

    private fun roundButton(right: Float, bottom: Float = floatingBottom) =
        Rect(right - BUTTON_SIZE, bottom - BUTTON_SIZE, right, bottom)

    private fun drawSearchButton(area: Rect) {
        drawPanel(area)
        drawSearch(area.center)
    }

    private fun drawFilterButton(area: Rect) {
        drawPanel(area)
        drawFilter(area.center)
    }

    /**
     * @param namesBeside the open tab is wider, with its name next to the dot.
     * @param hasSearch puts the search in the middle of the tabs.
     */
    private fun drawTabs(
        area: Rect,
        mark: SketchMark,
        hasNames: Boolean = true,
        namesBeside: Boolean = false,
        hasSearch: Boolean = false,
    ) {
        val openWeight = if (namesBeside) 2.5f else 1f
        val slot = area.width / (tabCount - 1 + openWeight + if (hasSearch) 1 else 0)
        var left = area.left
        repeat(tabCount) { index ->
            if (hasSearch && index == (tabCount + 1) / 2) {
                val center = Offset(left + slot / 2, area.center.y)
                val halfWidth = min(10f, slot / 2 - 1f)
                val button = Rect(center.x - halfWidth, center.y - 7f, center.x + halfWidth, center.y + 7f)
                drawPanel(button, color = fieldColor)
                drawSearch(center)
                left += slot
            }
            val isOpen = index == 0
            val right = left + if (isOpen) slot * openWeight else slot
            drawTab(
                area = Rect(left, area.top, right, area.bottom),
                mark = mark.takeIf { isOpen },
                hasName = hasNames && (isOpen || (showsAllNames && !namesBeside)),
                nameBeside = namesBeside,
            )
            left = right
        }
    }

    /** @param mark null for a tab that isn't open. */
    private fun drawTab(area: Rect, mark: SketchMark?, hasName: Boolean, nameBeside: Boolean) {
        val color = if (mark != null) accent else iconColor
        val center = area.center
        val nameWidth = min(10f, area.width * 0.5f)
        val dot = when {
            !hasName -> center
            nameBeside -> center.copy(x = center.x - nameWidth / 2 - 1.5f)
            else -> center.copy(y = center.y - 2.8f)
        }
        val dotArea = Rect(dot.x - 7f, dot.y - 4.4f, dot.x + 7f, dot.y + 4.4f)
        when (mark) {
            SketchMark.AREA -> drawPanel(area, color = accent.copy(alpha = 0.25f))

            SketchMark.ICON_AREA -> drawPanel(dotArea, color = accent.copy(alpha = 0.25f))

            SketchMark.LINE -> {
                val line = Rect(center.x - 6f, area.top, center.x + 6f, area.top + 1.6f)
                drawPanel(line, radius = 0.8f, color = accent)
            }

            SketchMark.COLOR, null -> Unit
        }
        drawDot(dot, color)
        if (hasName) {
            val nameCenter = if (nameBeside) {
                center.copy(x = center.x + 3.5f)
            } else {
                center.copy(y = center.y + 5f)
            }
            val name = Rect(
                left = nameCenter.x - nameWidth / 2,
                top = nameCenter.y - 0.9f,
                right = nameCenter.x + nameWidth / 2,
                bottom = nameCenter.y + 0.9f,
            )
            drawPanel(name, color = color)
        }
    }

    private fun drawPanel(area: Rect, radius: Float = area.height / 2, color: Color = barColor) {
        val size = Size(area.width, area.height)
        scope.drawRoundRect(color, topLeft = area.topLeft, size = size, cornerRadius = CornerRadius(radius))
        if (hasGlass && color == barColor) {
            scope.drawRoundRect(
                color = edgeColor,
                topLeft = area.topLeft,
                size = size,
                cornerRadius = CornerRadius(radius),
                style = Stroke(width = 0.6f),
            )
        }
    }

    private fun drawDot(center: Offset, color: Color) {
        scope.drawCircle(color, radius = 2.6f, center = center)
    }

    private fun drawSearch(center: Offset) {
        scope.drawCircle(
            color = iconColor,
            radius = 2.5f,
            center = Offset(center.x - 0.7f, center.y - 0.7f),
            style = Stroke(width = 1.2f),
        )
        drawLine(Offset(center.x + 1.3f, center.y + 1.3f), Offset(center.x + 3.3f, center.y + 3.3f), iconColor)
    }

    private fun drawFilter(center: Offset) {
        floatArrayOf(3.6f, 2.2f, 0.8f).forEachIndexed { index, halfWidth ->
            val y = center.y + (index - 1) * 2.6f
            drawLine(Offset(center.x - halfWidth, y), Offset(center.x + halfWidth, y), iconColor)
        }
    }

    private fun drawLine(start: Offset, end: Offset, color: Color, thickness: Float = 1.2f) {
        scope.drawLine(color, start = start, end = end, strokeWidth = thickness, cap = StrokeCap.Round)
    }
}

private const val PICTURE_WIDTH = 160f
private const val PICTURE_HEIGHT = 80f
private const val MARGIN = 6f
private const val GAP = 4f
private const val BAR_HEIGHT = 22f
private const val BUTTON_SIZE = 20f
private const val TOOLS_WIDTH = 28f
private const val TOOLS_HEIGHT = 15f
private const val BLOCKS_PER_ROW = 3
private const val BLOCK_HEIGHT = 36f
