package eu.kanade.tachiyomi.ui.main

import android.animation.ValueAnimator
import android.app.Activity
import android.app.SearchManager
import android.app.assist.AssistContent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.animation.doOnEnd
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.util.Consumer
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.ResultEventBus
import androidx.navigation3.runtime.result.rememberResultEventBus
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import animetail.feature.mpvfiles.MpvConfig
import dev.zacsweers.metro.Inject
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.source.anime.interactor.GetAnimeIncognitoState
import eu.kanade.domain.source.manga.interactor.GetMangaIncognitoState
import eu.kanade.presentation.components.AppStateBanners
import eu.kanade.presentation.components.CoverFlightLayout
import eu.kanade.presentation.components.DownloadedOnlyBannerBackgroundColor
import eu.kanade.presentation.components.IncognitoModeBannerBackgroundColor
import eu.kanade.presentation.components.IndexingBannerBackgroundColor
import eu.kanade.presentation.components.coverPageFade
import eu.kanade.presentation.components.libraryprogress.LibraryProgressBannerBackgroundColor
import eu.kanade.presentation.components.rememberCoverFlightNavEntryDecorator
import eu.kanade.presentation.more.AppMigratingScreen
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoreDeepLinkEvent
import eu.kanade.presentation.more.settings.screen.openSettings
import eu.kanade.tachiyomi.App
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.core.common.Constants
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadCache
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadCache
import eu.kanade.tachiyomi.data.library.LibraryJobCanceller
import eu.kanade.tachiyomi.data.library.LibraryJobProgress
import eu.kanade.tachiyomi.data.notification.NotificationReceiver
import eu.kanade.tachiyomi.data.player.service.HttpServerService
import eu.kanade.tachiyomi.extension.anime.AnimeExtensionManager
import eu.kanade.tachiyomi.extension.manga.MangaExtensionManager
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.ui.deeplink.DeepLinkScreenType
import eu.kanade.tachiyomi.ui.home.TabEvent
import eu.kanade.tachiyomi.ui.player.ExternalIntents
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.player.cast.CastProgressSync
import eu.kanade.tachiyomi.ui.player.cast.components.CastBubble
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.isNavigationBarNeedsScrim
import eu.kanade.tachiyomi.util.system.requiresTabletUi
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.system.updaterEnabled
import eu.kanade.tachiyomi.util.view.setComposeContent
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import mihon.app.di.AppGraph
import mihon.app.di.appGraph
import mihon.core.metro.metroGraph
import mihon.core.migration.Migrator
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.AnimeTrackInfoDialogRoute
import mihon.core.navigation.AssistContentManager
import mihon.core.navigation.BrowseAnimeSourceRoute
import mihon.core.navigation.BrowseMangaSourceRoute
import mihon.core.navigation.DeepLinkAnimeRoute
import mihon.core.navigation.DeepLinkMangaRoute
import mihon.core.navigation.EpisodeOptionsDialogRoute
import mihon.core.navigation.ExtensionStoresRoute
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.GlobalMangaSearchRoute
import mihon.core.navigation.HomeRoute
import mihon.core.navigation.LocalAssistContentManager
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.MangaTrackInfoDialogRoute
import mihon.core.navigation.Navigator
import mihon.core.navigation.NavigatorDisplay
import mihon.core.navigation.NewUpdateRoute
import mihon.core.navigation.OnboardingRoute
import mihon.core.navigation.RestoreBackupRoute
import mihon.core.navigation.StorageRoute
import mihon.core.navigation.TitleInfoRoute
import mihon.core.navigation.appEntries
import mihon.core.navigation.isCoverPage
import mihon.core.navigation.rememberNavigator
import mihon.core.navigation.rememberOverlaySheetSceneStrategy
import mihon.core.navigation.rememberTwoPaneSettingsSceneStrategy
import mihon.data.cache.ChapterCache
import mihon.domain.database.repository.DatabaseRepository
import mihon.presentation.core.util.isTabletUi
import soup.compose.material.motion.animation.materialSharedAxisX
import soup.compose.material.motion.animation.rememberSlideDistance
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class MainActivity : BaseActivity() {

    private val graph: AppGraph by lazy { metroGraph() }

    private var tabletUiLayout = false

    override fun attachBaseContext(newBase: Context) {
        tabletUiLayout = newBase.resources.configuration.requiresTabletUi(newBase.appGraph.uiPreferences)
        super.attachBaseContext(newBase)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // The tablet layout is fixed in the base context when the activity attaches, so a rotation
        // that flips it would leave the wrong one. Recreating only then keeps a plain rotation (like
        // coming back from the landscape player) from rebuilding the whole screen.
        if (newConfig.requiresTabletUi(appGraph.uiPreferences) != tabletUiLayout) {
            recreate()
        }
    }

    @Inject lateinit var libraryPreferences: LibraryPreferences

    @Inject lateinit var libraryJobProgress: LibraryJobProgress

    @Inject lateinit var preferences: BasePreferences

    @Inject lateinit var animeDownloadCache: AnimeDownloadCache

    @Inject lateinit var downloadCache: MangaDownloadCache

    @Inject lateinit var chapterCache: ChapterCache

    @Inject lateinit var databaseRepository: DatabaseRepository

    private val isAppMigrating = MutableStateFlow(Migrator.isRunning)

    @Inject lateinit var getAnimeIncognitoState: GetAnimeIncognitoState

    @Inject lateinit var getMangaIncognitoState: GetMangaIncognitoState

    @Inject lateinit var animeExtensionManager: AnimeExtensionManager

    @Inject lateinit var mangaExtensionManager: MangaExtensionManager

    // To be checked by splash screen. If true then splash screen will be removed.
    var ready = false

    /** Whether the wait is explained on the screen, so the splash screen doesn't have to hide it. */
    private var isWaitShown = false

    private var navigator: Navigator? = null

    private val assistContentManager = AssistContentManager()

    // AM -->
    @Inject lateinit var mpvConfig: MpvConfig
    // <-- AM

    /** Some phones keep an app at 60 Hz until it asks for more, which makes scrolling look rough. */
    private fun useHighestRefreshRate() {
        val display = ContextCompat.getDisplayOrDefault(this)
        val current = display.mode
        val fastest = display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .maxByOrNull { it.refreshRate }
            ?: return
        window.attributes = window.attributes.apply { preferredDisplayModeId = fastest.modeId }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        registerSecureActivity(this)
        graph.inject(this)
        val isLaunch = savedInstanceState == null

        // Prevent splash screen showing up on configuration changes
        val splashScreen = if (isLaunch) installSplashScreen() else null

        super.onCreate(savedInstanceState)
        useHighestRefreshRate()

        lifecycleScope.launch {
            Migrator.awaitAndRelease()
            isAppMigrating.value = false
        }
        // Uncaught on purpose: a failed database migration otherwise leaves the migrating screen up for good,
        // while the crash screen tells what went wrong and lets the logs be shared
        lifecycleScope.launch { databaseRepository.awaitOpen() }

        // Do not let the launcher create a new activity http://stackoverflow.com/questions/16283079
        if (!isTaskRoot) {
            finish()
            return
        }

        if (appGraph.playerPreferences.enableCast().get()) CastProgressSync.start(this)

        val app = application as App
        val isFirstStartAfterUpdate = isLaunch && app.isFirstStartAfterUpdate
        app.isFirstStartAfterUpdate = false
        isWaitShown = isFirstStartAfterUpdate

        setComposeContent {
            val appMigrating by isAppMigrating.collectAsState()
            val databaseMigrating by databaseRepository.isMigrating.collectAsState()
            val migrating = appMigrating || databaseMigrating
            var migratingSince by remember { mutableStateOf(if (migrating) TimeSource.Monotonic.markNow() else null) }
            LaunchedEffect(migrating) {
                val since = migratingSince
                if (migrating) {
                    if (since == null) migratingSince = TimeSource.Monotonic.markNow()
                } else if (since != null) {
                    // A migration that finishes right away would otherwise only flash the screen
                    delay(MIGRATING_SCREEN_MIN_DURATION - since.elapsedNow())
                    migratingSince = null
                }
            }
            if (migrating || migratingSince != null) {
                AppMigratingScreen()
                // Release the splash screen so the reason for the wait shows
                LaunchedEffect(Unit) { isWaitShown = true }
                return@setComposeContent
            }

            // The first start of a new version is slow, as Android has to prepare the app anew
            var isAppStarted by remember { mutableStateOf(!isFirstStartAfterUpdate) }
            var isFinishingUpdate by remember { mutableStateOf(isFirstStartAfterUpdate) }
            if (isFirstStartAfterUpdate) {
                LaunchedEffect(Unit) {
                    // Draws the screen before the app gets busy with its first page
                    delay(UPDATE_SCREEN_LEAD)
                    isAppStarted = true
                    withTimeoutOrNull(UPDATE_SCREEN_MAX_DURATION) {
                        while (!ready) delay(READY_CHECK_INTERVAL)
                    }
                    isFinishingUpdate = false
                }
            }
            if (!isAppStarted) {
                AppMigratingScreen(summary = stringResource(TLMR.strings.update_finishing_summary))
                return@setComposeContent
            }

            val context = LocalContext.current

            var incognito by remember { mutableStateOf(false) }
            var incognitoAnime by remember { mutableStateOf(false) }
            val downloadOnly by preferences.downloadedOnly.collectAsState()
            val indexing by downloadCache.isInitializing.collectAsState()
            val indexingAnime by animeDownloadCache.isInitializing.collectAsState()
            val showProgressBanner by libraryPreferences.showProgressBanner.collectAsState()
            val progressBannerStyle by libraryPreferences.progressBannerStyle.collectAsState()
            val progressBannerExpanded by libraryPreferences.progressBannerExpanded.collectAsState()
            val libraryJobs by libraryJobProgress.state.collectAsState()
            val progressBannerVisible = showProgressBanner && !libraryJobs.isIdle

            val isSystemInDarkTheme = isSystemInDarkTheme()
            val statusBarBackgroundColor = when {
                progressBannerVisible -> LibraryProgressBannerBackgroundColor
                indexing || indexingAnime -> IndexingBannerBackgroundColor
                downloadOnly -> DownloadedOnlyBannerBackgroundColor
                incognito || incognitoAnime -> IncognitoModeBannerBackgroundColor
                else -> MaterialTheme.colorScheme.surface
            }
            LaunchedEffect(isSystemInDarkTheme, statusBarBackgroundColor) {
                // Draw edge-to-edge and set system bars color to transparent
                val lightStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
                val darkStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                enableEdgeToEdge(
                    statusBarStyle = if (statusBarBackgroundColor.luminance() > 0.5) lightStyle else darkStyle,
                    navigationBarStyle = if (isSystemInDarkTheme) darkStyle else lightStyle,
                )
            }

            val navigator = rememberNavigator(HomeRoute)
            val twoPaneStrategy = rememberTwoPaneSettingsSceneStrategy<NavKey>()
            val overlaySheetSceneStrategy = rememberOverlaySheetSceneStrategy<NavKey>()
            val resultEventBus = rememberResultEventBus()
            val resultEventBusNavEntryDecorator = rememberResultEventBusNavEntryDecorator<NavKey>(
                resultEventBus = resultEventBus,
            )

            CompositionLocalProvider(
                LocalNavigator provides navigator,
                LocalAssistContentManager provides assistContentManager,
            ) {
                LaunchedEffect(navigator) {
                    this@MainActivity.navigator = navigator

                    if (isLaunch) {
                        // Set start screen
                        handleIntentAction(intent, navigator, resultEventBus)

                        // Reset Incognito Mode on relaunch
                        preferences.incognitoMode.set(false)
                    }
                }

                val currentRoute = navigator.current
                LaunchedEffect(currentRoute) {
                    (currentRoute as? BrowseMangaSourceRoute)?.sourceId
                        .let(getMangaIncognitoState::subscribe)
                        .collectLatest { incognito = it }
                }

                LaunchedEffect(currentRoute) {
                    (currentRoute as? BrowseAnimeSourceRoute)?.sourceId
                        .let(getAnimeIncognitoState::subscribe)
                        .collectLatest { incognitoAnime = it }
                }

                val scaffoldInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)
                Scaffold(
                    topBar = {
                        AppStateBanners(
                            downloadedOnlyMode = downloadOnly,
                            incognitoMode = incognito || incognitoAnime,
                            indexing = indexing || indexingAnime,
                            libraryJobs = libraryJobs.takeIf { showProgressBanner },
                            progressBannerStyle = progressBannerStyle,
                            progressBannerExpanded = progressBannerExpanded,
                            onProgressBannerExpandedChange = libraryPreferences.progressBannerExpanded::set,
                            onCancelLibraryJobs = {
                                lifecycleScope.launchIO { LibraryJobCanceller.cancelUpdatesAndSync(applicationContext) }
                            },
                            modifier = Modifier.windowInsetsPadding(scaffoldInsets),
                        )
                    },
                    contentWindowInsets = scaffoldInsets,
                ) { contentPadding ->
                    // Consume insets already used by app state banners
                    Box {
                        val slideDistance = rememberSlideDistance()
                        CoverFlightLayout {
                            NavigatorDisplay(
                                navigator = navigator,
                                sceneStrategies = listOf(twoPaneStrategy, overlaySheetSceneStrategy),
                                transitionSpec = {
                                    if (targetState.isCoverPage) {
                                        coverPageFade()
                                    } else {
                                        materialSharedAxisX(forward = true, slideDistance = slideDistance)
                                    }
                                },
                                popTransitionSpec = {
                                    if (initialState.isCoverPage) {
                                        coverPageFade()
                                    } else {
                                        materialSharedAxisX(forward = false, slideDistance = slideDistance)
                                    }
                                },
                                predictivePopTransitionSpec = {
                                    if (initialState.isCoverPage) {
                                        coverPageFade()
                                    } else {
                                        materialSharedAxisX(forward = false, slideDistance = slideDistance)
                                    }
                                },
                                entryDecorators = listOf(
                                    rememberSaveableStateHolderNavEntryDecorator(),
                                    rememberViewModelStoreNavEntryDecorator(),
                                    resultEventBusNavEntryDecorator,
                                    rememberCoverFlightNavEntryDecorator(),
                                ),
                                entryProvider = entryProvider {
                                    appEntries()
                                },
                                modifier = Modifier
                                    .padding(contentPadding)
                                    .consumeWindowInsets(contentPadding),
                            )
                        }
                        // Draw navigation bar scrim when needed
                        if (remember { isNavigationBarNeedsScrim() }) {
                            Spacer(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
                                    .alpha(0.8f)
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                            )
                        }
                        CastBubble(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 8.dp),
                        )
                    }
                }

                // Pop source-related routes when incognito mode is turned off
                LaunchedEffect(Unit) {
                    preferences.incognitoMode.changes()
                        .drop(1)
                        .filter { !it }
                        .onEach {
                            val route = navigator.current
                            if ((
                                    route is BrowseMangaSourceRoute ||
                                        (route is MangaRoute && route.fromSource)
                                    ) ||
                                (
                                    route is BrowseAnimeSourceRoute ||
                                        (route is AnimeRoute && route.fromSource)
                                    )
                            ) {
                                navigator.popToRoot()
                            }
                        }
                        .launchIn(this)
                }

                HandleOnNewIntent(
                    context = context,
                    navigator = navigator,
                    resultEventBus = resultEventBus,
                )

                if (isLaunch) {
                    CheckForUpdates()
                }
                ShowOnboarding()
            }

            AnimatedVisibility(visible = isFinishingUpdate, enter = EnterTransition.None, exit = fadeOut()) {
                AppMigratingScreen(summary = stringResource(TLMR.strings.update_finishing_summary))
            }
        }

        val startTime = System.currentTimeMillis()
        splashScreen?.setKeepOnScreenCondition {
            val elapsed = System.currentTimeMillis() - startTime
            !isWaitShown && (elapsed <= SPLASH_MIN_DURATION || (!ready && elapsed <= SPLASH_MAX_DURATION))
        }
        setSplashScreenExitAnimation(splashScreen)

        if (isLaunch && libraryPreferences.autoClearItemCache.get()) {
            lifecycleScope.launchIO {
                chapterCache.clear()
            }
        }

        externalPlayerResult = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result: ActivityResult ->
            if (result.resultCode == Activity.RESULT_OK) {
                val animeId = savedInstanceState?.getLong(SAVED_STATE_ANIME_KEY)
                val episodeId = savedInstanceState?.getLong(SAVED_STATE_EPISODE_KEY)

                if (animeId != null && episodeId != null) {
                    runBlocking {
                        ExternalIntents.externalIntents(this@MainActivity).initAnime(animeId, episodeId)
                    }
                }

                ExternalIntents.externalIntents(this@MainActivity).onActivityResult(this@MainActivity, result.data)
            }
        }
    }

    override fun reportFullyDrawn() {
        try {
            super.reportFullyDrawn()
        } catch (e: SecurityException) {
            // Some Samsung Android 9 to 11 builds deny the platform's fully drawn broadcast
            // and the report only feeds startup metrics, so it shouldn't crash the app
            logcat(LogPriority.WARN, e)
        }
    }

    override fun onProvideAssistContent(outContent: AssistContent) {
        super.onProvideAssistContent(outContent)
        val navigator = navigator ?: return
        val route = navigator.routes.lastOrNull {
            it !is MangaTrackInfoDialogRoute &&
                it !is AnimeTrackInfoDialogRoute &&
                it !is EpisodeOptionsDialogRoute
        } ?: return
        assistContentManager.urlFor(route, navigator.routes)?.let { outContent.webUri = it.toUri() }
    }

    @Composable
    private fun HandleOnNewIntent(
        context: Context,
        navigator: Navigator,
        resultEventBus: ResultEventBus,
    ) {
        LaunchedEffect(Unit) {
            callbackFlow {
                val componentActivity = context as ComponentActivity
                val consumer = Consumer<Intent> { trySend(it) }
                componentActivity.addOnNewIntentListener(consumer)
                awaitClose { componentActivity.removeOnNewIntentListener(consumer) }
            }
                .collectLatest { handleIntentAction(it, navigator, resultEventBus) }
        }
    }

    @Composable
    private fun CheckForUpdates() {
        val context = LocalContext.current
        val navigator = LocalNavigator.current

        // App updates
        LaunchedEffect(Unit) {
            if (updaterEnabled) {
                try {
                    val result = context.appGraph.updateChecker.checkForUpdate()
                    if (
                        result is GetApplicationRelease.Result.NewUpdate &&
                        navigator.routes.none { it is NewUpdateRoute }
                    ) {
                        val updateRoute = NewUpdateRoute(
                            versionName = result.release.version,
                            changelogInfo = result.release.info,
                            releaseLink = result.release.releaseLink,
                            downloadLink = result.release.downloadLink,
                            downloadSize = result.release.downloadSize,
                        )
                        navigator.push(updateRoute)
                    }
                } catch (e: Exception) {
                    logcat(LogPriority.ERROR, e)
                }
            }
        }

        // Extensions updates
        LaunchedEffect(Unit) {
            animeExtensionManager.checkForUpdates()
            mangaExtensionManager.checkForUpdates()
        }
    }

    @Composable
    private fun ShowOnboarding() {
        val navigator = LocalNavigator.current

        LaunchedEffect(Unit) {
            if (!preferences.shownOnboardingFlow.get() && OnboardingRoute !in navigator.routes) {
                navigator.push(OnboardingRoute)
            }
        }
    }

    /**
     * Sets custom splash screen exit animation on devices prior to Android 12.
     *
     * When custom animation is used, status and navigation bar color will be set to transparent and will be restored
     * after the animation is finished.
     */
    @Suppress("Deprecation")
    private fun setSplashScreenExitAnimation(splashScreen: SplashScreen?) {
        val root = findViewById<View>(android.R.id.content)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && splashScreen != null) {
            window.statusBarColor = Color.TRANSPARENT
            window.navigationBarColor = Color.TRANSPARENT

            splashScreen.setOnExitAnimationListener { splashProvider ->
                // For some reason the SplashScreen applies (incorrect) Y translation to the iconView
                splashProvider.iconView.translationY = 0F

                val activityAnim = ValueAnimator.ofFloat(1F, 0F).apply {
                    interpolator = LinearOutSlowInInterpolator()
                    duration = SPLASH_EXIT_ANIM_DURATION
                    addUpdateListener { va ->
                        val value = va.animatedValue as Float
                        root.translationY = value * 16.dpToPx
                    }
                }

                val splashAnim = ValueAnimator.ofFloat(1F, 0F).apply {
                    interpolator = FastOutSlowInInterpolator()
                    duration = SPLASH_EXIT_ANIM_DURATION
                    addUpdateListener { va ->
                        val value = va.animatedValue as Float
                        splashProvider.view.alpha = value
                    }
                    doOnEnd {
                        splashProvider.remove()
                    }
                }

                activityAnim.start()
                splashAnim.start()
            }
        }
    }

    private fun handleIntentAction(
        intent: Intent,
        navigator: Navigator,
        resultEventBus: ResultEventBus,
    ): Boolean {
        val notificationId = intent.getIntExtra("notificationId", -1)
        if (notificationId > -1) {
            NotificationReceiver.dismissNotification(
                applicationContext,
                notificationId,
                intent.getIntExtra("groupId", 0),
            )
        }

        val tabToOpen = when (intent.action) {
            Constants.SHORTCUT_ANIMELIB -> TabEvent.AnimeLibrary()

            Constants.SHORTCUT_LIBRARY -> TabEvent.MangaLibrary()

            Constants.SHORTCUT_MANGA -> {
                val idToOpen = intent.extras?.getLong(Constants.MANGA_EXTRA) ?: return false
                navigator.popToRoot()
                TabEvent.MangaLibrary(idToOpen)
            }

            Constants.SHORTCUT_ANIME -> {
                val idToOpen = intent.extras?.getLong(Constants.ANIME_EXTRA) ?: return false
                navigator.popToRoot()
                TabEvent.AnimeLibrary(idToOpen)
            }

            Constants.SHORTCUT_UPDATES -> {
                navigator.popToRoot()
                TabEvent.Updates
            }

            Constants.SHORTCUT_HISTORY -> {
                navigator.popToRoot()
                TabEvent.History
            }

            Constants.SHORTCUT_SOURCES -> TabEvent.Browse(false)

            Constants.SHORTCUT_ANIMEEXTENSIONS -> TabEvent.Browse(true, true)

            Constants.SHORTCUT_EXTENSIONS -> TabEvent.Browse(true)

            Constants.SHORTCUT_DOWNLOADS -> {
                navigator.popToRoot()
                TabEvent.More(toDownloads = true)
            }

            Constants.SHORTCUT_ANIME_DOWNLOADS -> {
                navigator.popToRoot()
                TabEvent.More(toDownloads = true)
            }

            Constants.SHORTCUT_ANIME_STORAGE -> {
                navigator.popToRoot()
                navigator.push(StorageRoute)
                null
            }

            Constants.SHOW_TITLE_INFO -> {
                val id = intent.getLongExtra(Constants.TITLE_INFO_ID_EXTRA, -1)
                if (id < 0) return false
                navigator.popToRoot()
                navigator.push(
                    TitleInfoRoute(id, anime = intent.getBooleanExtra(Constants.TITLE_INFO_ANIME_EXTRA, true)),
                )
                null
            }

            Intent.ACTION_APPLICATION_PREFERENCES -> {
                navigator.popToRoot()
                navigator.openSettings(twoPane = resources.configuration.isTabletUi())
                null
            }

            Intent.ACTION_SEARCH, Intent.ACTION_SEND, "com.google.android.gms.actions.SEARCH_ACTION" -> {
                // If the intent match the "standard" Android search intent
                // or the Google-specific search intent (triggered by saying or typing "search *query* on *Tachiyomi*" in Google Search/Google Assistant)

                // Get the search query provided in extras, and if not null, perform a global search with it.
                val query = intent.getStringExtra(SearchManager.QUERY)
                    ?: intent.getStringExtra(Intent.EXTRA_TEXT)

                if (!query.isNullOrEmpty()) {
                    val screenType = intent.getStringExtra(INTENT_SEARCH_TYPE).orEmpty()
                        .ifBlank { "ANIME" }
                        .let(DeepLinkScreenType::valueOf)

                    when (screenType) {
                        DeepLinkScreenType.MANGA -> {
                            navigator.replaceAll(GlobalMangaSearchRoute(query))
                            navigator.push(DeepLinkMangaRoute(query))
                        }

                        DeepLinkScreenType.ANIME -> {
                            navigator.replaceAll(GlobalAnimeSearchRoute(query))
                            navigator.push(DeepLinkAnimeRoute(query))
                        }
                    }
                }
                null
            }

            INTENT_SEARCH -> { // Used by extensions (url intent handlers)
                val query = intent.getStringExtra(INTENT_SEARCH_QUERY)
                if (!query.isNullOrEmpty()) {
                    val filter = intent.getStringExtra(INTENT_SEARCH_FILTER)
                    navigator.replaceAll(GlobalMangaSearchRoute(query, filter))
                }
                null
            }

            INTENT_ANIMESEARCH -> { // Same as above
                val query = intent.getStringExtra(INTENT_SEARCH_QUERY)
                if (!query.isNullOrEmpty()) {
                    val filter = intent.getStringExtra(INTENT_SEARCH_FILTER)
                    navigator.replaceAll(GlobalAnimeSearchRoute(query, filter))
                }
                null
            }

            Intent.ACTION_VIEW -> {
                // Handling opening of backup files
                if (intent.data.toString().endsWith(".tachibk")) {
                    navigator.replaceAll(RestoreBackupRoute(intent.data.toString()))
                }
                // Deep link to add manga extension store
                else if (intent.isAddMangaExtensionStoreIntent()) {
                    intent.data?.getQueryParameter("url")?.let { repoUrl ->
                        navigator.replaceAll(ExtensionStoresRoute(isManga = true))
                        resultEventBus.sendResult(ExtensionStoreDeepLinkEvent(repoUrl))
                    }
                }
                // Deep link to add anime extension store
                else if (intent.isAddAnimeExtensionStoreIntent()) {
                    intent.data?.getQueryParameter("url")?.let { repoUrl ->
                        navigator.replaceAll(ExtensionStoresRoute(isManga = false))
                        resultEventBus.sendResult(ExtensionStoreDeepLinkEvent(repoUrl))
                    }
                }
                null
            }

            else -> return false
        }

        if (tabToOpen != null) {
            resultEventBus.sendResult<TabEvent>(tabToOpen)
        }

        ready = true
        return true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        ExternalIntents.externalIntents(this).animeId?.let {
            outState.putLong(SAVED_STATE_ANIME_KEY, it)
        }
        ExternalIntents.externalIntents(this).episodeId?.let {
            outState.putLong(SAVED_STATE_EPISODE_KEY, it)
        }
    }

    // AM -->
    override fun onResume() {
        super.onResume()
        mpvConfig.copyFiles()
    }

    // <-- AM

    private fun Intent.isAddMangaExtensionStoreIntent(): Boolean {
        return (scheme == "tachiyomi" && data?.host == "add-repo") ||
            (scheme == "mihon" && data?.host == "extension-store")
    }

    private fun Intent.isAddAnimeExtensionStoreIntent(): Boolean {
        return (scheme == "animetail" && data?.host == "add-repo") ||
            (scheme == "animetail" && data?.host == "extension-store")
    }
    companion object {
        const val INTENT_SEARCH = "eu.kanade.tachiyomi.SEARCH"
        const val INTENT_ANIMESEARCH = "eu.kanade.tachiyomi.ANIMESEARCH"
        const val INTENT_SEARCH_QUERY = "query"
        const val INTENT_SEARCH_FILTER = "filter"
        const val INTENT_SEARCH_TYPE = "type"

        const val SAVED_STATE_ANIME_KEY = "saved_state_anime_key"
        const val SAVED_STATE_EPISODE_KEY = "saved_state_episode_key"

        private var externalPlayerResult: ActivityResultLauncher<Intent>? = null

        suspend fun startPlayerActivity(
            context: Context,
            animeId: Long,
            episodeId: Long,
            extPlayer: Boolean,
            sourceId: Long? = null,
            video: Video? = null,
            hosterIndex: Int = -1,
            videoIndex: Int = -1,
            hosterList: List<Hoster>? = null,
        ) {
            if (extPlayer) {
                // Resolving the link can take seconds; the dialogs that call this close right away
                // and would cancel the launch with them.
                withContext(NonCancellable) {
                    startExternalPlayer(context, animeId, episodeId, sourceId, video)
                }
            } else {
                context.startActivity(
                    PlayerActivity.newIntent(
                        context,
                        animeId,
                        episodeId,
                        hosterList,
                        hosterIndex,
                        videoIndex,
                    ),
                )
            }
        }

        private suspend fun startExternalPlayer(
            context: Context,
            animeId: Long,
            episodeId: Long,
            sourceId: Long?,
            video: Video?,
        ) {
            withUIContext { context.toast(TLMR.strings.opening_external_player) }
            var extVideo = video
            if (extVideo != null && extVideo.usesHttpServer()) {
                val sourceId = sourceId ?: (context.appGraph.getAnime.await(animeId)?.source ?: -1L)
                val (success, port) = startHttpServerService(context, sourceId)
                if (!success) {
                    withUIContext { context.toast(AYMR.strings.http_server_start_failure) }
                    return
                }
                extVideo = extVideo.copyHttpServer(port)
            }
            val intent = try {
                ExternalIntents.newIntent(context, animeId, episodeId, extVideo)
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e)
                withUIContext { context.toast(e.message) }
                null
            } ?: return
            externalPlayerResult?.launch(intent) ?: return
        }

        suspend fun startHttpServerService(
            context: Context,
            sourceId: Long,
            timeout: Duration = 5.seconds,
        ): Pair<Boolean, Int> {
            val sourceManager = context.appGraph.animeSourceManager
            val source = sourceManager.get(sourceId) as? AnimeHttpSource
            if (source?.createHttpServer() == null) {
                return Pair(false, 0)
            }

            HttpServerService.resetIsRunning()
            context.startService(
                Intent(context, HttpServerService::class.java)
                    .putExtra(HttpServerService.EXTRA_SOURCE_ID, sourceId),
            )

            val ready = withTimeoutOrNull(timeout) {
                HttpServerService.isRunning.first { it }
            }

            return Pair(ready == true, HttpServerService.port)
        }
    }
}

// Splash screen
private const val SPLASH_MIN_DURATION = 600 // ms, long enough for the logo to draw itself
private const val SPLASH_MAX_DURATION = 2000 // ms
private const val SPLASH_EXIT_ANIM_DURATION = 400L // ms

private val MIGRATING_SCREEN_MIN_DURATION = 1.seconds

private val UPDATE_SCREEN_LEAD = 300.milliseconds
private val UPDATE_SCREEN_MAX_DURATION = 10.seconds
private val READY_CHECK_INTERVAL = 50.milliseconds
