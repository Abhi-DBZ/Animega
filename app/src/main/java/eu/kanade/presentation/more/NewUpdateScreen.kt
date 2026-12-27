package eu.kanade.presentation.more

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import eu.kanade.presentation.entries.manga.components.MarkdownRender
import eu.kanade.presentation.more.settings.screen.about.ChangelogSurface
import eu.kanade.presentation.more.settings.screen.about.GithubButton
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.tachiyomi.ui.more.NewUpdateScreenModel
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.NewReleases
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.InfoScreen

@Composable
fun NewUpdateScreen(
    versionName: String,
    changelogInfo: String,
    stage: NewUpdateScreenModel.Stage,
    downloadProgress: () -> Int,
    onOpenInBrowser: () -> Unit,
    onAcceptUpdate: () -> Unit,
    onRejectUpdate: () -> Unit,
) {
    InfoScreen(
        icon = MaterialSymbols.Rounded.NewReleases,
        headingText = stringResource(MR.strings.update_check_notification_update_available),
        subtitleText = versionName,
        acceptText = when (stage) {
            NewUpdateScreenModel.Stage.Available -> stringResource(MR.strings.update_check_confirm)

            NewUpdateScreenModel.Stage.Downloading -> stringResource(
                MR.strings.downloading_with_progress,
                downloadProgress(),
            )

            NewUpdateScreenModel.Stage.Downloaded -> stringResource(MR.strings.action_install)

            NewUpdateScreenModel.Stage.Failed -> stringResource(MR.strings.action_retry)
        },
        onAcceptClick = onAcceptUpdate,
        canAccept = stage != NewUpdateScreenModel.Stage.Downloading,
        rejectText = stringResource(MR.strings.action_not_now),
        onRejectClick = onRejectUpdate,
    ) {
        if (stage == NewUpdateScreenModel.Stage.Downloading) {
            LinearProgressIndicator(
                progress = { downloadProgress() / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = MaterialTheme.padding.medium),
                drawStopIndicator = {},
            )
        }
        if (changelogInfo.isNotBlank()) {
            ChangelogSurface(modifier = Modifier.padding(top = MaterialTheme.padding.medium)) {
                Text(
                    text = stringResource(MR.strings.whats_new),
                    modifier = Modifier.padding(bottom = MaterialTheme.padding.small),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                MarkdownRender(content = changelogInfo)
            }
        }
        GithubButton(
            onClick = onOpenInBrowser,
            modifier = Modifier.padding(vertical = MaterialTheme.padding.medium),
        )
    }
}

@PreviewLightDark
@Composable
private fun NewUpdateScreenPreview() {
    TachiyomiPreviewTheme {
        NewUpdateScreen(
            versionName = "v0.99.9",
            changelogInfo = """
                ## Yay
                Foobar

                ### More info
                - Hello
                - World
            """.trimIndent(),
            stage = NewUpdateScreenModel.Stage.Available,
            downloadProgress = { 0 },
            onOpenInBrowser = {},
            onAcceptUpdate = {},
            onRejectUpdate = {},
        )
    }
}
