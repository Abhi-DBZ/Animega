package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.util.formatEpisodeNumber
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Counts down to the next episode at the end of this one. */
@Composable
internal fun UpNextCard(
    upNext: PlayerViewModel.UpNext,
    onCancel: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.width(320.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color.Black.copy(alpha = 0.8f),
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (upNext.previewUrl != null) {
                    ItemCover.Thumb(
                        data = upNext.previewUrl,
                        modifier = Modifier.width(96.dp),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(TLMR.strings.player_next_episode_in, upNext.secondsLeft),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.75f),
                    )
                    EpisodeText(upNext)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                ) {
                    Text(text = stringResource(MR.strings.action_cancel), maxLines = 1)
                }
                Button(onClick = onPlay, modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(TLMR.strings.player_play_now), maxLines = 1)
                }
            }
        }
    }
}

/** The number of the episode and its name, or only the name if that says the same. */
@Composable
private fun EpisodeText(upNext: PlayerViewModel.UpNext) {
    val episode = upNext.episode ?: return
    val number = episode.episode_number.takeIf { it >= 0f }?.let {
        stringResource(AYMR.strings.display_mode_episode, formatEpisodeNumber(it.toDouble()))
    }
    Text(
        text = number ?: episode.name,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    if (number != null && !episode.name.equals(number, ignoreCase = true)) {
        Text(
            text = episode.name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
