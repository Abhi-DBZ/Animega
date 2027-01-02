package eu.kanade.tachiyomi.ui.browse.anime.extension

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.presentation.browse.anime.AnimeExtensionScreen
import eu.kanade.presentation.browse.anime.PrivateAnimeExtensionUninstallDialog
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.MediaIcons
import eu.kanade.presentation.components.TabContent
import eu.kanade.tachiyomi.extension.anime.model.AnimeExtension
import eu.kanade.tachiyomi.util.system.isPackageInstalled
import kotlinx.collections.immutable.persistentListOf
import mihon.core.navigation.AnimeExtensionDetailsRoute
import mihon.core.navigation.ExtensionStoresRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.WebViewRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun animeExtensionsTab(
    extensionsViewModel: AnimeExtensionsViewModel,
    onOpenFilter: () -> Unit,
): TabContent {
    val navigator = LocalNavigator.current
    val context = LocalContext.current

    val updatesCount by extensionsViewModel.updatesCount.collectAsStateWithLifecycle()
    val installedCount by extensionsViewModel.installedCount.collectAsStateWithLifecycle()
    var privateExtensionToUninstall by remember { mutableStateOf<AnimeExtension.Installed?>(null) }

    fun openWebsite(extension: AnimeExtension.Available) {
        val source = extension.sources.firstOrNull() ?: return
        navigator.push(WebViewRoute(url = source.baseUrl, initialTitle = source.name, sourceId = source.id))
    }

    return TabContent(
        titleRes = AYMR.strings.label_anime_extensions,
        badgeNumber = updatesCount.takeIf { it > 0 },
        icon = MediaIcons.Anime,
        summary = if (updatesCount > 0) {
            pluralStringResource(TLMR.plurals.extensions_update_count, updatesCount, updatesCount)
        } else {
            pluralStringResource(TLMR.plurals.extensions_installed_count, installedCount, installedCount)
        },
        actions = persistentListOf(
            AppBar.Action(
                title = stringResource(MR.strings.extensionStores),
                icon = Icons.Outlined.Storefront,
                onClick = { navigator.push(ExtensionStoresRoute(isManga = false)) },
            ),
        ),
        content = { contentPadding, _ ->
            val state by extensionsViewModel.state.collectAsStateWithLifecycle()
            val filters by extensionsViewModel.filters.collectAsStateWithLifecycle()

            BackHandler(enabled = state.searchQuery != null) {
                extensionsViewModel.search(null)
            }

            AnimeExtensionScreen(
                state = state,
                contentPadding = contentPadding,
                searchQuery = state.searchQuery,
                hasStoreFilter = filters.activeCount > 0,
                onClearStoreFilter = extensionsViewModel::clearStores,
                onShowLanguage = extensionsViewModel::toggleLanguage,
                onOpenFilter = onOpenFilter,
                onLongClickItem = { extension ->
                    when (extension) {
                        is AnimeExtension.Available -> openWebsite(extension)

                        is AnimeExtension.Installed -> {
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
                onOpenExtension = { navigator.push(AnimeExtensionDetailsRoute(it.pkgName)) },
                onTrustExtension = { extensionsViewModel.trustExtension(it) },
                onUninstallExtension = { extensionsViewModel.uninstallExtension(it) },
                onUpdateExtension = extensionsViewModel::updateExtension,
                onRefresh = extensionsViewModel::findAvailableExtensions,
            )

            val cloudstreamToConfirm by extensionsViewModel.cloudstreamToConfirm.collectAsStateWithLifecycle()
            cloudstreamToConfirm?.let { extension ->
                AlertDialog(
                    title = { Text(text = extension.name) },
                    text = { Text(text = stringResource(TLMR.strings.cloudstream_install_warning)) },
                    confirmButton = {
                        TextButton(onClick = { extensionsViewModel.confirmCloudstream(isAccepted = true) }) {
                            Text(text = stringResource(MR.strings.ext_install))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { extensionsViewModel.confirmCloudstream(isAccepted = false) }) {
                            Text(text = stringResource(MR.strings.action_cancel))
                        }
                    },
                    onDismissRequest = { extensionsViewModel.confirmCloudstream(isAccepted = false) },
                )
            }

            privateExtensionToUninstall?.let { extension ->
                PrivateAnimeExtensionUninstallDialog(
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
