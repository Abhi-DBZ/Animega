package eu.kanade.tachiyomi.ui.player.controls.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.controls.LocalPlayerButtonsClickEvent
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Turns the playback of the next episode on, which fills it, or off. */
@Composable
fun AutoPlayButton(
    isChecked: Boolean,
    onToggleAutoPlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clickEvent = LocalPlayerButtonsClickEvent.current
    val primary = MaterialTheme.colorScheme.primary
    val background by animateColorAsState(
        targetValue = if (isChecked) primary else primary.copy(alpha = 0f),
        label = "autoplay_background",
    )
    Box(
        modifier = modifier
            .clip(CircleShape)
            .toggleable(
                value = isChecked,
                role = Role.Switch,
                onValueChange = {
                    clickEvent()
                    onToggleAutoPlay(it)
                },
            )
            .padding(5.dp)
            .background(color = background, shape = CircleShape)
            .padding(7.dp),
    ) {
        Icon(
            imageVector = Icons.Default.SlowMotionVideo,
            contentDescription = stringResource(TLMR.strings.player_button_autoplay),
            modifier = Modifier.size(20.dp),
            tint = if (isChecked) MaterialTheme.colorScheme.onPrimary else Color.White,
        )
    }
}
