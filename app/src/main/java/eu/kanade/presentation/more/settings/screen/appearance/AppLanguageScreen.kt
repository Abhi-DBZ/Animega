package eu.kanade.presentation.more.settings.screen.appearance

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.RowText
import eu.kanade.presentation.components.SheetRow
import eu.kanade.presentation.more.settings.widget.PreferenceCard
import eu.kanade.presentation.more.settings.widget.PreferenceGroupHeader
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.tachiyomi.util.system.LocaleHelper
import mihon.core.navigation.LocalNavigator
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import org.xmlpull.v1.XmlPullParser
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.R
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import java.util.Locale

@Composable
fun AppLanguageScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current

    val langs = remember { getLangs(context) }
    var currentLanguage by remember {
        mutableStateOf(AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag() ?: "")
    }

    LaunchedEffect(currentLanguage) {
        val locale = if (currentLanguage.isEmpty()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(currentLanguage)
        }
        AppCompatDelegate.setApplicationLocales(locale)
    }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.pref_app_language),
                navigateUp = navigator::pop,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        val current = langs.find { it.langTag.normalizedTag() == currentLanguage.normalizedTag() } ?: langs.first()
        val others = langs - current
        LazyColumn(contentPadding = contentPadding) {
            item {
                PreferenceGroupHeader(title = stringResource(TLMR.strings.language_chosen))
                SheetRow(
                    title = current.displayName,
                    shape = groupedRowShape(isFirst = true, isLast = true),
                    onClick = {},
                    subtitle = current.subtitle(),
                    isSelected = true,
                    role = Role.RadioButton,
                    minHeight = 64.dp,
                ) {
                    Icon(imageVector = MaterialSymbols.Rounded.Check, contentDescription = null)
                }
            }
            item { PreferenceGroupHeader(title = stringResource(TLMR.strings.language_all)) }
            itemsIndexed(others, key = { _, language -> language.langTag }) { index, language ->
                LanguageRow(
                    language = language,
                    shape = groupedRowShape(isFirst = index == 0, isLast = index == others.lastIndex),
                    onClick = { currentLanguage = language.langTag },
                )
            }
        }
    }
}

@Composable
private fun LanguageRow(language: Language, shape: Shape, onClick: () -> Unit) {
    PreferenceCard(shape = shape) {
        Row(
            modifier = Modifier
                .clickable(role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 60.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowText(title = language.displayName, subtitle = language.subtitle(), modifier = Modifier.weight(1f))
            if (language.langTag.isNotEmpty() && language.langTag !in FullyTranslated) {
                Text(
                    text = stringResource(TLMR.strings.language_partly_english),
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Language.subtitle(): String? =
    if (langTag.isEmpty()) stringResource(TLMR.strings.language_same_as_phone) else localizedDisplayName

/** The system reports some languages by a newer code than the resources, such as id for in. */
private fun String.normalizedTag(): String = if (isEmpty()) this else Locale.forLanguageTag(this).toLanguageTag()

// The others still show some texts in English
private val FullyTranslated = setOf("en", "de", "es", "fr", "hi", "in", "pt-BR")

private fun getLangs(context: Context): List<Language> = buildList {
    val parser = context.resources.getXml(R.xml.locales_config)
    var eventType = parser.eventType
    while (eventType != XmlPullParser.END_DOCUMENT) {
        if (eventType == XmlPullParser.START_TAG && parser.name == "locale") {
            for (i in 0..<parser.attributeCount) {
                if (parser.getAttributeName(i) == "name") {
                    val langTag = parser.getAttributeValue(i)
                    val displayName = LocaleHelper.getLocalizedDisplayName(langTag)
                    if (displayName.isNotEmpty()) {
                        add(Language(langTag, displayName, LocaleHelper.getDisplayName(langTag)))
                    }
                }
            }
        }
        eventType = parser.next()
    }

    sortBy { it.displayName }
    add(0, Language("", context.stringResource(MR.strings.label_default), null))
}

private data class Language(
    val langTag: String,
    val displayName: String,
    val localizedDisplayName: String?,
)
