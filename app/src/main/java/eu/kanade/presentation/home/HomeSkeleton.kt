package eu.kanade.presentation.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

/** The outlines of Home while nothing of it is loaded. */
@Composable
internal fun HomeSkeleton(topBar: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            // Longer than the screen, but there's nothing to scroll to
            .verticalScroll(rememberScrollState(), enabled = false)
            .padding(bottom = 16.dp),
    ) {
        topBar()
        SkeletonTitle()
        TrendingSkeleton()
        SkeletonTitle()
        PosterSkeleton()
        SkeletonTitle()
        PosterSkeleton()
    }
}

/** In place of a [TrendingRow]. */
@Composable
internal fun TrendingSkeleton() {
    SkeletonRow {
        repeat(2) {
            SkeletonBox(RoundedCornerShape(24.dp), Modifier.size(width = 280.dp, height = 144.dp))
        }
    }
}

@Composable
private fun PosterSkeleton() {
    SkeletonRow {
        repeat(5) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBox(RoundedCornerShape(22.dp), Modifier.size(width = 116.dp, height = 174.dp))
                SkeletonBox(CircleShape, Modifier.size(width = 84.dp, height = 12.dp))
            }
        }
    }
}

@Composable
private fun SkeletonTitle() {
    SkeletonBox(
        shape = CircleShape,
        modifier = Modifier
            .padding(start = 16.dp, top = 28.dp, bottom = 16.dp)
            .size(width = 160.dp, height = 20.dp),
    )
}

/** Cards side by side that go on past the edge, like in the rows they stand for. */
@Composable
private fun SkeletonRow(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        Row(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
                    layout(constraints.maxWidth, placeable.height) { placeable.place(0, 0) }
                }
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    }
}

/** The place of an episode in a list. */
@Composable
internal fun EpisodeSkeleton() {
    Row(
        modifier = Modifier.padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBox(RoundedCornerShape(12.dp), Modifier.size(width = 44.dp, height = 66.dp))
        Column(
            modifier = Modifier.padding(top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SkeletonBox(CircleShape, Modifier.size(width = 180.dp, height = 14.dp))
            SkeletonBox(CircleShape, Modifier.size(width = 90.dp, height = 10.dp))
        }
    }
}

/** A shape that slowly gets lighter and darker. */
@Composable
internal fun SkeletonBox(shape: Shape, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val strength by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 900), repeatMode = RepeatMode.Reverse),
        label = "skeletonStrength",
    )
    Box(
        modifier = modifier
            .graphicsLayer { alpha = strength }
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, shape),
    )
}
