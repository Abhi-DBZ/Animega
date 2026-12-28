package eu.kanade.presentation.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.more.profile.ProfileCard
import eu.kanade.presentation.more.settings.widget.MenuItemArrow
import eu.kanade.presentation.more.settings.widget.MenuItemWidget
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import eu.kanade.tachiyomi.ui.more.DownloadQueueState
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.CloudOff
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.Info
import mihon.icons.materialsymbols.rounded.QueryStats
import mihon.icons.materialsymbols.rounded.Search
import mihon.icons.materialsymbols.rounded.Settings
import mihon.icons.materialsymbols.rounded.Storage
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.secondaryItemAlpha

@Composable
fun MoreScreen(
    downloadQueueStateProvider: () -> DownloadQueueState,
    downloadedOnly: Boolean,
    onDownloadedOnlyChange: (Boolean) -> Unit,
    incognitoMode: Boolean,
    onIncognitoModeChange: (Boolean) -> Unit,
    // SY -->
    showNavUpdates: Boolean,
    showNavHistory: Boolean,
    // SY <--
    navStyle: NavStyle,
    onClickTab: (TopLevelRoute) -> Unit,
    onClickProfile: () -> Unit,
    onClickSearch: () -> Unit,
    /** Null in builds that can't update themselves. */
    onClickAppUpdate: (() -> Unit)?,
    isCheckingAppUpdate: Boolean,
    onClickDownloads: () -> Unit,
    onClickCategories: () -> Unit,
    onClickStats: () -> Unit,
    onClickLibraryUpdateErrors: () -> Unit,
    onClickNetworkStream: () -> Unit,
    onClickStorage: () -> Unit,
    onClickDataAndStorage: () -> Unit,
    onClickPlayerSettings: () -> Unit,
    onClickSettings: () -> Unit,
    onClickAbout: () -> Unit,
) {
    val groups = listOf(
        navStyle.moreTabs.map { tab ->
            val isUpdates = tab == TopLevelRoute.Updates
            MenuEntry(
                // Plain "Updates" reads like updates of the app
                title = if (isUpdates) {
                    stringResource(TLMR.strings.library_updates)
                } else {
                    tab.options(isSelected = false).title
                },
                subtitle = if (isUpdates) stringResource(TLMR.strings.library_updates_summary) else null,
                icon = tab.menuIcon(),
                onClick = { onClickTab(tab) },
            )
        },
        listOfNotNull(
            onClickAppUpdate?.let {
                MenuEntry(
                    title = stringResource(TLMR.strings.app_update),
                    subtitle = "${stringResource(MR.strings.version)} ${BuildConfig.VERSION_NAME}",
                    icon = Icons.Outlined.SystemUpdate,
                    onClick = it,
                    trailing = { AppUpdateState(isChecking = isCheckingAppUpdate) },
                )
            },
            MenuEntry(
                title = stringResource(MR.strings.label_settings),
                icon = MaterialSymbols.Rounded.Settings,
                onClick = onClickSettings,
            ),
            MenuEntry(
                title = stringResource(AYMR.strings.label_player_settings),
                icon = Icons.Outlined.VideoSettings,
                onClick = onClickPlayerSettings,
            ),
            MenuEntry(
                title = stringResource(MR.strings.label_data_storage),
                icon = MaterialSymbols.Rounded.Storage,
                onClick = onClickDataAndStorage,
            ),
        ),
        listOf(
            MenuEntry(
                title = stringResource(TLMR.strings.downloads_library_title),
                subtitle = downloadQueueSummary(downloadQueueStateProvider())
                    ?: stringResource(TLMR.strings.downloads_more_summary),
                badgeCount = downloadQueueStateProvider().pendingCount,
                icon = MaterialSymbols.Rounded.Download,
                onClick = onClickDownloads,
            ),
            MenuEntry(
                title = stringResource(AYMR.strings.general_categories),
                icon = MaterialSymbols.AutoMirroredRounded.Label,
                onClick = onClickCategories,
            ),
            MenuEntry(
                title = stringResource(MR.strings.label_stats),
                icon = MaterialSymbols.Rounded.QueryStats,
                onClick = onClickStats,
            ),
            MenuEntry(
                title = stringResource(TLMR.strings.label_library_update_errors),
                icon = Icons.Outlined.SyncProblem,
                onClick = onClickLibraryUpdateErrors,
            ),
            MenuEntry(
                title = stringResource(TLMR.strings.network_stream),
                subtitle = stringResource(TLMR.strings.network_stream_summary),
                icon = Icons.Outlined.Link,
                onClick = onClickNetworkStream,
            ),
        ),
        listOf(
            MenuEntry(
                title = stringResource(MR.strings.pref_category_about),
                icon = MaterialSymbols.Rounded.Info,
                onClick = onClickAbout,
            ),
        ),
    )

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(title = stringResource(MR.strings.label_more), scrollBehavior = scrollBehavior)
        },
    ) { contentPadding ->
        ScrollbarLazyColumn(contentPadding = contentPadding) {
            item {
                Row(
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProfileCard(onClick = onClickProfile, modifier = Modifier.weight(1f))
                    SearchButton(onClick = onClickSearch)
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ModeTile(
                        title = stringResource(MR.strings.label_downloaded_only),
                        subtitle = stringResource(MR.strings.downloaded_only_summary),
                        icon = MaterialSymbols.Rounded.CloudOff,
                        checked = downloadedOnly,
                        onCheckedChange = onDownloadedOnlyChange,
                    )
                    ModeTile(
                        title = stringResource(MR.strings.pref_incognito_mode),
                        subtitle = stringResource(AYMR.strings.pref_incognito_mode_summary),
                        icon = ImageVector.vectorResource(R.drawable.ic_glasses_24dp),
                        checked = incognitoMode,
                        onCheckedChange = onIncognitoModeChange,
                    )
                }
            }
            groups.fastForEach { group ->
                itemsIndexed(group) { index, entry ->
                    val isLast = index == group.lastIndex
                    MenuItemWidget(
                        title = entry.title,
                        subtitle = entry.subtitle,
                        icon = entry.icon,
                        badgeCount = entry.badgeCount,
                        isFirst = index == 0,
                        isLast = isLast,
                        onClick = entry.onClick,
                        modifier = Modifier.padding(bottom = if (isLast) 12.dp else 0.dp),
                        trailing = entry.trailing,
                    )
                }
            }
        }
    }
}

