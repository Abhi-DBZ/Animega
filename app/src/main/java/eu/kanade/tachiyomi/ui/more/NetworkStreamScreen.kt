package eu.kanade.tachiyomi.ui.more

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import aniyomi.util.trimOrNull
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppSnackbarHost
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamRequest
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamRequest.NetworkHeader
import kotlinx.coroutines.launch
import mihon.core.navigation.LocalNavigator
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ExpandLess
import mihon.icons.materialsymbols.rounded.ExpandMore
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.core.common.i18n.stringResource as coreStringResource

/**
 * Screen that allows users to launch arbitrary network streams inside the built-in player.
 */
@Composable
fun NetworkStreamScreen() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    var url by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var subtitleUrl by rememberSaveable { mutableStateOf("") }
    var subtitleLabel by rememberSaveable { mutableStateOf("") }
    var referer by rememberSaveable { mutableStateOf("") }
    var userAgent by rememberSaveable { mutableStateOf("") }
    var headersRaw by rememberSaveable { mutableStateOf("") }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }

    val isUrlValid = remember(url) { url.isValidStreamUrl() }
    val isSubtitleValid = remember(subtitleUrl) {
        subtitleUrl.isBlank() || subtitleUrl.isValidStreamUrl()
    }
    val canPlay = isUrlValid && isSubtitleValid

    fun play() {
        focusManager.clearFocus()
        keyboardController?.hide()
        val customHeaders = parseHeaderLines(headersRaw).getOrElse { error ->
            val message = if (error is HeaderFormatException) {
                context.coreStringResource(TLMR.strings.network_stream_header_error, error.lineIndex + 1)
            } else {
                error.message ?: context.coreStringResource(MR.strings.internal_error)
            }
            showAdvanced = true
            coroutineScope.launch { snackbarHostState.showSnackbar(message) }
            return
        }.toMutableList()

        referer.trimOrNull()?.let { customHeaders.add(NetworkHeader("Referer", it)) }
        userAgent.trimOrNull()?.let { customHeaders.add(NetworkHeader("User-Agent", it)) }

        val trimmedUrl = url.trim()
        val request = NetworkStreamRequest(
            url = trimmedUrl,
            title = title.ifBlank { trimmedUrl },
            subtitleUrl = subtitleUrl.trimOrNull(),
            subtitleLabel = subtitleLabel.trimOrNull(),
            headers = customHeaders,
        )

        context.startActivity(PlayerActivity.newStreamIntent(context, request))
        navigator.pop()
    }

    fun reset() {
        url = ""
        title = ""
        subtitleUrl = ""
        subtitleLabel = ""
        referer = ""
        userAgent = ""
        headersRaw = ""
    }

    Scaffold(
        topBarScrollBehavior = scrollBehavior,
        topBar = { behavior ->
            AppBar(
                title = stringResource(TLMR.strings.network_stream),
                navigateUp = navigator::pop,
                scrollBehavior = behavior,
                actions = {
                    TextButton(onClick = ::reset) {
                        Text(text = stringResource(MR.strings.action_reset))
                    }
                },
            )
        },
        bottomBar = {
            Button(
                onClick = ::play,
                enabled = canPlay,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            ) {
                Icon(imageVector = Icons.Outlined.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(TLMR.strings.network_stream_play))
            }
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .padding(contentPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StreamCard(title = stringResource(TLMR.strings.network_stream_video), icon = Icons.Outlined.Link) {
                StreamField(
                    value = url,
                    onValueChange = { url = it },
                    label = stringResource(TLMR.strings.network_stream_url_label),
                    placeholder = stringResource(TLMR.strings.network_stream_url_placeholder),
                    error = stringResource(TLMR.strings.network_stream_invalid_url)
                        .takeIf { url.isNotBlank() && !isUrlValid },
                    keyboardType = KeyboardType.Uri,
                )
                StreamField(
                    value = title,
                    onValueChange = { title = it },
                    label = stringResource(TLMR.strings.network_stream_title_label),
                )
            }

            StreamCard(title = stringResource(AYMR.strings.pref_player_subtitle), icon = Icons.Outlined.Subtitles) {
                StreamField(
                    value = subtitleUrl,
                    onValueChange = { subtitleUrl = it },
                    label = stringResource(TLMR.strings.network_stream_subtitle_label),
                    error = stringResource(TLMR.strings.network_stream_invalid_subtitle).takeIf { !isSubtitleValid },
                    keyboardType = KeyboardType.Uri,
                )
                StreamField(
                    value = subtitleLabel,
                    onValueChange = { subtitleLabel = it },
                    label = stringResource(TLMR.strings.network_stream_subtitle_language_label),
                )
            }

            StreamCard(
                title = stringResource(MR.strings.pref_category_advanced),
                icon = Icons.Outlined.Tune,
                isOpen = showAdvanced,
                onClickTitle = { showAdvanced = !showAdvanced },
            ) {
                StreamField(
                    value = referer,
                    onValueChange = { referer = it },
                    label = stringResource(TLMR.strings.network_stream_referer_label),
                    keyboardType = KeyboardType.Uri,
                )
                StreamField(
                    value = userAgent,
                    onValueChange = { userAgent = it },
                    label = stringResource(TLMR.strings.network_stream_user_agent_label),
                )
                StreamField(
                    value = headersRaw,
                    onValueChange = { headersRaw = it },
                    label = stringResource(TLMR.strings.network_stream_headers_label),
                    placeholder = stringResource(TLMR.strings.network_stream_headers_hint),
                    minLines = 4,
                )
            }
        }
    }
}

