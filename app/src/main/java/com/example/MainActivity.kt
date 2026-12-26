package com.example

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppUpdateState
import com.example.data.model.AdhkarCategory
import com.example.data.model.BUILTIN_RADIO_STATIONS
import com.example.data.model.KhatmahCalculator
import com.example.data.model.SurahDownloadStatus
import com.example.ui.MainViewModel
import com.example.ui.components.AlDanafFloatingBottomBar
import com.example.ui.components.AppRoutes
import com.example.ui.components.AppUpdateDialog
import com.example.ui.screens.AdhanScreen
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.DhikrReminderScreen
import com.example.ui.screens.HadithScreen
import com.example.ui.screens.HijriCalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KhatmahScreen
import com.example.ui.screens.MushafFontSetupScreen
import com.example.ui.screens.OfflineDownloadsScreen
import com.example.ui.screens.OfflineSurahPlayerScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.RadioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasmeeScreen
import com.example.ui.theme.AlDanafTheme

data class PendingWidgetAction(
    val openRoute: String?,
    val autoPlayRadio: Boolean,
    val radioStationId: String?,
    val token: Long
)

class MainActivity : ComponentActivity() {

    private var pendingWidgetAction by mutableStateOf<PendingWidgetAction?>(null)

    override fun attachBaseContext(newBase: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val config = Configuration(newBase.resources.configuration).apply {
                fontWeightAdjustment = 0
            }
            super.attachBaseContext(newBase.createConfigurationContext(config))
        } else {
            super.attachBaseContext(newBase)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIntentAction(intent)?.let { pendingWidgetAction = it }
        setContent {
            AlDanafAppRoot(
                pendingWidgetAction = pendingWidgetAction,
                onWidgetActionConsumed = { pendingWidgetAction = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntentAction(intent)?.let { pendingWidgetAction = it }
    }

    private fun parseIntentAction(intent: Intent?): PendingWidgetAction? {
        if (intent == null) return null
        val route = intent.getStringExtra(EXTRA_OPEN_ROUTE)
        val autoPlay = intent.getBooleanExtra(EXTRA_AUTO_PLAY_RADIO, false)
        val stationId = intent.getStringExtra(EXTRA_RADIO_STATION_ID)
        if (route.isNullOrBlank() && !autoPlay && stationId.isNullOrBlank()) return null
        return PendingWidgetAction(
            openRoute = route,
            autoPlayRadio = autoPlay,
            radioStationId = stationId,
            token = System.nanoTime()
        )
    }

    companion object {
        const val EXTRA_OPEN_ROUTE = "extra_open_route"
        const val EXTRA_AUTO_PLAY_RADIO = "extra_auto_play_radio"
        const val EXTRA_RADIO_STATION_ID = "extra_radio_station_id"
    }
}

@Composable
fun AlDanafAppRoot(
    viewModel: MainViewModel = viewModel(),
    pendingWidgetAction: PendingWidgetAction? = null,
    onWidgetActionConsumed: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val prayerUiState by viewModel.prayerUiState.collectAsStateWithLifecycle()
    val compassState by viewModel.compassState.collectAsStateWithLifecycle()
    val isQuranLoaded by viewModel.isQuranLoaded.collectAsStateWithLifecycle()
    val isRefreshingLocation by viewModel.isRefreshingLocation.collectAsStateWithLifecycle()
    val previewingSheikhId by viewModel.previewingSheikhId.collectAsStateWithLifecycle()
    val bufferingSheikhId by viewModel.bufferingSheikhId.collectAsStateWithLifecycle()
    val radioStations by viewModel.radioStations.collectAsStateWithLifecycle()
    val radioPlayerState by viewModel.radioPlayerState.collectAsStateWithLifecycle()
    val multiBookmarks by viewModel.multiBookmarks.collectAsStateWithLifecycle()
    val khatmahPlan by viewModel.khatmahPlan.collectAsStateWithLifecycle()
    val downloadStatuses by viewModel.downloadStatuses.collectAsStateWithLifecycle()
    val downloadedSurahsCount = remember(downloadStatuses) {
        downloadStatuses.values.count { it is SurahDownloadStatus.Downloaded }
    }
    val dhikrReminderConfig by viewModel.dhikrReminderConfig.collectAsStateWithLifecycle()
    val mushafFontState by viewModel.mushafFontDownloadState.collectAsStateWithLifecycle()
    var skippedFontSetupThisSession by rememberSaveable { mutableStateOf(false) }
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                viewModel.checkForAppUpdates(manual = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.HOME
    var quranTargetPage by rememberSaveable { mutableIntStateOf(settings.bookmark.page) }
    var targetAdhkarCategoryName by rememberSaveable { mutableStateOf(AdhkarCategory.MORNING.name) }
    val targetAdhkarCategory = remember(targetAdhkarCategoryName) {
        AdhkarCategory.entries.firstOrNull { it.name == targetAdhkarCategoryName } ?: AdhkarCategory.MORNING
    }

    val navigateHome: () -> Unit = {
        val popped = navController.popBackStack(AppRoutes.HOME, inclusive = false)
        if (!popped) {
            navController.navigate(AppRoutes.HOME) {
                popUpTo(navController.graph.startDestinationId) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    val navigateToRoute: (String) -> Unit = { route ->
        if (route == AppRoutes.HOME) {
            navigateHome()
        } else if (route != currentRoute) {
            if (route == AppRoutes.QURAN) {
                quranTargetPage = settings.bookmark.page
            }
            navController.navigate(route) {
                popUpTo(AppRoutes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(pendingWidgetAction?.token) {
        val action = pendingWidgetAction ?: return@LaunchedEffect
        if (!action.openRoute.isNullOrBlank()) {
            navigateToRoute(action.openRoute)
        }
        if (action.autoPlayRadio) {
            val allStations = radioStations.ifEmpty { BUILTIN_RADIO_STATIONS }
            val targetStation = allStations.firstOrNull { it.id == action.radioStationId }
                ?: BUILTIN_RADIO_STATIONS.firstOrNull { it.id == action.radioStationId }
                ?: allStations.first()
            viewModel.playRadioStation(targetStation)
        }
        onWidgetActionConsumed()
    }

    val activeTodayKey = remember { viewModel.todayDayKey() }
    val activeWirdSpan = remember(khatmahPlan, isQuranLoaded, activeTodayKey) {
        if (khatmahPlan.isActive && !khatmahPlan.isCompleted && isQuranLoaded) {
            val daily = KhatmahCalculator.computeDailyTarget(khatmahPlan, activeTodayKey)
            viewModel.resolveWirdAyahSpan(daily.todayFromPage, daily.todayToPage)
        } else {
            null
        }
    }

    AlDanafTheme(themeStyle = settings.themeStyle) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            if (!mushafFontState.isComplete && !skippedFontSetupThisSession && pendingWidgetAction == null) {
                MushafFontSetupScreen(
                    state = mushafFontState,
                    autoStartOnOpen = true,
                    onStartDownload = { viewModel.startMushafFontsDownload() },
                    onPauseDownload = { viewModel.pauseMushafFontsDownload() },
                    onContinueToApp = { skippedFontSetupThisSession = true }
                )
            } else {
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.HOME,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(AppRoutes.HOME) {
                        HomeScreen(
                            settings = settings,
                            prayerUiState = prayerUiState,
                            multiBookmarks = multiBookmarks,
                            khatmahPlan = khatmahPlan,
                            wirdSpan = activeWirdSpan,
                            todayDayKey = activeTodayKey,
                            downloadedSurahsCount = downloadedSurahsCount,
                            dhikrReminderConfig = dhikrReminderConfig,
                            radioPlayerState = radioPlayerState,
                            onContinueQuran = { page ->
                                quranTargetPage = page
                                navController.navigate(AppRoutes.QURAN) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenQuranFromStart = {
                                quranTargetPage = 1
                                navController.navigate(AppRoutes.QURAN) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenAdhkar = { cat ->
                                targetAdhkarCategoryName = cat.name
                                navigateToRoute(AppRoutes.ADHKAR)
                            },
                            onToggleDarkMode = { enabled -> viewModel.setDarkMode(enabled) },
                            onToggleRadioPlayPause = { viewModel.toggleRadioPlayPause() },
                            onHijriOffsetChange = { offset -> viewModel.setHijriDayOffset(offset) },
                            onNavigate = navigateToRoute
                        )
                    }

                    composable(AppRoutes.QURAN) {
                        QuranScreen(
                            viewModel = viewModel,
                            settings = settings,
                            isQuranLoaded = isQuranLoaded,
                            initialPage = quranTargetPage,
                            onBackHome = navigateHome
                        )
                    }

                    composable(AppRoutes.HADITH) {
                        HadithScreen(viewModel = viewModel)
                    }

                    composable(AppRoutes.ADHKAR) {
                        AdhkarScreen(
                            viewModel = viewModel,
                            initialCategory = targetAdhkarCategory,
                            onOpenDhikrReminder = { navigateToRoute(AppRoutes.DHIKR_REMINDER) }
                        )
                    }

                    composable(AppRoutes.RADIO) {
                        RadioScreen(viewModel = viewModel)
                    }

                    composable(AppRoutes.ADHAN) {
                        AdhanScreen(
                            viewModel = viewModel,
                            settings = settings,
                            prayerUiState = prayerUiState,
                            isRefreshingLocation = isRefreshingLocation,
                            previewingSheikhId = previewingSheikhId,
                            bufferingSheikhId = bufferingSheikhId
                        )
                    }

                    composable(AppRoutes.QIBLA) {
                        QiblaScreen(
                            viewModel = viewModel,
                            settings = settings,
                            prayerUiState = prayerUiState,
                            compassState = compassState
                        )
                    }

                    composable(AppRoutes.SETTINGS) {
                        SettingsScreen(
                            viewModel = viewModel,
                            settings = settings,
                            onNavigate = navigateToRoute
                        )
                    }

                    composable(AppRoutes.KHATMAH) {
                        KhatmahScreen(
                            viewModel = viewModel,
                            onOpenQuranPage = { targetPage ->
                                quranTargetPage = targetPage.coerceIn(1, 604)
                                navController.navigate(AppRoutes.QURAN) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = navigateHome
                        )
                    }

                    composable(AppRoutes.HIJRI_CALENDAR) {
                        HijriCalendarScreen(
                            viewModel = viewModel,
                            onBack = navigateHome
                        )
                    }

                    composable(AppRoutes.OFFLINE_DOWNLOADS) {
                        OfflineDownloadsScreen(
                            viewModel = viewModel,
                            onOpenPlayer = {
                                navController.navigate(AppRoutes.OFFLINE_PLAYER) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = navigateHome
                        )
                    }

                    composable(AppRoutes.OFFLINE_PLAYER) {
                        OfflineSurahPlayerScreen(
                            viewModel = viewModel,
                            onBack = {
                                val popped = navController.popBackStack()
                                if (!popped) navigateToRoute(AppRoutes.OFFLINE_DOWNLOADS)
                            }
                        )
                    }

                    composable(AppRoutes.DHIKR_REMINDER) {
                        DhikrReminderScreen(
                            viewModel = viewModel,
                            onBack = {
                                val popped = navController.popBackStack()
                                if (!popped) navigateHome()
                            }
                        )
                    }

                    composable(AppRoutes.FONT_SETUP) {
                        MushafFontSetupScreen(
                            state = mushafFontState,
                            autoStartOnOpen = false,
                            onStartDownload = { viewModel.startMushafFontsDownload() },
                            onPauseDownload = { viewModel.pauseMushafFontsDownload() },
                            onContinueToApp = {
                                val popped = navController.popBackStack()
                                if (!popped) navigateHome()
                            }
                        )
                    }

                    composable(AppRoutes.TASMEE) {
                        TasmeeScreen(
                            onOpenQuranPage = { targetPage ->
                                quranTargetPage = targetPage.coerceIn(1, 604)
                                navController.navigate(AppRoutes.QURAN) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                val popped = navController.popBackStack()
                                if (!popped) navigateHome()
                            }
                        )
                    }
                }

                // Floating rounded bottom bar: visible across app screens, HIDDEN completely in Quran, font setup, offline player & tasmee modes!
                AnimatedVisibility(
                    visible = currentRoute != AppRoutes.QURAN &&
                        currentRoute != AppRoutes.FONT_SETUP &&
                        currentRoute != AppRoutes.OFFLINE_PLAYER &&
                        currentRoute != AppRoutes.TASMEE,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    AlDanafFloatingBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = navigateToRoute
                    )
                }

                val availableUpdate = appUpdateState as? AppUpdateState.Available
                if (showUpdateDialog && availableUpdate != null) {
                    AppUpdateDialog(
                        updateInfo = availableUpdate.info,
                        currentVersionName = availableUpdate.currentVersionName,
                        onDownloadClick = { viewModel.openUpdateDownloadUrl() },
                        onLaterClick = { viewModel.dismissUpdateDialog(rememberForVersion = true) }
                    )
                }
            }
            }
        }
    }
}
