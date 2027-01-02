package eu.kanade.presentation.browse.manga

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.DisplayMetrics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.extension.manga.interactor.MangaExtensionSourceItem
import eu.kanade.presentation.browse.components.ExtensionInfoCard
import eu.kanade.presentation.browse.components.ExtensionInfoChip
import eu.kanade.presentation.browse.components.ExtensionSwitchRow
import eu.kanade.presentation.browse.components.label
import eu.kanade.presentation.browse.manga.components.MangaExtensionIcon
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.WarningBanner
import eu.kanade.presentation.more.settings.widget.groupedRowShape
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.extension.manga.model.MangaExtension
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.ui.browse.manga.extension.details.MangaExtensionDetailsViewModel
import eu.kanade.tachiyomi.util.system.LocaleHelper
import eu.kanade.tachiyomi.util.system.copyToClipboard
import mihon.icons.materialsymbols.rounded.Settings
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.TextButton
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus

@Composable
fun MangaExtensionDetailsScreen(
    navigateUp: () -> Unit,
    state: MangaExtensionDetailsViewModel.State.Success,
    onClickSourcePreferences: (sourceId: Long) -> Unit,
    onClickEnableAll: () -> Unit,
    onClickDisableAll: () -> Unit,
    onClickClearCookies: () -> Unit,
    onClickUninstall: () -> Unit,
    onClickSource: (sourceId: Long) -> Unit,
    onClickIncognito: (Boolean) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val url = remember(state.extension) {
        val regex = """https://raw.githubusercontent.com/(.+?)/(.+?)/.+""".toRegex()
        regex.find(state.extension.store?.indexUrl.orEmpty())
            ?.let {
                val (user, repo) = it.destructured
                "https://github.com/$user/$repo"
            }
            ?: state.extension.store?.indexUrl
    }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.label_extension_info),
                navigateUp = navigateUp,
                actions = {
                    AppBarActions(
                        actions = buildList {
                            // With a single source its own switch does the same
                            if (state.sources.size > 1) {
                                add(
                                    AppBar.OverflowAction(
                                        title = stringResource(MR.strings.action_enable_all),
                                        onClick = onClickEnableAll,
                                    ),
                                )
                                add(
                                    AppBar.OverflowAction(
                                        title = stringResource(MR.strings.action_disable_all),
                                        onClick = onClickDisableAll,
                                    ),
                                )
                            }
                            add(
                                AppBar.OverflowAction(
                                    title = stringResource(MR.strings.pref_clear_cookies),
                                    onClick = onClickClearCookies,
                                ),
                            )
                        },
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        ExtensionDetails(
            contentPadding = paddingValues,
            extension = state.extension,
            onClickStore = state.extension.store
                ?.contact
                ?.website
                ?.takeIf { it.isNotBlank() }
                ?.let { website -> { uriHandler.openUri(website) } },
            sources = state.sources,
            incognitoMode = state.isIncognito,
            onClickSourcePreferences = onClickSourcePreferences,
            onClickUninstall = onClickUninstall,
            onClickSource = onClickSource,
            onClickIncognito = onClickIncognito,
        )
    }
}

@Composable
private fun ExtensionDetails(
    contentPadding: PaddingValues,
    extension: MangaExtension.Loaded,
    onClickStore: (() -> Unit)?,
    sources: List<MangaExtensionSourceItem>,
    incognitoMode: Boolean,
    onClickSourcePreferences: (sourceId: Long) -> Unit,
    onClickUninstall: () -> Unit,
    onClickSource: (sourceId: Long) -> Unit,
    onClickIncognito: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var showContentWarning by remember { mutableStateOf(false) }
    val contentWarning = extension.contentWarning.label

    ScrollbarLazyColumn(
        contentPadding = contentPadding + PaddingValues(bottom = 16.dp),
    ) {
        if (extension.isObsolete) {
            item {
                WarningBanner(MR.strings.obsolete_extension_message)
            }
        }

        item {
            DetailsHeader(
                extension = extension,
                extIncognitoMode = incognitoMode,
                onClickStore = onClickStore,
                onClickUninstall = onClickUninstall,
                onClickAppInfo = {
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", extension.pkgName, null)
                        context.startActivity(this)
                    }
                    Unit
                }.takeIf { extension.isShared },
                onClickContentWarning = {
                    showContentWarning = true
                },
                onExtIncognitoChange = onClickIncognito,
            )
        }

        itemsIndexed(
            items = sources,
            key = { _, source -> source.source.id },
        ) { index, source ->
            SourceSwitchPreference(
                modifier = Modifier.animateItem(),
                source = source,
                shape = groupedRowShape(isFirst = index == 0, isLast = index == sources.lastIndex),
                onClickSourcePreferences = onClickSourcePreferences,
                onClickSource = onClickSource,
            )
        }
    }
    if (showContentWarning && contentWarning != null) {
        ContentWarningDialog(
            label = contentWarning.title,
            description = contentWarning.description,
            onClickConfirm = {
                showContentWarning = false
            },
        )
    }
}