/** @param onClickTitle opens and closes the card; it's always open without it. */
@Composable
private fun StreamCard(
    title: String,
    icon: ImageVector,
    isOpen: Boolean = true,
    onClickTitle: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(modifier = Modifier.animateContentSize()) {
            Row(
                modifier = Modifier
                    .then(if (onClickTitle != null) Modifier.clickable(onClick = onClickTitle) else Modifier)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                }
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (onClickTitle != null) {
                    Icon(
                        imageVector = if (isOpen) {
                            MaterialSymbols.Rounded.ExpandLess
                        } else {
                            MaterialSymbols.Rounded.ExpandMore
                        },
                        contentDescription = null,
                    )
                }
            }
            if (isOpen) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content,
                )
            }
        }
    }
}

/**
 * @param error shown below the field instead of nothing.
 * @param minLines more than one make it a field for several lines.
 */
@Composable
private fun StreamField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
) {
    val focusManager = LocalFocusManager.current
    val isSingleLine = minLines == 1
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(text = label) },
        placeholder = placeholder?.let { { Text(text = it) } },
        supportingText = error?.let { { Text(text = it) } },
        isError = error != null,
        singleLine = isSingleLine,
        minLines = minLines,
        shape = MaterialTheme.shapes.large,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            errorContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = if (isSingleLine) ImeAction.Next else ImeAction.Default,
        ),
        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
    )
}

private fun String.isValidStreamUrl(): Boolean {
    if (isBlank()) return false
    val trimmed = trim()
    return runCatching { trimmed.toUri() }
        .mapCatching { uri ->
            val scheme = uri.scheme?.lowercase()
            when (scheme) {
                "http", "https", "rtmp", "rtsp", "ftp", "magnet", "file", "content" -> true
                else -> false
            }
        }
        .getOrDefault(false)
}

data class HeaderFormatException(val lineIndex: Int) : IllegalArgumentException()

private fun parseHeaderLines(raw: String): Result<List<NetworkHeader>> {
    val headers = mutableListOf<NetworkHeader>()
    raw.lineSequence().forEachIndexed { index, line ->
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return@forEachIndexed
        val separatorIndex = trimmed.indexOf(":")
        if (separatorIndex <= 0 || separatorIndex >= trimmed.length - 1) {
            return Result.failure(HeaderFormatException(index))
        }
        val name = trimmed.substring(0, separatorIndex).trim()
        val value = trimmed.substring(separatorIndex + 1).trim()
        if (name.isEmpty() || value.isEmpty()) {
            return Result.failure(HeaderFormatException(index))
        }
        headers.add(NetworkHeader(name, value))
    }
    return Result.success(headers)
}