private data class MenuEntry(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val subtitle: String? = null,
    val badgeCount: Int = 0,
    val trailing: @Composable () -> Unit = { MenuItemArrow(selected = false) },
)

@Composable
private fun TopLevelRoute.menuIcon(): ImageVector = when (this) {
    TopLevelRoute.MangaLibrary -> Icons.Outlined.CollectionsBookmark
    TopLevelRoute.Updates -> ImageVector.vectorResource(R.drawable.ic_updates_outline_24dp)
    TopLevelRoute.History -> Icons.Outlined.History
    else -> Icons.Outlined.Explore
}

/** Opens the search in all settings, next to the profile. */
@Composable
private fun SearchButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Search,
                contentDescription = stringResource(MR.strings.action_search_settings),
            )
        }
    }
}

@Composable
private fun AppUpdateState(isChecking: Boolean) {
    if (isChecking) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
        return
    }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Text(
            text = stringResource(TLMR.strings.app_update_check),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/**
 * A mode of the whole app, filled with colour while it's on.
 */
@Composable
private fun RowScope.ModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .semantics { role = Role.Switch },
        shape = RoundedCornerShape(if (checked) 28.dp else 20.dp),
        color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null)
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(if (checked) MR.strings.on else MR.strings.off),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                modifier = Modifier.secondaryItemAlpha(),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun downloadQueueSummary(downloadQueueState: DownloadQueueState): String? {
    return when (downloadQueueState) {
        DownloadQueueState.Stopped -> null

        is DownloadQueueState.Paused -> {
            val pending = downloadQueueState.pending
            if (pending == 0) {
                stringResource(MR.strings.paused)
            } else {
                "${stringResource(MR.strings.paused)} • ${
                    pluralStringResource(
                        MR.plurals.download_queue_summary,
                        count = pending,
                        pending,
                    )
                }"
            }
        }

        is DownloadQueueState.Downloading -> {
            val pending = downloadQueueState.pending
            pluralStringResource(
                MR.plurals.download_queue_summary,
                count = pending,
                pending,
            )
        }
    }
}
