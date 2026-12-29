package eu.kanade.presentation.more.settings.screen.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.entries.manga.components.MarkdownRender
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.updater.RELEASES_URL
import mihon.core.navigation.LocalNavigator
import mihon.icons.simpleicons.Github
import mihon.icons.simpleicons.SimpleIcons
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus

/**
 * What changed in the last versions, older ones are on GitHub. It comes with the app, so it also opens without a
 * connection.
 */
@Composable
fun WhatsNewScreen() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val navigator = LocalNavigator.current
    val entries = remember {
        parseChangelog(context.resources.openRawResource(R.raw.changelog).bufferedReader().use { it.readText() })
            .take(SHOWN_VERSIONS)
    }
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.whats_new),
                navigateUp = navigator::pop,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        ScrollbarLazyColumn(
            contentPadding = contentPadding + PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = entries, key = { it.version }) { entry ->
                ChangelogCard(entry = entry, isInstalled = entry.version == BuildConfig.VERSION_NAME)
            }
            item(key = "github") {
                GithubButton(onClick = { uriHandler.openUri(RELEASES_URL) })
            }
        }
    }
}

@Composable
private fun ChangelogCard(entry: ChangelogEntry, isInstalled: Boolean) {
    ChangelogSurface {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = entry.version,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            if (isInstalled) {
                Text(
                    text = stringResource(TLMR.strings.changelog_installed),
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        val sections = remember(entry.notes) { parseChangelogSections(entry.notes) }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            sections.forEach { ChangelogNotes(it) }
        }
    }
}

/** Notes with a label for what they are about. */
@Composable
internal fun ChangelogNotes(section: ChangelogSection) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (section.title != null) {
            val colors = MaterialTheme.colorScheme
            val isNew = section.title == TITLE_NEW
            Text(
                text = section.title,
                modifier = Modifier
                    .background(if (isNew) colors.primary else colors.tertiaryContainer, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isNew) colors.onPrimary else colors.onTertiaryContainer,
            )
        }
        MarkdownRender(content = section.notes)
    }
}

/** The card that the notes of a version are on. */
@Composable
internal fun ChangelogSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            content()
        }
    }
}

@Composable
internal fun GithubButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Icon(imageVector = SimpleIcons.Github, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(MR.strings.update_check_open))
    }
}

/** The heading of new things in the changelog. */
private const val TITLE_NEW = "New"

/** How many versions the page is about. */
private const val SHOWN_VERSIONS = 4
