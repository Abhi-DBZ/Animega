package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import android.content.res.Configuration.ORIENTATION_LANDSCAPE
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Wallpaper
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.SheetAction
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.presentation.player.components.SwitchPreference
import eu.kanade.tachiyomi.ui.player.ArtType
import eu.kanade.tachiyomi.ui.player.controls.components.dialogs.PlayerDialog
import logcat.LogPriority
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import java.io.InputStream

@Composable
fun ScreenshotSheet(
    isLocalSource: Boolean,
    hasSubTracks: Boolean,
    showSubtitles: Boolean,
    onToggleShowSubtitles: (Boolean) -> Unit,

    cachePath: String,
    onSetAsArt: (ArtType, (() -> InputStream)) -> Unit,
    onShare: (() -> InputStream) -> Unit,
    onSave: (() -> InputStream) -> Unit,
    takeScreenshot: (String, Boolean) -> InputStream?,

    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var setArtTypeAs: ArtType? by remember { mutableStateOf(null) }
    var preview: ImageBitmap? by remember { mutableStateOf(null) }
    LaunchedEffect(showSubtitles) {
        preview = withIOContext {
            try {
                takeScreenshot(cachePath, showSubtitles)?.use(::readPreview)
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e)
                null
            }
        } ?: preview
    }

    PlayerSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = MaterialTheme.padding.small),
        ) {
            TrackSheetTitle(title = stringResource(TLMR.strings.player_sheets_more_screenshot))
            ScreenshotPreview(preview)
            if (hasSubTracks) {
                SwitchPreference(
                    value = showSubtitles,
                    onValueChange = onToggleShowSubtitles,
                    content = {
                        Text(
                            text = stringResource(TLMR.strings.screenshot_with_subtitles),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                )
            }
            SheetAction(
                icon = Icons.Outlined.Save,
                label = stringResource(MR.strings.action_save),
                onClick = { onSave { takeScreenshot(cachePath, showSubtitles)!! } },
            )
            SheetAction(
                icon = Icons.Outlined.Share,
                label = stringResource(MR.strings.action_share),
                onClick = { onShare { takeScreenshot(cachePath, showSubtitles)!! } },
            )
            SheetAction(
                icon = Icons.Outlined.Photo,
                label = stringResource(TLMR.strings.screenshot_as_cover),
                onClick = { setArtTypeAs = ArtType.Cover },
            )
            SheetAction(
                icon = Icons.Outlined.Wallpaper,
                label = stringResource(TLMR.strings.screenshot_as_background),
                onClick = { setArtTypeAs = ArtType.Background },
            )
            if (isLocalSource) {
                SheetAction(
                    icon = Icons.Outlined.Image,
                    label = stringResource(TLMR.strings.screenshot_as_thumbnail),
                    onClick = { setArtTypeAs = ArtType.Thumbnail },
                )
            }
        }
    }

    setArtTypeAs?.let { artType ->
        PlayerDialog(
            title = stringResource(
                when (artType) {
                    ArtType.Cover -> TLMR.strings.screenshot_confirm_cover
                    ArtType.Background -> TLMR.strings.screenshot_confirm_background
                    ArtType.Thumbnail -> TLMR.strings.screenshot_confirm_thumbnail
                },
            ),
            modifier = Modifier.fillMaxWidth(fraction = 0.6F).padding(MaterialTheme.padding.medium),
            onConfirmRequest = { onSetAsArt(artType) { takeScreenshot(cachePath, showSubtitles)!! } },
            onDismissRequest = { setArtTypeAs = null },
        )
    }
}

/** What will be saved or shared. It keeps its place while it loads. */
@Composable
private fun ScreenshotPreview(preview: ImageBitmap?) {
    // The menu in landscape has little height
    val isLandscape = LocalConfiguration.current.orientation == ORIENTATION_LANDSCAPE
    Box(
        modifier = Modifier
            .padding(horizontal = 20.dp, vertical = MaterialTheme.padding.small)
            .fillMaxWidth()
            .height(if (isLandscape) 120.dp else 190.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (preview != null) {
            Image(bitmap = preview, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
    }
}

/** Smaller than the video, as it's only as wide as the sheet. */
private fun readPreview(stream: InputStream): ImageBitmap? {
    val options = BitmapFactory.Options().apply { inSampleSize = 2 }
    return BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
}
