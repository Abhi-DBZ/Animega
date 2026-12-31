package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.more.settings.widget.PictureOptions
import eu.kanade.tachiyomi.ui.player.PlayerLook
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** How the controls of the player look, with a picture of each choice. */
@Serializable
data object PlayerSettingsLookScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = TLMR.strings.pref_player_look

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val preference = remember(context) { context.appGraph.playerPreferences.playerLook() }
        val look by preference.collectAsState()

        return listOf(
            Preference.PreferenceItem.CustomPreference(title = stringResource(TLMR.strings.pref_player_look)) {
                Column(modifier = Modifier.widthIn(max = 560.dp)) {
                    ChosenLookPreview(look)
                    PictureOptions(
                        options = PlayerLook.entries,
                        selected = look,
                        onSelect = preference::set,
                        name = { stringResource(it.titleRes) },
                    ) { option, modifier ->
                        PlayerLookPicture(look = option, modifier = modifier.aspectRatio(VIDEO_RATIO))
                    }
                }
            },
        )
    }
}

@Composable
private fun ChosenLookPreview(look: PlayerLook) {
    val shape = RoundedCornerShape(22.dp)
    Column(modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 8.dp)) {
        PlayerLookPicture(
            look = look,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(VIDEO_RATIO)
                .clip(shape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        )
        Text(
            text = stringResource(look.summaryRes),
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, end = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            minLines = 2,
        )
    }
}

/** The chosen look next to the title of its page. */
@Composable
internal fun ChosenLookThumbnail(look: PlayerLook) {
    val shape = RoundedCornerShape(12.dp)
    PlayerLookPicture(
        look = look,
        modifier = Modifier
            .size(width = 112.dp, height = 63.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    )
}

private const val VIDEO_RATIO = 16f / 9f
