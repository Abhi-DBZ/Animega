package eu.kanade.tachiyomi.ui.browse.manga.extension

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.presentation.browse.manga.MangaExtensionScreen
import eu.kanade.presentation.browse.manga.PrivateMangaExtensionUninstallDialog
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.MediaIcons
import eu.kanade.presentation.components.TabContent
import eu.kanade.tachiyomi.extension.manga.model.MangaExtension
import eu.kanade.tachiyomi.util.system.isPackageInstalled
import mihon.core.navigation.ExtensionStoresRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaExtensionDetailsRoute
import mihon.core.navigation.WebViewRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun mangaExtensionsTab(
    extensionsViewModel: MangaExtensionsViewModel,
    onOpenFilter: () -> Unit,
): TabContent {
    val navigator = LocalNavigator.current
    val context = LocalContext.current

    val updatesCount by extensionsViewModel.updatesCount.collectAsStateWithLifecycle()
    val installedCount by extensionsViewModel.installedCount.collectAsStateWithLifecycle()
    var privateExtensionToUninstall by remember { mutableStateOf<MangaExtension.Installed?>(null) }

    fun openWebsite(extension: MangaExtension.Available) {
        val source = extension.sources.firstOrNull() ?: return
        navigator.push(WebViewRoute(url = source.baseUrl, initialTitle = source.name, sourceId = source.id))
    }

    return TabContent(
        titleRes = AYMR.strings.label_manga_extensions,
        badgeNumber = updatesCount.takeIf { it > 0 },
        icon = MediaIcons.Manga,
        summary = if (updatesCount > 0) {
            pluralStringResource(TLMR.plurals.extensions_update_count, updatesCount, updatesCount)
        } else {
            pluralStringResource(TLMR.plurals.extensions_installed_count, installedCount, installedCount)
        },
        actions = listOf(
            AppBar.Action(
                title = stringResource(MR.strings.extensionStores),
                icon = Icons.Outlined.Storefront,
                onClick = { navigator.push(ExtensionStoresRoute(isManga = true)) },
            ),
        ),
        content = { contentPadding, _ ->
            val state by extensionsViewModel.state.collectAsStateWithLifecycle()
            val filters by extensionsViewModel.filters.collectAsStateWithLifecycle()

            BackHandler(enabled = state.searchQuery != null) {
                extensionsViewModel.search(null)
            }

            MangaExtensionScreen(
                state = state,
                contentPadding = contentPadding,
                searchQuery = state.searchQuery,
                hasStoreFilter = filters.activeCount > 0,
                onClearStoreFilter = extensionsViewModel::clearStores,
                onShowLanguage = extensionsViewModel::toggleLanguage,
                onOpenFilter = onOpenFilter,
                onLongClickItem = { extension ->
                    when (extension) {
                        is MangaExtension.Available -> openWebsite(extension)

                        is MangaExtension.Installed -> {
                            if (context.isPackageInstalled(extension.pkgName)) {
                                extensionsViewModel.uninstallExtension(extension)
                            } else {
                                privateExtensionToUninstall = extension
                            }
                        }
                    }
                },
                onClickItemCancel = extensionsViewModel::cancelInstallUpdateExtension,
                onClickUpdateAll = extensionsViewModel::updateAllExtensions,
                onOpenWebView = ::openWebsite,
                onInstallExtension = extensionsViewModel::installExtension,
                onOpenExtension = { navigator.push(MangaExtensionDetailsRoute(it.pkgName)) },
                onTrustExtension = { extensionsViewModel.trustExtension(it) },
                onUninstallExtension = { extensionsViewModel.uninstallExtension(it) },
                onUpdateExtension = extensionsViewModel::updateExtension,
                onRefresh = extensionsViewModel::findAvailableExtensions,
            )

            privateExtensionToUninstall?.let { extension ->
                PrivateMangaExtensionUninstallDialog(
                    extension = extension,
                    onConfirm = {
                        extensionsViewModel.uninstallExtension(extension)
                    },
                    onDismissRequest = {
                        privateExtensionToUninstall = null
                    },
                )
            }
        },
    )
}
