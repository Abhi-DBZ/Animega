package eu.kanade.presentation.more.settings.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.ui.player.utils.LanguageTags
import tachiyomi.core.common.preference.Preference
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** Languages picked from a list, for a [preference] that keeps their codes with the most wanted one first. */
@Composable
internal fun LanguagesPreferenceWidget(preference: Preference<String>, title: String) {
    var isDialogShown by rememberSaveable { mutableStateOf(false) }
    val value by preference.collectAsState()
    val chosen = remember(value) { LanguageTags.parseList(value) }

    TextPreferenceWidget(
        title = title,
        subtitle = chosen.joinToString { LanguageTags.displayName(it) }
            .ifEmpty { stringResource(TLMR.strings.tracking_not_set) },
        onPreferenceClick = { isDialogShown = true },
    )

    if (isDialogShown) {
        // The chosen ones stay on top in their order, which is also the order they are saved in
        val entries = remember(chosen) {
            val others = LANGUAGES.filterNot { it in chosen }.sortedBy { LanguageTags.displayName(it) }
            (chosen + others).associateWith { LanguageTags.displayName(it) }
        }
        MultiSelectListPreferenceDialog(
            title = title,
            message = stringResource(TLMR.strings.pref_languages_order),
            values = chosen.toSet(),
            entries = entries,
            onValuesChange = { preference.set(it.joinToString(",")) },
            onDismissRequest = { isDialogShown = false },
        )
    }
}

private val LANGUAGES = LanguageTags.COMMON_AUDIO_LANGUAGES + listOf(
    "bg", "bn", "ca", "cs", "da", "el", "et", "fa", "fi", "he", "hr", "hu", "lt", "lv", "ms", "nl", "no", "ro", "sk",
    "sl", "sr", "sv", "ta", "te", "uk", "ur",
)
