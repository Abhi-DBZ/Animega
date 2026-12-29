package eu.kanade.presentation.more

import android.text.format.Formatter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.StatusBarBackground
import eu.kanade.presentation.more.settings.screen.about.ChangelogNotes
import eu.kanade.presentation.more.settings.screen.about.ChangelogSurface
import eu.kanade.presentation.more.settings.screen.about.parseChangelogSections
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.ui.more.NewUpdateScreenModel
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.Refresh
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.accent

/** @param downloadSize in bytes, or 0 if it isn't known. */
@Composable
fun NewUpdateScreen(
    versionName: String,
    downloadSize: Long,
    changelogInfo: String,
    stage: NewUpdateScreenModel.Stage,
    downloadProgress: () -> Int,
    onOpenInBrowser: () -> Unit,
    onAcceptUpdate: () -> Unit,
    onRejectUpdate: () -> Unit,
) {
    val sections = remember(changelogInfo) { parseChangelogSections(changelogInfo) }
    Scaffold(
        topBar = { StatusBarBackground() },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(onClick = onRejectUpdate, modifier = Modifier.heightIn(min = ButtonHeight)) {
                    Text(text = stringResource(MR.strings.action_not_now), maxLines = 1)
                }
                if (stage == NewUpdateScreenModel.Stage.Downloading) {
                    DownloadProgress(progress = downloadProgress(), modifier = Modifier.weight(1f))
                } else {
                    UpdateButton(stage = stage, onClick = onAcceptUpdate, modifier = Modifier.weight(1f))
                }
            }
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UpdateHeader(
                versionName = versionName,
                downloadSize = downloadSize,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            sections.forEach { section ->
                if (section.notes.isEmpty()) {
                    // The number of a version, with its own groups below
                    Text(
                        text = section.title.orEmpty(),
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    ChangelogSurface { ChangelogNotes(section) }
                }
            }
            TextButton(onClick = onOpenInBrowser, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(text = stringResource(MR.strings.update_check_open))
            }
        }
    }
}

@Composable
private fun UpdateHeader(versionName: String, downloadSize: Long, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val size = remember(downloadSize) {
        if (downloadSize > 0) Formatter.formatShortFileSize(context, downloadSize) else null
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThemedLogo(modifier = Modifier.size(64.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(MR.strings.update_check_notification_update_available),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = listOfNotNull("${BuildConfig.VERSION_NAME} → ${versionName.removePrefix("v")}", size)
                    .joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The icon of the app in the colors of the theme. */
@Composable
internal fun ThemedLogo(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier = modifier) {
        drawCircle(color = colors.primaryContainer)
        // The measures of the launcher icon, which shows 72 units of its drawing
        scale(scale = size.minDimension / 72f, pivot = Offset.Zero) {
            val letter = Path().apply {
                moveTo(20.5f, 48f)
                lineTo(36f, 19f)
                lineTo(51.5f, 48f)
            }
            drawPath(
                path = letter,
                color = colors.accent,
                style = Stroke(width = 9.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawCircle(color = colors.tertiary, radius = 4.6f, center = Offset(36f, 46f))
        }
    }
}

@Composable
private fun UpdateButton(stage: NewUpdateScreenModel.Stage, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val isFailed = stage == NewUpdateScreenModel.Stage.Failed
    Button(onClick = onClick, modifier = modifier.heightIn(min = ButtonHeight)) {
        Icon(
            imageVector = if (isFailed) MaterialSymbols.Rounded.Refresh else MaterialSymbols.Rounded.Download,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(
                when (stage) {
                    NewUpdateScreenModel.Stage.Downloaded -> MR.strings.action_install
                    NewUpdateScreenModel.Stage.Failed -> MR.strings.action_retry
                    else -> MR.strings.update_check_confirm
                },
            ),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/** Takes the place of the button and fills up like a bar. */
@Composable
private fun DownloadProgress(progress: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val text = stringResource(MR.strings.downloading_with_progress, progress)
    val filled by animateFloatAsState(targetValue = progress / 100f, label = "update_download")
    Box(
        modifier = modifier
            .height(ButtonHeight)
            .clip(CircleShape),
    ) {
        ProgressText(text = text, background = colors.secondaryContainer, color = colors.onSecondaryContainer)
        // The same text in other colors, as far as the bar goes
        ProgressText(
            text = text,
            background = colors.primary,
            color = colors.onPrimary,
            modifier = Modifier
                .clearAndSetSemantics {}
                .drawWithContent { clipRect(right = size.width * filled) { this@drawWithContent.drawContent() } },
        )
    }
}

@Composable
private fun ProgressText(text: String, background: Color, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
        )
    }
}

private val ButtonHeight = 56.dp

@PreviewLightDark
@Composable
private fun NewUpdateScreenPreview() {
    TachiyomiPreviewTheme {
        NewUpdateScreen(
            versionName = "v0.99.9",
            downloadSize = 32_000_000,
            changelogInfo = """
                ### New
                - Hello

                ### Fixed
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