@Composable
private fun DetailsHeader(
    extension: MangaExtension.Installed,
    extIncognitoMode: Boolean,
    onClickStore: (() -> Unit)?,
    onClickContentWarning: () -> Unit,
    onClickUninstall: () -> Unit,
    onClickAppInfo: (() -> Unit)?,
    onExtIncognitoChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val contentWarning = extension.contentWarning.label
    val copyDebugInfo = {
        val extDebugInfo = buildString {
            append(
                """
                Extension name: ${extension.name} (lang: ${extension.lang}; package: ${extension.pkgName})
                Extension version: ${extension.versionName} (lib: ${extension.libVersion}; version code: ${extension.versionCode})
                Content warning: ${extension.contentWarning}
                """.trimIndent(),
            )

            if (extension is MangaExtension.Loaded) {
                append("\n\n")
                appendLine(
                    """
                    Update available: ${extension.hasUpdate}
                    Orphaned: ${extension.isObsolete}
                    Shared: ${extension.isShared}
                    """.trimIndent(),
                )
                val store = extension.store
                if (store != null) {
                    append("Repository: ${store.indexUrl}")
                }
            }
        }
        context.copyToClipboard("Extension Debug information", extDebugInfo)
    }

    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        ExtensionInfoCard(
            icon = {
                MangaExtensionIcon(
                    modifier = Modifier.size(76.dp),
                    extension = extension,
                    density = DisplayMetrics.DENSITY_XXXHIGH,
                )
            },
            name = extension.name,
            packageName = extension.pkgName,
            storeName = extension.store?.name,
            onClickStore = onClickStore,
            onClick = copyDebugInfo,
            onClickUninstall = onClickUninstall,
            onClickAppInfo = onClickAppInfo,
        ) {
            ExtensionInfoChip(text = "${stringResource(MR.strings.ext_info_version)} ${extension.versionName}")
            ExtensionInfoChip(text = LocaleHelper.getSourceDisplayName(extension.lang, context))
            if (contentWarning != null) {
                ExtensionInfoChip(
                    text = stringResource(contentWarning.title),
                    color = contentWarning.color,
                    onClick = onClickContentWarning,
                )
            }
            if ((extension as? MangaExtension.Loaded)?.isShared == false) {
                ExtensionInfoChip(text = stringResource(MR.strings.ext_installer_private))
            }
        }
        ExtensionSwitchRow(
            title = stringResource(MR.strings.pref_incognito_mode),
            subtitle = stringResource(MR.strings.pref_incognito_mode_extension_summary),
            icon = ImageVector.vectorResource(R.drawable.ic_glasses_24dp),
            checked = extIncognitoMode,
            shape = groupedRowShape(isFirst = true, isLast = true),
            onClick = { onExtIncognitoChange(!extIncognitoMode) },
        )
    }
}

@Composable
private fun SourceSwitchPreference(
    source: MangaExtensionSourceItem,
    shape: Shape,
    onClickSourcePreferences: (sourceId: Long) -> Unit,
    onClickSource: (sourceId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    ExtensionSwitchRow(
        modifier = modifier,
        title = if (source.labelAsName) {
            source.source.toString()
        } else {
            LocaleHelper.getSourceDisplayName(source.source.lang, context)
        },
        checked = source.enabled,
        shape = shape,
        onClick = { onClickSource(source.source.id) },
        onClickSettings = { onClickSourcePreferences(source.source.id) }
            .takeIf { source.source is ConfigurableSource },
    )
}

@Composable
fun ContentWarningDialog(
    label: StringResource,
    description: StringResource,
    onClickConfirm: () -> Unit,
) {
    AlertDialog(
        title = {
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Text(text = stringResource(description))
        },
        confirmButton = {
            TextButton(onClick = onClickConfirm) {
                Text(text = stringResource(MR.strings.action_ok))
            }
        },
        onDismissRequest = onClickConfirm,
    )
}
