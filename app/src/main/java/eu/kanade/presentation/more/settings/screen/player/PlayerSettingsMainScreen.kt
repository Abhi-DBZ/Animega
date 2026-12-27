package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.navigation3.runtime.NavKey
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.UpIcon
import eu.kanade.presentation.more.settings.widget.MenuItemWidget
import eu.kanade.presentation.more.settings.widget.SettingsSearchButton
import kotlinx.serialization.Serializable
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.Navigator
import mihon.core.navigation.PlayerSettingsCustomButtonRoute
import mihon.core.navigation.PlayerSettingsEditorRoute
import mihon.core.navigation.SettingsSearchRoute
import mihon.presentation.core.util.isTabletUi
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

@Serializable
data class PlayerSettingsMainScreen(val mainSettings: Boolean) : NavKey {

    @Composable
    private fun getPalerSurface(): Color {
        val surface = MaterialTheme.colorScheme.surface
        val dark = isSystemInDarkTheme()
        return remember(surface, dark) {
            val arr = FloatArray(3)
            ColorUtils.colorToHSL(surface.toArgb(), arr)
            arr[2] = if (dark) {
                arr[2] - 0.05f
            } else {
                arr[2] + 0.02f
            }.coerceIn(0f, 1f)
            Color.hsl(arr[0], arr[1], arr[2])
        }
    }

    @Composable
    fun Content() {
        val navigator = LocalNavigator.current
        val twoPane = isTabletUi()
        val containerColor = if (twoPane) getPalerSurface() else MaterialTheme.colorScheme.surface
        val topBarState = rememberTopAppBarState()

        Scaffold(
            topBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState),
            topBar = { scrollBehavior ->
                LargeTopAppBar(
                    title = {
                        Text(
                            text = stringResource(
                                if (mainSettings) {
                                    AYMR.strings.label_player
                                } else {
                                    AYMR.strings.label_player_settings
                                },
                            ),
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                navigator.popTo { it == this }
                                navigator.pop()
                            },
                        ) {
                            UpIcon()
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = containerColor),
                    scrollBehavior = scrollBehavior,
                )
            },
            containerColor = containerColor,
            content = { contentPadding ->
                val state = rememberLazyListState()
                val indexSelected = if (twoPane) {
                    val detail = navigator.routes.takeLastWhile { it != this }.firstOrNull()
                    items.indexOfFirst { it.screen == detail }
                        .takeIf { it > -1 }
                        ?.also {
                            LaunchedEffect(Unit) {
                                // After the search field
                                state.animateScrollToItem(it + 1)
                                if (it > 0) {
                                    // Lift scroll
                                    topBarState.contentOffset = topBarState.heightOffsetLimit
                                }
                            }
                        }
                } else {
                    null
                }

                LazyColumn(
                    state = state,
                    contentPadding = contentPadding,
                ) {
                    item {
                        SettingsSearchButton(
                            onClick = { navigator.navigate(SettingsSearchRoute(isPlayer = true), twoPane) },
                        )
                    }
                    itemsIndexed(
                        items = items,
                        key = { _, item -> item.hashCode() },
                    ) { index, item ->
                        val isLast = items.getOrNull(index + 1)?.startsGroup ?: true
                        MenuItemWidget(
                            title = stringResource(item.titleRes),
                            subtitle = item.formatSubtitle(),
                            icon = item.icon,
                            index = index,
                            isFirst = index == 0 || item.startsGroup,
                            isLast = isLast,
                            selected = indexSelected == index,
                            onClick = { navigator.navigate(item.screen, twoPane) },
                            modifier = Modifier.padding(bottom = if (isLast) 12.dp else 0.dp),
                        )
                    }
                }
            },
        )
    }

    private fun Navigator.navigate(screen: NavKey, twoPane: Boolean) {
        if (twoPane) popTo { it == this@PlayerSettingsMainScreen }
        push(screen)
    }

    private companion object {
        data class Item(
            val titleRes: StringResource,
            val subtitleRes: StringResource? = null,
            val formatSubtitle: @Composable () -> String? = { subtitleRes?.let { stringResource(it) } },
            val icon: ImageVector,
            val screen: NavKey,
            val startsGroup: Boolean = false,
        )

        val items = listOf(
            Item(
                titleRes = AYMR.strings.pref_player_internal,
                subtitleRes = AYMR.strings.pref_player_internal_summary,
                icon = Icons.Outlined.PlayCircleOutline,
                screen = PlayerSettingsPlayerScreen,
            ),
            Item(
                titleRes = AYMR.strings.pref_player_gestures,
                subtitleRes = AYMR.strings.pref_player_gestures_summary,
                icon = Icons.Outlined.Gesture,
                screen = PlayerSettingsGesturesScreen,
            ),
            Item(
                titleRes = AYMR.strings.pref_player_decoder,
                subtitleRes = AYMR.strings.pref_player_decoder_summary,
                icon = Icons.Outlined.Memory,
                screen = PlayerSettingsDecoderScreen,
            ),
            Item(
                titleRes = AYMR.strings.pref_player_subtitle,
                subtitleRes = AYMR.strings.pref_player_subtitle_summary,
                icon = Icons.Outlined.Subtitles,
                screen = PlayerSettingsSubtitleScreen,
                startsGroup = true,
            ),
            Item(
                titleRes = AYMR.strings.pref_player_audio,
                subtitleRes = AYMR.strings.pref_player_audio_summary,
                icon = Icons.Outlined.Audiotrack,
                screen = PlayerSettingsAudioScreen,
            ),
            Item(
                titleRes = AYMR.strings.pref_player_custom_button,
                subtitleRes = AYMR.strings.pref_player_custom_button_summary,
                icon = Icons.Outlined.Terminal,
                screen = PlayerSettingsCustomButtonRoute,
                startsGroup = true,
            ),
            Item(
                titleRes = AYMR.strings.pref_player_editor,
                subtitleRes = AYMR.strings.pref_player_editor_summary,
                icon = Icons.Outlined.EditNote,
                screen = PlayerSettingsEditorRoute,
            ),
            Item(
                titleRes = AYMR.strings.pref_player_advanced,
                subtitleRes = AYMR.strings.pref_player_advanced_summary,
                icon = Icons.Outlined.Code,
                screen = PlayerSettingsAdvancedScreen,
            ),
        )
    }
}

/**
 * Opens player settings at [screen], or at the main player settings screen if null. In two panes, reuses open
 * player settings as the list pane and shows internal player settings when no [screen] is given.
 */
fun Navigator.openPlayerSettings(mainSettings: Boolean, screen: NavKey? = null, twoPane: Boolean) {
    if (!twoPane) {
        push(screen ?: PlayerSettingsMainScreen(mainSettings))
        return
    }
    val target = PlayerSettingsMainScreen(mainSettings)
    if (!popTo { it == target }) push(target)
    push(screen ?: PlayerSettingsPlayerScreen)
}
