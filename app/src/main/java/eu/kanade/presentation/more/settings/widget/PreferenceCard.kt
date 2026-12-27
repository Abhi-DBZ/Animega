package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

private val OuterCorner = 22.dp
private val InnerCorner = 6.dp

/**
 * The outline of a row in a group of rows: round where the group ends, nearly square towards its neighbours.
 */
internal fun groupedRowShape(isFirst: Boolean, isLast: Boolean): Shape {
    val top = if (isFirst) OuterCorner else InnerCorner
    val bottom = if (isLast) OuterCorner else InnerCorner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

internal fun Modifier.groupedRowPadding(): Modifier = padding(horizontal = PrefsHorizontalPadding, vertical = 1.dp)

@Composable
internal fun PreferenceCard(
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .groupedRowPadding()
            .fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        content = content,
    )
}
