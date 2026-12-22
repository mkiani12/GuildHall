package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.audio.LocalHapticsEnabled
import com.example.core.audio.LocalSoundManager
import com.example.core.i18n.AppLanguage
import com.example.core.missions.MissionRewardCelebrationOverlay
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.preparation.GamePreparationEngine
import com.example.core.preparation.PreparationPhase
import com.example.core.registry.GameCatalog
import com.example.core.registry.GuildPlayMode
import com.example.core.theme.GuildHallTheme
import com.example.core.ui.rememberMicrophonePermissionGate
import com.example.core.update.GitHubUpdateManager
import com.example.core.update.UpdateCheckState
import com.example.core.voice.AndroidWalkieTelemetryProvider
import com.example.core.voice.CallPrivacySettingsSheet
import com.example.core.voice.DirectFriendCallOverlay
import com.example.core.voice.WalkiePeer
import com.example.core.voice.WalkieSessionPriorityResolver
import com.example.core.voice.WalkieTalkieController
import com.example.core.voice.WalkieTalkieFloatingOverlay
import com.example.core.voice.WalkieVoiceSessionTarget
import com.example.core.voice.formatCallPrivacySummary
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.OnlineUiState
import com.example.games.catan.viewmodel.CatanSessionViewModel
import com.example.games.chinatown.viewmodel.GameSessionViewModel
import com.example.games.deadofwinter.debug.DowDebug
import com.example.games.deadofwinter.debug.DowDebugCategory
import com.example.games.deadofwinter.debug.DowDebugScenarios
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.haftkhabis.model.HaftKhabisPlayMode
import com.example.games.haftkhabis.viewmodel.HaftKhabisSessionViewModel
import com.example.games.hearts.model.HeartsPlayMode
import com.example.games.hearts.viewmodel.HeartsSessionViewModel
import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.viewmodel.HokmSessionViewModel
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.monopoly.viewmodel.MonopolySessionViewModel
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.viewmodel.PowerGridSessionViewModel
import com.example.games.risk.model.RiskMatchOptions
import com.example.games.risk.viewmodel.RiskSessionViewModel
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.viewmodel.ShelemSessionViewModel
import com.example.games.wingspan.debug.WingspanDebug
import com.example.games.wingspan.debug.WingspanDebugCategory
import com.example.games.wingspan.viewmodel.WingspanSessionViewModel
import com.example.hub.GameLauncherScreen
import com.example.hub.GuildHallHomeScreen
import com.example.hub.OnlineLoungeScreen
import com.example.hub.PlayerProfileScreen
import com.example.hub.RoomCreationRequest
import com.example.hub.SettingsScreen
import com.example.hub.UpdateAvailableDialog
import com.example.navigation.GuildHallNavContext
import com.example.navigation.parlorCardNavGraph
import com.example.navigation.powerGridNavGraph
import com.example.navigation.persianCardNavGraph
import com.example.navigation.strategyBoardNavGraph
import com.example.navigation.tabletopBoardNavGraph
import com.example.navigation.thematicBoardNavGraph
import com.example.navigation.wingspanNavGraph
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

object GuildHallRoutes {
    const val HOME_HUB = "guildhall_home"
    const val SETTINGS = "guildhall_settings"
    const val PLAYER_PROFILE_PATTERN = "player_profile?uid={uid}"
    const val GAME_LAUNCHER_PATTERN = "game_launcher/{gameId}"
    const val ONLINE_LOUNGE_PATTERN = "online_lounge?gameId={gameId}&roomCode={roomCode}"
    const val CHINATOWN_TUTORIAL = "chinatown_tutorial"
    const val CHINATOWN_PASS_AND_PLAY = "chinatown_pass_and_play"
    const val CHINATOWN_NEARBY = "chinatown_nearby"
    const val CHINATOWN_MATCH = "chinatown_match"
    const val RISK_TUTORIAL = "risk_tutorial"
    const val RISK_PASS_AND_PLAY = "risk_pass_and_play"
    const val RISK_NEARBY = "risk_nearby"
    const val RISK_MATCH = "risk_match"
    const val MARS_TUTORIAL = "mars_tutorial"
    const val MARS_PASS_AND_PLAY = "mars_pass_and_play"
    const val MARS_NEARBY = "mars_nearby"
    const val MARS_MATCH = "mars_match"
    const val DOW_TUTORIAL = "dow_tutorial"
    const val DOW_PASS_AND_PLAY = "dow_pass_and_play"
    const val DOW_NEARBY = "dow_nearby"
    const val DOW_MATCH = "dow_match"
    const val SHELEM_TUTORIAL = "shelem_tutorial"
    const val SHELEM_PASS_AND_PLAY = "shelem_pass_and_play"
    const val SHELEM_NEARBY = "shelem_nearby"
    const val SHELEM_MATCH = "shelem_match"
    const val HOKM_TUTORIAL = "hokm_tutorial"
    const val HOKM_PASS_AND_PLAY = "hokm_pass_and_play"
    const val HOKM_NEARBY = "hokm_nearby"
    const val HOKM_MATCH = "hokm_match"
    const val HOKM_STATS = "hokm_stats"
    const val HEARTS_TUTORIAL = "hearts_tutorial"
    const val HEARTS_PASS_AND_PLAY = "hearts_pass_and_play"
    const val HEARTS_NEARBY = "hearts_nearby"
    const val HEARTS_MATCH = "hearts_match"
    const val HAFT_KHABIS_TUTORIAL = "haft_khabis_tutorial"
    const val HAFT_KHABIS_PASS_AND_PLAY = "haft_khabis_pass_and_play"
    const val HAFT_KHABIS_NEARBY = "haft_khabis_nearby"
    const val HAFT_KHABIS_MATCH = "haft_khabis_match"
    const val MONOPOLY_TUTORIAL = "monopoly_tutorial"
    const val MONOPOLY_PASS_AND_PLAY = "monopoly_pass_and_play"
    const val MONOPOLY_NEARBY = "monopoly_nearby"
    const val MONOPOLY_MATCH = "monopoly_match"
    const val CATAN_TUTORIAL = "catan_tutorial"
    const val CATAN_PASS_AND_PLAY = "catan_pass_and_play"
    const val CATAN_NEARBY = "catan_nearby"
    const val CATAN_MATCH = "catan_match"
    const val WINGSPAN_TUTORIAL = "wingspan_tutorial"
    const val WINGSPAN_PASS_AND_PLAY = "wingspan_pass_and_play"
    const val WINGSPAN_NEARBY = "wingspan_nearby"
    const val WINGSPAN_MATCH = "wingspan_match"
    const val POWERGRID_TUTORIAL = "powergrid_tutorial"
    const val POWERGRID_PASS_AND_PLAY = "powergrid_pass_and_play"
    const val POWERGRID_NEARBY = "powergrid_nearby"
    const val POWERGRID_MATCH = "powergrid_match"

    fun gameLauncher(gameId: String): String = "game_launcher/$gameId"
    fun playerProfile(uid: String? = null): String =
        if (uid.isNullOrBlank()) "player_profile" else "player_profile?uid=$uid"

    fun onlineLounge(gameId: String? = null, roomCode: String? = null): String {
        val params = buildList {
            if (!gameId.isNullOrBlank()) add("gameId=$gameId")
            if (!roomCode.isNullOrBlank()) add("roomCode=${roomCode.trim().uppercase()}")
        }
        return if (params.isEmpty()) "online_lounge" else "online_lounge?${params.joinToString("&")}"
    }
}

class MainActivity : ComponentActivity() {
    internal var lastAppliedEdgeToEdgeDark: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialDark =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val initialBarStyle = if (initialDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = initialBarStyle,
            navigationBarStyle = initialBarStyle,
        )
        lastAppliedEdgeToEdgeDark = initialDark
        setContent {
            GuildHallApp()
        }
    }
}

@Composable
fun GuildHallApp(
    viewModel: GameSessionViewModel = viewModel(),
    riskViewModel: RiskSessionViewModel = viewModel(),
    marsViewModel: MarsSessionViewModel = viewModel(),
    dowViewModel: DowSessionViewModel = viewModel(),
    shelemViewModel: ShelemSessionViewModel = viewModel(),
    hokmViewModel: HokmSessionViewModel = viewModel(),
    heartsViewModel: HeartsSessionViewModel = viewModel(),
    haftKhabisViewModel: HaftKhabisSessionViewModel = viewModel(),
    monopolyViewModel: MonopolySessionViewModel = viewModel(),
    catanViewModel: CatanSessionViewModel = viewModel(),
    wingspanViewModel: WingspanSessionViewModel = viewModel(),
    powerGridViewModel: PowerGridSessionViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val uiStateState = viewModel.uiState.collectAsStateWithLifecycle()
    val uiState by uiStateState
    val nearbyState by viewModel.nearbyState.collectAsStateWithLifecycle()
    val riskUiState by riskViewModel.uiState.collectAsStateWithLifecycle()
    val riskNearbyState by riskViewModel.nearbyState.collectAsStateWithLifecycle()
    val marsUiState by marsViewModel.uiState.collectAsStateWithLifecycle()
    val marsNearbyState by marsViewModel.nearbyState.collectAsStateWithLifecycle()
    val dowUiState by dowViewModel.uiState.collectAsStateWithLifecycle()
    val dowNearbyState by dowViewModel.nearbyState.collectAsStateWithLifecycle()
    val shelemUiState by shelemViewModel.uiState.collectAsStateWithLifecycle()
    val shelemNearbyState by shelemViewModel.nearbyState.collectAsStateWithLifecycle()
    val hokmUiState by hokmViewModel.uiState.collectAsStateWithLifecycle()
    val hokmNearbyState by hokmViewModel.nearbyState.collectAsStateWithLifecycle()
    val heartsUiState by heartsViewModel.uiState.collectAsStateWithLifecycle()
    val heartsNearbyState by heartsViewModel.nearbyState.collectAsStateWithLifecycle()
    val haftKhabisUiState by haftKhabisViewModel.uiState.collectAsStateWithLifecycle()
    val haftKhabisNearbyState by haftKhabisViewModel.nearbyState.collectAsStateWithLifecycle()
    val monopolyUiState by monopolyViewModel.uiState.collectAsStateWithLifecycle()
    val monopolyNearbyState by monopolyViewModel.nearbyState.collectAsStateWithLifecycle()
    val catanUiState by catanViewModel.uiState.collectAsStateWithLifecycle()
    val catanNearbyState by catanViewModel.nearbyState.collectAsStateWithLifecycle()
    val wingspanUiState by wingspanViewModel.uiState.collectAsStateWithLifecycle()
    val wingspanNearbyState by wingspanViewModel.nearbyState.collectAsStateWithLifecycle()
    val powerGridUiState by powerGridViewModel.uiState.collectAsStateWithLifecycle()
    val powerGridNearbyState by powerGridViewModel.nearbyState.collectAsStateWithLifecycle()

    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val systemLang = configuration.locales[0]?.language ?: Locale.getDefault().language
    val isPersian = when (uiState.appLanguage) {
        AppLanguage.PERSIAN -> true
        AppLanguage.ENGLISH -> false
        AppLanguage.SYSTEM -> systemLang.equals("fa", ignoreCase = true)
    }
    val systemIsDark = isSystemInDarkTheme()
    val isDarkTheme = uiState.themeMode.isDark(systemIsDark)

    // Dev-build deep links for automated emulator scenario runs (Dead of Winter & Wingspan):
    //   adb shell am start ... --es wingspan_debug_scenario "full_game_all_4p" --ez wingspan_debug_autoplay true
    LaunchedEffect(Unit) {
        if (!DowDebug.isDebugBuild) return@LaunchedEffect
        val activity = context as? android.app.Activity ?: return@LaunchedEffect
        val intent = activity.intent ?: return@LaunchedEffect
        val scenarioId = intent.getStringExtra("dow_debug_scenario")
        if (scenarioId.isNullOrBlank()) return@LaunchedEffect
        val tab = intent.getStringExtra("dow_debug_tab")
        val autorun = intent.getBooleanExtra("dow_debug_autorun", false)
        val autoplay = intent.getBooleanExtra("dow_debug_autoplay", false)
        DowDebug.log(
            DowDebugCategory.NAV,
            "Debug intent received",
            "scenario=$scenarioId autorun=$autorun autoplay=$autoplay tab=$tab",
        )
        if (dowViewModel.loadDebugScenario(scenarioId)) {
            if (autoplay) {
                dowViewModel.debugAutoPlayToEnd()
            } else if (autorun) {
                DowDebugScenarios.build(scenarioId)?.scriptedAction?.let { action ->
                    dowViewModel.debugRunScriptedAction(action)
                }
            }
            if (!tab.isNullOrBlank()) DowDebug.requestPanel(tab)
            navController.navigate(GuildHallRoutes.DOW_MATCH) { launchSingleTop = true }
        }
    }
    LaunchedEffect(Unit) {
        if (!WingspanDebug.isDebugBuild) return@LaunchedEffect
        val activity = context as? android.app.Activity ?: return@LaunchedEffect
        val intent = activity.intent ?: return@LaunchedEffect
        val scenarioId = intent.getStringExtra("wingspan_debug_scenario")
        if (scenarioId.isNullOrBlank()) return@LaunchedEffect
        val tab = intent.getStringExtra("wingspan_debug_tab")
        val autoplay = intent.getBooleanExtra("wingspan_debug_autoplay", false)
        val speedExtra = intent.getIntExtra("wingspan_debug_speed", 0)
        WingspanDebug.log(
            WingspanDebugCategory.NAV,
            "Wingspan debug intent received",
            "scenario=$scenarioId autoplay=$autoplay speed=$speedExtra tab=$tab",
        )
        if (wingspanViewModel.loadDebugScenario(scenarioId)) {
            if (speedExtra > 0) wingspanViewModel.setDebugAutoplaySpeed(speedExtra.toLong())
            if (autoplay) {
                wingspanViewModel.debugAutoPlayToEnd((if (speedExtra > 0) speedExtra else 90).toLong())
            }
            if (!tab.isNullOrBlank()) WingspanDebug.requestPanel(tab)
            navController.navigate(GuildHallRoutes.WINGSPAN_MATCH) { launchSingleTop = true }
        }
    }
    LaunchedEffect(Unit) {
        if (!BuildConfig.DEBUG) return@LaunchedEffect
        val activity = context as? android.app.Activity ?: return@LaunchedEffect
        val intent = activity.intent ?: return@LaunchedEffect
        val scenarioId = intent.getStringExtra("powergrid_debug_scenario")
        if (scenarioId.isNullOrBlank()) return@LaunchedEffect
        com.example.games.powergrid.debug.PowerGridDebugScenarios.build(scenarioId)?.let { state ->
            powerGridViewModel.debugLoadState(state)
            navController.navigate(GuildHallRoutes.POWERGRID_MATCH) { launchSingleTop = true }
        }
    }

    // Sync Android status/navigation bar icon polarity only when polarity actually changes,
    // avoiding a redundant Frame-1 enableEdgeToEdge WMS SurfaceSyncGroup relayout.
    LaunchedEffect(isDarkTheme) {
        val activity = context as? ComponentActivity ?: return@LaunchedEffect
        val mainActivity = activity as? MainActivity
        if (mainActivity != null && mainActivity.lastAppliedEdgeToEdgeDark == isDarkTheme) {
            return@LaunchedEffect
        }
        val barStyle = if (isDarkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        activity.enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle,
        )
        mainActivity?.lastAppliedEdgeToEdgeDark = isDarkTheme
    }

    // Automatically resume online rooms, live presence & friend observers if already signed in
    LaunchedEffect(Unit) {
        val signedInUid = withContext(Dispatchers.IO) {
            runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        }
        if (signedInUid != null) {
            viewModel.startOnlineObserversForSignedInUser(signedInUid)
        }
    }

    // Sync shared GuildHall sound, profile, online room, Daily Missions & match history with RiskSessionViewModel
    LaunchedEffect(viewModel.soundManager) {
        riskViewModel.attachSoundManager(viewModel.soundManager)
    }
    LaunchedEffect(uiState.localDisplayName, uiState.localAvatarId) {
        riskViewModel.syncLocalProfile(uiState.localDisplayName, uiState.localAvatarId)
    }
    LaunchedEffect(uiState.activeOnlineRoom) {
        riskViewModel.syncOnlineRoom(uiState.activeOnlineRoom)
    }
    LaunchedEffect(riskViewModel) {
        riskViewModel.missionEvents.collect { event ->
            viewModel.recordExternalMissionEvent(event)
        }
    }
    LaunchedEffect(riskViewModel) {
        riskViewModel.matchCompletions.collect { summary ->
            viewModel.recordRiskMatchCompletion(summary)
        }
    }

    // Sync shared GuildHall sound, profile, online room, Daily Missions & match history with MarsSessionViewModel
    LaunchedEffect(viewModel.soundManager) {
        marsViewModel.attachSoundManager(viewModel.soundManager)
    }
    LaunchedEffect(uiState.localDisplayName, uiState.localAvatarId) {
        marsViewModel.syncProfile(uiState.localDisplayName, uiState.localAvatarId)
    }
    LaunchedEffect(uiState.activeOnlineRoom) {
        marsViewModel.syncOnlineRoom(uiState.activeOnlineRoom)
    }
    LaunchedEffect(marsViewModel) {
        marsViewModel.missionEvents.collect { event ->
            viewModel.recordExternalMissionEvent(event)
        }
    }
    LaunchedEffect(marsViewModel) {
        marsViewModel.matchCompletions.collect { summary ->
            viewModel.recordMarsMatchCompletion(summary)
        }
    }

    // Sync shared GuildHall sound, profile, online room & match statistics with DowSessionViewModel
    LaunchedEffect(viewModel.soundManager) {
        dowViewModel.attachSoundManager(viewModel.soundManager)
    }
    LaunchedEffect(uiState.localDisplayName, uiState.localAvatarId) {
        dowViewModel.syncLocalProfile(uiState.localDisplayName, uiState.localAvatarId)
    }
    LaunchedEffect(uiState.activeOnlineRoom) {
        dowViewModel.syncOnlineRoom(uiState.activeOnlineRoom)
    }
    LaunchedEffect(dowViewModel) {
        dowViewModel.dailyMissionEvents.collect { event ->
            viewModel.recordExternalMissionEvent(event)
        }
    }
    LaunchedEffect(dowViewModel) {
        dowViewModel.matchCompletions.collect { summary ->
            viewModel.recordDowMatchCompletion(summary)
        }
    }

    // Sync shared GuildHall sound, profile, online room, Daily Missions & match statistics with ShelemSessionViewModel
    LaunchedEffect(viewModel.soundManager) {
        shelemViewModel.attachSoundManager(viewModel.soundManager)
    }
    LaunchedEffect(uiState.localDisplayName, uiState.localAvatarId) {
        shelemViewModel.syncProfile(uiState.localDisplayName, uiState.localAvatarId)
    }
    LaunchedEffect(uiState.activeOnlineRoom) {
        shelemViewModel.syncOnlineRoom(uiState.activeOnlineRoom)
    }
    LaunchedEffect(shelemViewModel) {
        shelemViewModel.missionEvents.collect { event ->
            viewModel.recordExternalMissionEvent(event)
        }
    }
    LaunchedEffect(shelemViewModel) {
        shelemViewModel.matchCompletions.collect { summary ->
            viewModel.recordShelemMatchCompletion(summary)
        }
    }

    // Sync shared GuildHall sound, profile, online room, Daily Missions & match statistics with HokmSessionViewModel
    LaunchedEffect(viewModel.soundManager) {
        hokmViewModel.attachSoundManager(viewModel.soundManager)
    }
    LaunchedEffect(uiState.localDisplayName, uiState.localAvatarId) {
        hokmViewModel.syncProfile(uiState.localDisplayName, uiState.localAvatarId)
    }
    LaunchedEffect(uiState.activeOnlineRoom) {
        hokmViewModel.syncOnlineRoom(uiState.activeOnlineRoom)
    }
    LaunchedEffect(hokmViewModel) {
        hokmViewModel.missionEvents.collect { event ->
            viewModel.recordExternalMissionEvent(event)
        }
    }
    LaunchedEffect(hokmViewModel) {
        hokmViewModel.matchCompletions.collect { summary ->
            viewModel.recordHokmMatchCompletion(summary)
        }
    }

    // Sync shared GuildHall sound, profile, online room, Daily Missions & match statistics with HeartsSessionViewModel
    LaunchedEffect(viewModel.soundManager) {
        heartsViewModel.attachSoundManager(viewModel.soundManager)
    }
    LaunchedEffect(uiState.localDisplayName, uiState.localAvatarId) {
        heartsViewModel.syncProfile(uiState.localDisplayName, uiState.localAvatarId)
    }
    LaunchedEffect(uiState.activeOnlineRoom) {
        heartsViewModel.syncOnlineRoom(uiState.activeOnlineRoom)
    }
    LaunchedEffect(heartsViewModel) {
        heartsViewModel.missionEvents.collect { event ->
            viewModel.recordExternalMissionEvent(event)
        }
    }
    LaunchedEffect(heartsViewModel) {
        heartsViewModel.matchCompletions.collect { summary ->
            viewModel.recordHeartsMatchCompletion(summary)
        }
    }

    // Sync shared GuildHall sound, profile, online room, Daily Missions & match statistics with HaftKhabisSessionViewModel
    LaunchedEffect(viewModel.soundManager) {
        haftKhabisViewModel.attachSoundManager(viewModel.soundManager)
    }
    LaunchedEffect(uiState.localDisplayName, uiState.localAvatarId) {
        haftKhabisViewModel.syncProfile(uiState.localDisplayName, uiState.localAvatarId)
    }
    LaunchedEffect(uiState.activeOnlineRoom) {
        haftKhabisViewModel.syncOnlineRoom(uiState.activeOnlineRoom)
    }
    LaunchedEffect(haftKhabisViewModel) {
        haftKhabisViewModel.missionEvents.collect { event ->
            viewModel.recordExternalMissionEvent(event)
        }
    }
    LaunchedEffect(haftKhabisViewModel) {
        haftKhabisViewModel.matchCompletions.collect { summary ->
            viewModel.recordHaftKhabisMatchCompletion(summary)
        }
    }

    // Sync shared GuildHall sound, profile, online room, Daily Missions & match statistics with MonopolySessionViewModel
    LaunchedEffect(viewModel.soundManager) {
        monopolyViewModel.attachSoundManager(viewModel.soundManager)
    }
    LaunchedEffect(uiState.localDisplayName, uiState.localAvatarId) {
        monopolyViewModel.syncProfile(uiState.localDisplayName, uiState.localAvatarId)
    }
    LaunchedEffect(uiState.activeOnlineRoom) {
        monopolyViewModel.syncOnlineRoom(uiState.activeOnlineRoom)
    }
    LaunchedEffect(monopolyViewModel) {
        monopolyViewModel.missionEvents.collect { event ->
            viewModel.recordExternalMissionEvent(event)
        }
    }
    LaunchedEffect(monopolyViewModel) {
        monopolyViewModel.matchCompletions.collect { summary ->
            viewModel.recordMonopolyMatchCompletion(summary)
        }
    }

    // Sync shared GuildHall sound, profile, online room, Daily Missions & match statistics with CatanSessionViewModel
    LaunchedEffect(viewModel.soundManager) {
        catanViewModel.attachSoundManager(viewModel.soundManager)
    }
    LaunchedEffect(uiState.localDisplayName, uiState.localAvatarId) {
        catanViewModel.syncProfile(uiState.localDisplayName, uiState.localAvatarId)
    }
    LaunchedEffect(uiState.activeOnlineRoom) {
        catanViewModel.syncOnlineRoom(uiState.activeOnlineRoom)
    }
    LaunchedEffect(catanViewModel) {
        catanViewModel.missionEvents.collect { event ->
            viewModel.recordExternalMissionEvent(event)
        }
    }
    LaunchedEffect(catanViewModel) {
        catanViewModel.matchCompletions.collect { summary ->
            viewModel.recordCatanMatchCompletion(summary)
        }
    }

    // Sync shared GuildHall sound, profile, online room, Daily Missions & match statistics with WingspanSessionViewModel
    LaunchedEffect(viewModel.soundManager) {
        wingspanViewModel.attachSoundManager(viewModel.soundManager)
    }
    LaunchedEffect(uiState.localDisplayName, uiState.localAvatarId) {
        wingspanViewModel.syncProfile(uiState.localDisplayName, uiState.localAvatarId)
    }
    LaunchedEffect(uiState.activeOnlineRoom) {
        wingspanViewModel.syncOnlineRoom(uiState.activeOnlineRoom)
    }
    LaunchedEffect(wingspanViewModel) {
        wingspanViewModel.missionEvents.collect { event ->
            viewModel.recordExternalMissionEvent(event)
        }
    }
    LaunchedEffect(wingspanViewModel) {
        wingspanViewModel.matchCompletions.collect { summary ->
            viewModel.recordWingspanMatchCompletion(summary)
        }
    }

    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    // Sync shared GuildHall sound, profile, online room, Daily Missions & match statistics with PowerGridSessionViewModel
    LaunchedEffect(viewModel.soundManager) {
        powerGridViewModel.attachSoundManager(viewModel.soundManager)
    }
    LaunchedEffect(uiState.localDisplayName, uiState.localAvatarId) {
        powerGridViewModel.syncProfile(uiState.localDisplayName, uiState.localAvatarId)
    }
    LaunchedEffect(uiState.activeOnlineRoom, currentRoute) {
        val onOnlineRoute = currentRoute == GuildHallRoutes.ONLINE_LOUNGE_PATTERN ||
            (
                currentRoute == GuildHallRoutes.POWERGRID_MATCH &&
                    (powerGridUiState.isOnline || powerGridUiState.matchState == null)
                )
        if (onOnlineRoute) {
            powerGridViewModel.syncOnlineRoom(uiState.activeOnlineRoom)
        } else if (powerGridUiState.isOnline) {
            // The user backed out of the online lounge/match into a local route; never let a
            // later host start hijack a local Pass & Play or Nearby match.
            powerGridViewModel.syncOnlineRoom(null)
        }
    }
    LaunchedEffect(powerGridViewModel) {
        powerGridViewModel.missionEvents.collect { event ->
            viewModel.recordExternalMissionEvent(event)
        }
    }
    LaunchedEffect(powerGridViewModel) {
        powerGridViewModel.matchCompletions.collect { summary ->
            viewModel.recordPowerGridMatchCompletion(summary)
        }
    }

    // Automatically transition into the active Match Workspace whenever a Nearby or Online host starts a game
    LaunchedEffect(uiState.gameState?.sessionId) {
        if (uiState.gameState != null &&
            navController.currentDestination?.route != GuildHallRoutes.CHINATOWN_MATCH
        ) {
            navController.navigate(GuildHallRoutes.CHINATOWN_MATCH) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(riskUiState.gameState?.sessionId) {
        if (riskUiState.gameState != null &&
            navController.currentDestination?.route != GuildHallRoutes.RISK_MATCH
        ) {
            navController.navigate(GuildHallRoutes.RISK_MATCH) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(marsUiState.matchState?.matchId) {
        if (marsUiState.matchState != null &&
            navController.currentDestination?.route != GuildHallRoutes.MARS_MATCH
        ) {
            navController.navigate(GuildHallRoutes.MARS_MATCH) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(dowUiState.gameState?.sessionId) {
        if (dowUiState.gameState != null &&
            navController.currentDestination?.route != GuildHallRoutes.DOW_MATCH
        ) {
            navController.navigate(GuildHallRoutes.DOW_MATCH) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(shelemUiState.matchState?.sessionId) {
        if (shelemUiState.matchState != null &&
            navController.currentDestination?.route != GuildHallRoutes.SHELEM_MATCH
        ) {
            navController.navigate(GuildHallRoutes.SHELEM_MATCH) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(hokmUiState.matchState?.sessionId) {
        if (hokmUiState.matchState != null &&
            navController.currentDestination?.route != GuildHallRoutes.HOKM_MATCH
        ) {
            navController.navigate(GuildHallRoutes.HOKM_MATCH) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(heartsUiState.matchState?.sessionId) {
        if (heartsUiState.matchState != null &&
            navController.currentDestination?.route != GuildHallRoutes.HEARTS_MATCH
        ) {
            navController.navigate(GuildHallRoutes.HEARTS_MATCH) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(haftKhabisUiState.matchState?.sessionId) {
        if (haftKhabisUiState.matchState != null &&
            navController.currentDestination?.route != GuildHallRoutes.HAFT_KHABIS_MATCH
        ) {
            navController.navigate(GuildHallRoutes.HAFT_KHABIS_MATCH) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(monopolyUiState.matchState?.matchId) {
        if (monopolyUiState.matchState != null &&
            navController.currentDestination?.route != GuildHallRoutes.MONOPOLY_MATCH
        ) {
            navController.navigate(GuildHallRoutes.MONOPOLY_MATCH) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(catanUiState.matchState?.matchId) {
        if (catanUiState.matchState != null &&
            navController.currentDestination?.route != GuildHallRoutes.CATAN_MATCH
        ) {
            navController.navigate(GuildHallRoutes.CATAN_MATCH) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(wingspanUiState.matchState?.matchId) {
        if (wingspanUiState.matchState != null &&
            navController.currentDestination?.route != GuildHallRoutes.WINGSPAN_MATCH
        ) {
            navController.navigate(GuildHallRoutes.WINGSPAN_MATCH) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(powerGridUiState.matchState?.matchId) {
        if (powerGridUiState.matchState != null &&
            navController.currentDestination?.route != GuildHallRoutes.POWERGRID_MATCH
        ) {
            navController.navigate(GuildHallRoutes.POWERGRID_MATCH) {
                launchSingleTop = true
            }
        }
    }

    // Shared Local Network Walkie-Talkie Controller (active across all games' Nearby lobbies & local matches)
    val walkieTelemetry = remember(context.applicationContext) {
        AndroidWalkieTelemetryProvider(context.applicationContext)
    }
    val walkieController = remember(viewModel.soundManager, walkieTelemetry) {
        WalkieTalkieController(
            soundManager = viewModel.soundManager,
            telemetryProvider = walkieTelemetry::snapshot,
        )
    }
    val walkieUiState by walkieController.uiState.collectAsStateWithLifecycle()

    DisposableEffect(walkieController) {
        onDispose { walkieController.release() }
    }

    LaunchedEffect(
        uiState.walkieVoiceVolume,
        uiState.walkieMicBoost,
        uiState.walkieNoiseCancelEnabled,
    ) {
        walkieController.applyAudioSettings(
            voiceVolume = uiState.walkieVoiceVolume,
            micBoost = uiState.walkieMicBoost,
            noiseCancelEnabled = uiState.walkieNoiseCancelEnabled,
        )
    }

    val signedInUid = uiState.signedInUid
    var showCallPrivacySheet by remember { mutableStateOf(false) }

    // Keep live playerProfiles/{uid}.activeGameId in sync for server-side In-Match Do Not Disturb
    LaunchedEffect(currentRoute) {
        val activeGame = when (currentRoute) {
            GuildHallRoutes.CHINATOWN_MATCH -> GameCatalog.CHINATOWN_ID
            GuildHallRoutes.RISK_MATCH -> GameCatalog.RISK_ID
            GuildHallRoutes.MARS_MATCH -> GameCatalog.MARS_ID
            GuildHallRoutes.DOW_MATCH -> GameCatalog.DEAD_OF_WINTER_ID
            GuildHallRoutes.SHELEM_MATCH -> GameCatalog.SHELEM_ID
            GuildHallRoutes.HOKM_MATCH -> GameCatalog.HOKM_ID
            GuildHallRoutes.HEARTS_MATCH -> GameCatalog.HEARTS_ID
            GuildHallRoutes.HAFT_KHABIS_MATCH -> GameCatalog.HAFT_KHABIS_ID
            GuildHallRoutes.MONOPOLY_MATCH -> GameCatalog.MONOPOLY_ID
            GuildHallRoutes.CATAN_MATCH -> GameCatalog.CATAN_ID
            GuildHallRoutes.WINGSPAN_MATCH -> GameCatalog.WINGSPAN_ID
            GuildHallRoutes.POWERGRID_MATCH -> GameCatalog.POWERGRID_ID
            else -> ""
        }
        viewModel.setActiveMatchPresence(activeGame)
    }

    // Automatically re-attach persisted online match room if background process kill restored directly onto a match route
    LaunchedEffect(
        currentRoute,
        signedInUid,
        uiState.gameState == null,
        riskUiState.gameState == null,
        marsUiState.matchState == null,
        dowUiState.gameState == null,
        shelemUiState.matchState == null,
        hokmUiState.matchState == null,
        heartsUiState.matchState == null,
        haftKhabisUiState.matchState == null,
        monopolyUiState.matchState == null,
        catanUiState.matchState == null,
        wingspanUiState.matchState == null,
        powerGridUiState.matchState == null,
        uiState.activeOnlineRoom == null,
    ) {
        if (signedInUid == null || uiState.activeOnlineRoom != null) return@LaunchedEffect
        val recoveryGameId = when {
            currentRoute == GuildHallRoutes.CHINATOWN_MATCH && uiState.gameState == null -> GameCatalog.CHINATOWN_ID
            currentRoute == GuildHallRoutes.RISK_MATCH && riskUiState.gameState == null -> GameCatalog.RISK_ID
            currentRoute == GuildHallRoutes.MARS_MATCH && marsUiState.matchState == null -> GameCatalog.MARS_ID
            currentRoute == GuildHallRoutes.DOW_MATCH && dowUiState.gameState == null -> GameCatalog.DEAD_OF_WINTER_ID
            currentRoute == GuildHallRoutes.SHELEM_MATCH && shelemUiState.matchState == null -> GameCatalog.SHELEM_ID
            currentRoute == GuildHallRoutes.HOKM_MATCH && hokmUiState.matchState == null -> GameCatalog.HOKM_ID
            currentRoute == GuildHallRoutes.HEARTS_MATCH && heartsUiState.matchState == null -> GameCatalog.HEARTS_ID
            currentRoute == GuildHallRoutes.HAFT_KHABIS_MATCH && haftKhabisUiState.matchState == null -> GameCatalog.HAFT_KHABIS_ID
            currentRoute == GuildHallRoutes.MONOPOLY_MATCH && monopolyUiState.matchState == null -> GameCatalog.MONOPOLY_ID
            currentRoute == GuildHallRoutes.CATAN_MATCH && catanUiState.matchState == null -> GameCatalog.CATAN_ID
            currentRoute == GuildHallRoutes.WINGSPAN_MATCH && wingspanUiState.matchState == null -> GameCatalog.WINGSPAN_ID
            currentRoute == GuildHallRoutes.POWERGRID_MATCH && powerGridUiState.matchState == null -> GameCatalog.POWERGRID_ID
            else -> null
        }
        if (recoveryGameId != null) {
            viewModel.tryRestorePersistedOnlineRoomForGame(recoveryGameId)
        }
    }

    LaunchedEffect(uiState.isReconnectingOnlineMatch) {
        if (uiState.isReconnectingOnlineMatch) {
            delay(8_000L)
            viewModel.clearReconnectingOnlineMatchFlag()
        }
    }

    val savedLocalMatches = remember(
        marsUiState.savedLocalMatch,
        riskUiState.savedLocalMatch,
        dowUiState.savedLocalMatch,
        shelemUiState.savedLocalMatch,
        hokmUiState.savedLocalMatch,
        heartsUiState.savedLocalMatch,
        haftKhabisUiState.savedLocalMatch,
        monopolyUiState.savedLocalMatch,
        catanUiState.savedLocalMatch,
        wingspanUiState.savedLocalMatch,
        powerGridUiState.savedLocalMatch,
        uiState.savedLocalMatch,
    ) {
        listOfNotNull(
            marsUiState.savedLocalMatch,
            riskUiState.savedLocalMatch,
            dowUiState.savedLocalMatch,
            shelemUiState.savedLocalMatch,
            hokmUiState.savedLocalMatch,
            heartsUiState.savedLocalMatch,
            haftKhabisUiState.savedLocalMatch,
            monopolyUiState.savedLocalMatch,
            catanUiState.savedLocalMatch,
            wingspanUiState.savedLocalMatch,
            powerGridUiState.savedLocalMatch,
            uiState.savedLocalMatch,
        ).sortedByDescending { it.savedAtEpochMs }
    }

    val resumeSavedLocalMatchAndOpen: (String) -> Unit = { targetGameId ->
        when (targetGameId) {
            GameCatalog.MARS_ID -> {
                if (marsViewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.MARS_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.MARS_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
            GameCatalog.RISK_ID -> {
                if (riskViewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.RISK_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.RISK_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
            GameCatalog.DEAD_OF_WINTER_ID -> {
                if (dowViewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.DOW_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.DOW_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
            GameCatalog.SHELEM_ID -> {
                if (shelemViewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.SHELEM_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.SHELEM_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
            GameCatalog.HOKM_ID -> {
                if (hokmViewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.HOKM_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.HOKM_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
            GameCatalog.HEARTS_ID -> {
                if (heartsViewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.HEARTS_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.HEARTS_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
            GameCatalog.HAFT_KHABIS_ID -> {
                if (haftKhabisViewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.HAFT_KHABIS_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.HAFT_KHABIS_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
            GameCatalog.MONOPOLY_ID -> {
                if (monopolyViewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.MONOPOLY_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.MONOPOLY_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
            GameCatalog.CATAN_ID -> {
                if (catanViewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.CATAN_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.CATAN_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
            GameCatalog.WINGSPAN_ID -> {
                if (wingspanViewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.WINGSPAN_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.WINGSPAN_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
            GameCatalog.POWERGRID_ID -> {
                if (powerGridViewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.POWERGRID_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.POWERGRID_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
            else -> {
                if (viewModel.resumeSavedLocalMatch()) {
                    navController.navigate(GuildHallRoutes.CHINATOWN_MATCH) { launchSingleTop = true }
                } else {
                    navController.navigate(GuildHallRoutes.CHINATOWN_PASS_AND_PLAY) { launchSingleTop = true }
                }
            }
        }
    }

    val restartSavedLocalMatchSetup: (String) -> Unit = { targetGameId ->
        when (targetGameId) {
            GameCatalog.MARS_ID -> {
                marsViewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.MARS_PASS_AND_PLAY) { launchSingleTop = true }
            }
            GameCatalog.RISK_ID -> {
                riskViewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.RISK_PASS_AND_PLAY) { launchSingleTop = true }
            }
            GameCatalog.DEAD_OF_WINTER_ID -> {
                dowViewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.DOW_PASS_AND_PLAY) { launchSingleTop = true }
            }
            GameCatalog.SHELEM_ID -> {
                shelemViewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.SHELEM_PASS_AND_PLAY) { launchSingleTop = true }
            }
            GameCatalog.HOKM_ID -> {
                hokmViewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.HOKM_PASS_AND_PLAY) { launchSingleTop = true }
            }
            GameCatalog.HEARTS_ID -> {
                heartsViewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.HEARTS_PASS_AND_PLAY) { launchSingleTop = true }
            }
            GameCatalog.HAFT_KHABIS_ID -> {
                haftKhabisViewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.HAFT_KHABIS_PASS_AND_PLAY) { launchSingleTop = true }
            }
            GameCatalog.MONOPOLY_ID -> {
                monopolyViewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.MONOPOLY_PASS_AND_PLAY) { launchSingleTop = true }
            }
            GameCatalog.CATAN_ID -> {
                catanViewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.CATAN_PASS_AND_PLAY) { launchSingleTop = true }
            }
            GameCatalog.WINGSPAN_ID -> {
                wingspanViewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.WINGSPAN_PASS_AND_PLAY) { launchSingleTop = true }
            }
            GameCatalog.POWERGRID_ID -> {
                powerGridViewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.POWERGRID_PASS_AND_PLAY) { launchSingleTop = true }
            }
            else -> {
                viewModel.discardSavedLocalMatch()
                navController.navigate(GuildHallRoutes.CHINATOWN_PASS_AND_PLAY) { launchSingleTop = true }
            }
        }
    }

    val friendshipsList = (uiState.friendsState.friendshipsState as? OnlineUiState.Success)?.data.orEmpty()
    val acceptedFriendships = remember(friendshipsList) {
        friendshipsList.filter { it.status == "ACCEPTED" }
    }
    val friendUids = remember(acceptedFriendships, signedInUid) {
        if (signedInUid == null) emptySet()
        else acceptedFriendships.map { it.otherUid(signedInUid) }.toSet()
    }
    val pendingFriendUids = remember(friendshipsList, signedInUid) {
        if (signedInUid == null) emptySet()
        else friendshipsList.filter { it.status == "PENDING" }.map { it.otherUid(signedInUid) }.toSet()
    }

    LaunchedEffect(
        currentRoute,
        uiState.directCallState.activeCall,
        nearbyState.connectedEndpoints,
        nearbyState.activeGameId,
        uiState.nearbyRoster,
        uiState.nearbyVoiceChatEnabled,
        uiState.onlineVoiceChatEnabled,
        uiState.activeOnlineRoom,
        uiState.blockedUids,
        signedInUid,
        uiState.gameState?.mode,
        uiState.gameState?.players,
        uiState.localPlayerId,
        uiState.localDisplayName,
        uiState.localAvatarId,
        riskNearbyState.connectedEndpoints,
        riskNearbyState.activeGameId,
        riskUiState.nearbyRoster,
        riskUiState.nearbyVoiceChatEnabled,
        riskUiState.gameState?.mode,
        riskUiState.gameState?.players,
        riskUiState.localPlayerId,
        riskUiState.localDisplayName,
        riskUiState.localAvatarId,
        marsNearbyState.connectedEndpoints,
        marsNearbyState.activeGameId,
        marsUiState.nearbyRoster,
        marsUiState.nearbyVoiceChatEnabled,
        marsUiState.matchState?.mode,
        marsUiState.matchState?.players,
        marsUiState.localPlayerId,
        marsUiState.localDisplayName,
        marsUiState.localAvatarId,
        powerGridNearbyState.connectedEndpoints,
        powerGridNearbyState.activeGameId,
        powerGridUiState.nearbyRoster,
        powerGridUiState.nearbyVoiceChatEnabled,
        powerGridUiState.matchState?.matchId,
        powerGridUiState.matchState?.players,
        powerGridUiState.localPlayerId,
        powerGridUiState.localPlayerName,
        powerGridUiState.localAvatarId,
    ) {
        val activeOnlineRoom = uiState.activeOnlineRoom
        val isOnOnlineMatchOrLounge = (
            currentRoute == GuildHallRoutes.ONLINE_LOUNGE_PATTERN &&
                activeOnlineRoom != null &&
                activeOnlineRoom.status == "LOBBY"
            ) ||
            (currentRoute == GuildHallRoutes.CHINATOWN_MATCH && uiState.gameState?.modeEnum() == GameMode.ONLINE) ||
            (currentRoute == GuildHallRoutes.RISK_MATCH && riskUiState.gameState?.modeEnum() == GameMode.ONLINE) ||
            (currentRoute == GuildHallRoutes.MARS_MATCH && marsUiState.matchState?.mode == MarsPlayMode.ONLINE) ||
            (currentRoute == GuildHallRoutes.SHELEM_MATCH && shelemUiState.matchState?.mode == ShelemPlayMode.ONLINE) ||
            (currentRoute == GuildHallRoutes.HOKM_MATCH && hokmUiState.matchState?.mode == HokmPlayMode.ONLINE) ||
            (currentRoute == GuildHallRoutes.HEARTS_MATCH && heartsUiState.matchState?.mode == HeartsPlayMode.ONLINE) ||
            (currentRoute == GuildHallRoutes.HAFT_KHABIS_MATCH && haftKhabisUiState.matchState?.mode == HaftKhabisPlayMode.ONLINE) ||
            (currentRoute == GuildHallRoutes.MONOPOLY_MATCH && monopolyUiState.isOnline) ||
            (currentRoute == GuildHallRoutes.CATAN_MATCH && catanUiState.isOnline) ||
            (currentRoute == GuildHallRoutes.WINGSPAN_MATCH && wingspanUiState.isOnline) ||
            (currentRoute == GuildHallRoutes.POWERGRID_MATCH && powerGridUiState.isOnline)

        val chinatownLocalConnected = nearbyState.connectedEndpoints.isNotEmpty() &&
            nearbyState.activeGameId == GameCatalog.CHINATOWN_ID
        val riskLocalConnected = riskNearbyState.connectedEndpoints.isNotEmpty() &&
            riskNearbyState.activeGameId == GameCatalog.RISK_ID
        val marsLocalConnected = marsNearbyState.connectedEndpoints.isNotEmpty() &&
            marsNearbyState.activeGameId == GameCatalog.MARS_ID
        val powerGridLocalConnected = powerGridNearbyState.connectedEndpoints.isNotEmpty() &&
            powerGridNearbyState.activeGameId == GameCatalog.POWERGRID_ID

        val chinatownLocalActive = uiState.nearbyVoiceChatEnabled &&
            chinatownLocalConnected &&
            !isOnOnlineMatchOrLounge
        val riskLocalActive = riskUiState.nearbyVoiceChatEnabled &&
            riskLocalConnected &&
            !isOnOnlineMatchOrLounge
        val marsLocalActive = marsUiState.nearbyVoiceChatEnabled &&
            marsLocalConnected &&
            !isOnOnlineMatchOrLounge
        val powerGridLocalActive = powerGridUiState.nearbyVoiceChatEnabled &&
            powerGridLocalConnected &&
            !isOnOnlineMatchOrLounge

        val onlineVoiceActive = uiState.onlineVoiceChatEnabled &&
            signedInUid != null &&
            activeOnlineRoom != null &&
            activeOnlineRoom.status != "FINISHED" &&
            isOnOnlineMatchOrLounge

        val activeDirectCall = uiState.directCallState.activeCall

        when (
            WalkieSessionPriorityResolver.resolve(
                chinatownLocalActive = chinatownLocalActive,
                riskLocalActive = riskLocalActive,
                hasActiveDirectOnlineCall = activeDirectCall != null && signedInUid != null,
                onlineRoomVoiceActive = onlineVoiceActive,
                marsLocalActive = marsLocalActive,
                powerGridLocalActive = powerGridLocalActive,
            )
        ) {
            WalkieVoiceSessionTarget.LOCAL_NEARBY_CHINATOWN -> {
                val rosterUidById = uiState.nearbyRoster.associate { it.id to it.onlineUid }
                val gamePlayers = uiState.gameState
                    ?.takeIf { it.modeEnum() == GameMode.NEARBY_LOCAL }
                    ?.players
                    ?.filter { !it.isBot }
                    ?.mapIndexed { idx, p ->
                        WalkiePeer(
                            playerId = p.id,
                            displayName = p.name,
                            avatarId = p.avatarId,
                            isHost = idx == 0,
                            onlineUid = rosterUidById[p.id],
                        )
                    }
                    .orEmpty()
                val rosterPeers = uiState.nearbyRoster
                    .filter { !it.isBot }
                    .map { seat ->
                        WalkiePeer(
                            playerId = seat.id,
                            displayName = seat.name,
                            avatarId = seat.avatarId,
                            isHost = seat.host,
                            onlineUid = seat.onlineUid,
                        )
                    }
                val fallbackPeers = nearbyState.connectedEndpoints.map { (epId, epName) ->
                    WalkiePeer(playerId = epId, displayName = epName, isHost = epId == nearbyState.hostEndpointId)
                }
                val peers = when {
                    gamePlayers.any { it.playerId != uiState.localPlayerId } -> gamePlayers
                    rosterPeers.any { it.playerId != uiState.localPlayerId } -> rosterPeers
                    else -> fallbackPeers
                }
                walkieController.syncNearbySession(
                    manager = viewModel.nearbyManager,
                    localPlayerId = uiState.localPlayerId,
                    localDisplayName = uiState.localDisplayName,
                    localAvatarId = uiState.localAvatarId,
                    peers = peers,
                )
                // If an online server direct call was open with a friend who is now connected locally,
                // close the redundant server call so voice stays strictly on the Local Nearby P2P link.
                if (activeDirectCall != null && signedInUid != null) {
                    val partnerUid = activeDirectCall.partnerUid(signedInUid)
                    if (peers.any { it.onlineUid == partnerUid }) {
                        viewModel.endActiveDirectCall()
                    }
                }
            }
            WalkieVoiceSessionTarget.LOCAL_NEARBY_RISK -> {
                val rosterUidById = riskUiState.nearbyRoster.associate { it.id to it.onlineUid }
                val gamePlayers = riskUiState.gameState
                    ?.takeIf { it.modeEnum() == GameMode.NEARBY_LOCAL }
                    ?.players
                    ?.filter { !it.isBot }
                    ?.mapIndexed { idx, p ->
                        WalkiePeer(
                            playerId = p.id,
                            displayName = p.name,
                            avatarId = p.avatarId,
                            isHost = idx == 0,
                            onlineUid = rosterUidById[p.id],
                        )
                    }
                    .orEmpty()
                val rosterPeers = riskUiState.nearbyRoster
                    .filter { !it.isBot }
                    .map { seat ->
                        WalkiePeer(
                            playerId = seat.id,
                            displayName = seat.name,
                            avatarId = seat.avatarId,
                            isHost = seat.host,
                            onlineUid = seat.onlineUid,
                        )
                    }
                val fallbackPeers = riskNearbyState.connectedEndpoints.map { (epId, epName) ->
                    WalkiePeer(playerId = epId, displayName = epName, isHost = epId == riskNearbyState.hostEndpointId)
                }
                val peers = when {
                    gamePlayers.any { it.playerId != riskUiState.localPlayerId } -> gamePlayers
                    rosterPeers.any { it.playerId != riskUiState.localPlayerId } -> rosterPeers
                    else -> fallbackPeers
                }
                walkieController.syncNearbySession(
                    manager = riskViewModel.nearbyManager,
                    localPlayerId = riskUiState.localPlayerId,
                    localDisplayName = riskUiState.localDisplayName,
                    localAvatarId = riskUiState.localAvatarId,
                    peers = peers,
                )
                if (activeDirectCall != null && signedInUid != null) {
                    val partnerUid = activeDirectCall.partnerUid(signedInUid)
                    if (peers.any { it.onlineUid == partnerUid }) {
                        viewModel.endActiveDirectCall()
                    }
                }
            }
            WalkieVoiceSessionTarget.LOCAL_NEARBY_MARS -> {
                val rosterUidById = marsUiState.nearbyRoster.associate { it.id to it.onlineUid }
                val gamePlayers = marsUiState.matchState
                    ?.takeIf { it.mode == MarsPlayMode.NEARBY_LOCAL }
                    ?.players
                    ?.filter { !it.isBot }
                    ?.mapIndexed { idx, p ->
                        WalkiePeer(
                            playerId = p.id,
                            displayName = p.name,
                            avatarId = p.avatarId,
                            isHost = idx == 0,
                            onlineUid = p.onlineUid ?: rosterUidById[p.id],
                        )
                    }
                    .orEmpty()
                val rosterPeers = marsUiState.nearbyRoster
                    .filter { !it.isBot }
                    .map { seat ->
                        WalkiePeer(
                            playerId = seat.id,
                            displayName = seat.name,
                            avatarId = seat.avatarId,
                            isHost = seat.host,
                            onlineUid = seat.onlineUid,
                        )
                    }
                val fallbackPeers = marsNearbyState.connectedEndpoints.map { (epId, epName) ->
                    WalkiePeer(playerId = epId, displayName = epName, isHost = epId == marsNearbyState.hostEndpointId)
                }
                val peers = when {
                    gamePlayers.any { it.playerId != marsUiState.localPlayerId } -> gamePlayers
                    rosterPeers.any { it.playerId != marsUiState.localPlayerId } -> rosterPeers
                    else -> fallbackPeers
                }
                walkieController.syncNearbySession(
                    manager = marsViewModel.nearbyManager,
                    localPlayerId = marsUiState.localPlayerId,
                    localDisplayName = marsUiState.localDisplayName,
                    localAvatarId = marsUiState.localAvatarId,
                    peers = peers,
                )
                if (activeDirectCall != null && signedInUid != null) {
                    val partnerUid = activeDirectCall.partnerUid(signedInUid)
                    if (peers.any { it.onlineUid == partnerUid }) {
                        viewModel.endActiveDirectCall()
                    }
                }
            }
            WalkieVoiceSessionTarget.LOCAL_NEARBY_POWERGRID -> {
                val rosterUidById = powerGridUiState.nearbyRoster.associate { it.id to it.onlineUid }
                val hostId = powerGridUiState.nearbyRoster.firstOrNull { it.host }?.id
                val gamePlayers = powerGridUiState.matchState
                    ?.takeIf { powerGridUiState.isNearby }
                    ?.players
                    ?.filter { !it.isBot }
                    ?.mapIndexed { idx, p ->
                        WalkiePeer(
                            playerId = p.id,
                            displayName = p.name,
                            avatarId = p.avatarId,
                            isHost = hostId?.let { p.id == it } ?: (idx == 0),
                            onlineUid = rosterUidById[p.id],
                        )
                    }
                    .orEmpty()
                val rosterPeers = powerGridUiState.nearbyRoster
                    .filter { !it.isBot }
                    .map { seat ->
                        WalkiePeer(
                            playerId = seat.id,
                            displayName = seat.name,
                            avatarId = seat.avatarId,
                            isHost = seat.host,
                            onlineUid = seat.onlineUid,
                        )
                    }
                val fallbackPeers = powerGridNearbyState.connectedEndpoints.map { (epId, epName) ->
                    WalkiePeer(
                        playerId = epId,
                        displayName = epName,
                        isHost = epId == powerGridNearbyState.hostEndpointId,
                    )
                }
                val peers = when {
                    gamePlayers.any { it.playerId != powerGridUiState.localPlayerId } -> gamePlayers
                    rosterPeers.any { it.playerId != powerGridUiState.localPlayerId } -> rosterPeers
                    else -> fallbackPeers
                }
                walkieController.syncNearbySession(
                    manager = powerGridViewModel.nearbyManager,
                    localPlayerId = powerGridUiState.localPlayerId,
                    localDisplayName = powerGridUiState.localPlayerName,
                    localAvatarId = powerGridUiState.localAvatarId,
                    peers = peers,
                )
                if (activeDirectCall != null && signedInUid != null) {
                    val partnerUid = activeDirectCall.partnerUid(signedInUid)
                    if (peers.any { it.onlineUid == partnerUid }) {
                        viewModel.endActiveDirectCall()
                    }
                }
            }
            WalkieVoiceSessionTarget.DIRECT_ONLINE_CALL -> {
                val call = activeDirectCall ?: return@LaunchedEffect
                val uid = signedInUid ?: return@LaunchedEffect
                val partnerPeer = WalkiePeer(
                    playerId = call.partnerUid(uid),
                    displayName = call.partnerName(uid),
                    avatarId = call.partnerAvatarId(uid),
                    isHost = false,
                    onlineUid = call.partnerUid(uid),
                )
                walkieController.syncDirectCallSession(
                    context = context.applicationContext,
                    callId = call.callId,
                    localPlayerId = uid,
                    localDisplayName = uiState.localDisplayName,
                    localAvatarId = uiState.localAvatarId,
                    partnerPeer = partnerPeer,
                    blockedUidsProvider = { viewModel.uiState.value.blockedUids },
                )
            }
            WalkieVoiceSessionTarget.ONLINE_ROOM -> {
                val room = activeOnlineRoom ?: return@LaunchedEffect
                val uid = signedInUid ?: return@LaunchedEffect
                val blocked = uiState.blockedUids
                val chinatownOnlinePlayers = uiState.gameState
                    ?.takeIf { it.modeEnum() == GameMode.ONLINE }
                    ?.players
                    ?.filter { !it.isBot && it.id !in blocked }
                    ?.map { p ->
                        WalkiePeer(
                            playerId = p.id,
                            displayName = p.name,
                            avatarId = p.avatarId,
                            isHost = p.id == room.hostUid,
                            onlineUid = p.id,
                        )
                    }
                    .orEmpty()
                val riskOnlinePlayers = riskUiState.gameState
                    ?.takeIf { it.modeEnum() == GameMode.ONLINE }
                    ?.players
                    ?.filter { !it.isBot && it.id !in blocked }
                    ?.map { p ->
                        WalkiePeer(
                            playerId = p.id,
                            displayName = p.name,
                            avatarId = p.avatarId,
                            isHost = p.id == room.hostUid,
                            onlineUid = p.id,
                        )
                    }
                    .orEmpty()
                val marsOnlinePlayers = marsUiState.matchState
                    ?.takeIf { it.mode == MarsPlayMode.ONLINE }
                    ?.players
                    ?.filter { !it.isBot && (it.onlineUid ?: it.id) !in blocked }
                    ?.map { p ->
                        val peerUid = p.onlineUid ?: p.id
                        WalkiePeer(
                            playerId = peerUid,
                            displayName = p.name,
                            avatarId = p.avatarId,
                            isHost = peerUid == room.hostUid,
                            onlineUid = peerUid,
                        )
                    }
                    .orEmpty()
                val rosterPeers = room.roster
                    .filter { !it.isBot && it.id !in blocked }
                    .map { seat ->
                        WalkiePeer(
                            playerId = seat.id,
                            displayName = seat.name,
                            avatarId = seat.avatarId,
                            isHost = seat.id == room.hostUid,
                            onlineUid = seat.id,
                        )
                    }
                val onlinePeers = when {
                    currentRoute == GuildHallRoutes.MARS_MATCH && marsOnlinePlayers.isNotEmpty() -> marsOnlinePlayers
                    currentRoute == GuildHallRoutes.RISK_MATCH && riskOnlinePlayers.isNotEmpty() -> riskOnlinePlayers
                    currentRoute == GuildHallRoutes.CHINATOWN_MATCH && chinatownOnlinePlayers.isNotEmpty() -> chinatownOnlinePlayers
                    else -> rosterPeers
                }
                walkieController.syncOnlineSession(
                    context = context.applicationContext,
                    roomCode = room.roomCode,
                    localPlayerId = uid,
                    localDisplayName = uiState.localDisplayName,
                    localAvatarId = uiState.localAvatarId,
                    peers = onlinePeers,
                    blockedUidsProvider = { viewModel.uiState.value.blockedUids },
                )
            }
            WalkieVoiceSessionTarget.NONE -> walkieController.detachSession()
        }
    }

    val globalMicPermissionGate = rememberMicrophonePermissionGate()

    val callFriendPreferringLocalNearby: (String, String, Int) -> Unit = { friendUid, friendName, friendAvatarId ->
        if (!globalMicPermissionGate.hasPermission) {
            globalMicPermissionGate.requestPermission()
        }
        val localPeer = walkieController.findLocalPeerForOnlineUid(friendUid)
        if (localPeer != null) {
            walkieController.requestPrivateCall(localPeer.playerId)
        } else {
            viewModel.initiateFriendCall(friendUid, friendName, friendAvatarId)
        }
    }

    val handleCreateRoomRequest: (RoomCreationRequest, Boolean) -> Unit = { request, navigateToLounge ->
        val extraBoardState: Map<String, Any> = when (request.gameId) {
            GameCatalog.RISK_ID -> {
                val options = RiskMatchOptions(
                    victoryMode = request.riskVictoryMode,
                    setupStyle = request.riskSetupStyle,
                    revisedStaticSetup = request.riskRevisedStaticSetup,
                    troopLimitMode = request.riskTroopLimitMode,
                    botDifficulty = request.riskBotDifficulty,
                    preparationStageEnabled = request.preparationStageEnabled,
                ).normalized()
                riskViewModel.updateMatchOptions(options)
                options.toBoardStateEntries()
            }
            GameCatalog.MARS_ID -> {
                marsViewModel.setCorporateEra(request.marsCorporateEra)
                marsViewModel.setDraftEnabled(request.marsDraftEnabled)
                marsViewModel.setPreludeEnabled(request.marsPreludeEnabled)
                marsViewModel.setBonusExpansionsEnabled(request.marsBonusExpansionsEnabled)
                emptyMap()
            }
            else -> emptyMap()
        }
        viewModel.createRoomAndInviteFriends(
            gameId = request.gameId,
            recipients = request.inviteeUidsAndNames,
            preparationStageEnabled = request.preparationStageEnabled,
            initialExtraBoardState = extraBoardState,
        ) { targetGameId, roomCode ->
            if (navigateToLounge) {
                navController.navigate(GuildHallRoutes.onlineLounge(targetGameId, roomCode)) {
                    launchSingleTop = true
                }
            }
        }
    }

    // Persist active local/online match state, pause background soundtrack, release mic, and sync presence on app background/foreground
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(
        lifecycleOwner,
        viewModel,
        riskViewModel,
        marsViewModel,
        dowViewModel,
        shelemViewModel,
        hokmViewModel,
        heartsViewModel,
        haftKhabisViewModel,
        monopolyViewModel,
        powerGridViewModel,
        walkieController,
    ) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.persistActiveMatchOnBackground()
                    riskViewModel.persistActiveMatchOnBackground()
                    marsViewModel.persistActiveMatchOnBackground()
                    dowViewModel.persistActiveMatchOnBackground()
                    shelemViewModel.persistActiveMatchOnBackground()
                    hokmViewModel.persistActiveMatchOnBackground()
                    heartsViewModel.persistActiveMatchOnBackground()
                    haftKhabisViewModel.persistActiveMatchOnBackground()
                    monopolyViewModel.persistActiveMatchOnBackground()
                    powerGridViewModel.onAppBackgrounded()
                    viewModel.soundManager.pauseMusic()
                    walkieController.pauseForLifecycleBackground()
                    viewModel.markActiveRoomPresenceForLifecycle(inForeground = false)
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.soundManager.resumeMusic()
                    val hasMic = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    walkieController.resumeFromLifecycleForeground(hasMic)
                    viewModel.refreshOnlinePresenceOnForeground()
                    viewModel.markActiveRoomPresenceForLifecycle(inForeground = true)
                    viewModel.onAppForegrounded()
                    riskViewModel.onAppForegrounded()
                    marsViewModel.onAppForegrounded()
                    dowViewModel.onAppForegrounded()
                    shelemViewModel.onAppForegrounded()
                    hokmViewModel.onAppForegrounded()
                    heartsViewModel.onAppForegrounded()
                    haftKhabisViewModel.onAppForegrounded()
                    monopolyViewModel.onAppForegrounded()
                    catanViewModel.onAppForegrounded()
                    wingspanViewModel.onAppForegrounded()
                    powerGridViewModel.onAppForegrounded()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val isPersianState = rememberUpdatedState(isPersian)
    val friendUidsState = rememberUpdatedState(friendUids)
    val pendingFriendUidsState = rememberUpdatedState(pendingFriendUids)
    val resumeSavedLocalMatchState = rememberUpdatedState(resumeSavedLocalMatchAndOpen)
    val navContext = remember(navController, viewModel) {
        GuildHallNavContext(
            navController = navController,
            viewModel = viewModel,
            uiState = uiStateState,
            isPersian = isPersianState,
            friendUids = friendUidsState,
            pendingFriendUids = pendingFriendUidsState,
            resumeSavedLocalMatchAndOpen = { gameId -> resumeSavedLocalMatchState.value(gameId) },
        )
    }

    CompositionLocalProvider(
        LocalSoundManager provides viewModel.soundManager,
        LocalHapticsEnabled provides uiState.hapticsEnabled,
    ) {
        GuildHallTheme(isPersian = isPersian, darkTheme = isDarkTheme) {
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = GuildHallRoutes.HOME_HUB,
                    enterTransition = {
                        fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 14 } +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(260, easing = FastOutSlowInEasing))
                    },
                    exitTransition = {
                        fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 18 }
                    },
                    popEnterTransition = {
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 16 } +
                            scaleIn(initialScale = 0.99f, animationSpec = tween(240, easing = FastOutSlowInEasing))
                    },
                    popExitTransition = {
                        fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 12 } +
                            scaleOut(targetScale = 0.985f, animationSpec = tween(220, easing = FastOutSlowInEasing))
                    },
                ) {
                composable(GuildHallRoutes.HOME_HUB) {
                    GuildHallHomeScreen(
                        displayName = uiState.localDisplayName,
                        avatarId = uiState.localAvatarId,
                        appLanguage = uiState.appLanguage,
                        themeMode = uiState.themeMode,
                        soundEnabled = uiState.soundEnabled,
                        isGoogleSignedIn = uiState.isGoogleSignedIn,
                        signedInUid = signedInUid,
                        localProfile = uiState.localProfile,
                        localMatchHistory = uiState.localMatchHistory,
                        achievementState = uiState.achievementState,
                        dailyMissionsState = uiState.dailyMissionsState,
                        missionsCloudSynced = uiState.missionsCloudSynced,
                        isMissionsCloudLoading = uiState.isMissionsCloudLoading,
                        missionsCloudError = uiState.missionsCloudError,
                        missionRewardHistory = uiState.missionRewardHistory,
                        dailyCoinStatus = uiState.dailyCoinStatus,
                        isClaimingDailyCoin = uiState.isClaimingDailyCoin,
                        dailyCoinError = uiState.dailyCoinError,
                        leaderboardFilter = uiState.leaderboardFilter,
                        leaderboardState = uiState.leaderboardState,
                        myLeaderboardEntry = uiState.myLeaderboardEntry,
                        friendsState = uiState.friendsState,
                        activeOnlineRoom = uiState.activeOnlineRoom,
                        unfinishedOnlineRooms = uiState.unfinishedOnlineRooms,
                        savedLocalMatches = savedLocalMatches,
                        roomChatUnreadCount = uiState.roomChatState.unreadCount,
                        hasUpdateAvailable = uiState.updateCheckState is UpdateCheckState.UpdateAvailable,
                        onSelectThemeMode = viewModel::setThemeMode,
                        onSelectLanguage = viewModel::setAppLanguage,
                        onClearLocalMatchHistory = viewModel::clearLocalMatchHistory,
                        onSaveProfile = viewModel::updateProfile,
                        onOpenProfile = { targetUid ->
                            navController.navigate(GuildHallRoutes.playerProfile(targetUid)) {
                                launchSingleTop = true
                            }
                        },
                        onClaimMission = viewModel::claimDailyMission,
                        onClaimDailyChest = viewModel::claimDailyChestBonus,
                        onClaimDailyFreeCoins = viewModel::claimDailyFreeCoins,
                        onShuffleMissions = viewModel::rerollDailyMissions,
                        onRefreshMissions = viewModel::refreshDailyMissionsIfNewDay,
                        onRefreshMissionsFromCloud = viewModel::refreshMissionsFromCloud,
                        onSelectLeaderboardFilter = viewModel::setLeaderboardFilter,
                        onRefreshLeaderboard = viewModel::refreshLeaderboard,
                        onResumeUnfinishedRoom = { room ->
                            viewModel.resumeUnfinishedOnlineRoom(room) { targetGameId, roomCode ->
                                navController.navigate(GuildHallRoutes.onlineLounge(targetGameId, roomCode)) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onResumeLocalMatch = resumeSavedLocalMatchAndOpen,
                        onRestartLocalMatch = restartSavedLocalMatchSetup,
                        onOpenSettings = {
                            navController.navigate(GuildHallRoutes.SETTINGS) {
                                launchSingleTop = true
                            }
                        },
                        onOpenGame = { gameId ->
                            navController.navigate(GuildHallRoutes.gameLauncher(gameId)) {
                                launchSingleTop = true
                            }
                        },
                        onOpenOnlineLounge = {
                            navController.navigate(GuildHallRoutes.onlineLounge()) {
                                launchSingleTop = true
                            }
                        },
                        onOpenActiveRoom = { targetGameId ->
                            navController.navigate(
                                GuildHallRoutes.onlineLounge(
                                    gameId = targetGameId,
                                    roomCode = uiState.activeOnlineRoom?.roomCode,
                                )
                            ) {
                                launchSingleTop = true
                            }
                        },
                        onFriendsSignedIn = { uid ->
                            viewModel.startOnlineObserversForSignedInUser(uid)
                        },
                        onFriendsSignOutCleanup = viewModel::markOfflineAndStopSocialObservers,
                        onSendFriendRequest = viewModel::sendFriendRequestByCode,
                        onAcceptFriendRequest = viewModel::acceptFriendRequest,
                        onRemoveOrDeclineFriendship = viewModel::removeOrDeclineFriendship,
                        onInviteFriendToActiveRoom = viewModel::inviteFriendToActiveRoom,
                        onCreateRoomAndInviteFriend = { friendUid, friendName, gameId ->
                            viewModel.createRoomAndInviteFriend(friendUid, friendName, gameId) { targetGameId, roomCode ->
                                navController.navigate(GuildHallRoutes.onlineLounge(targetGameId, roomCode)) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onCreateRoomWithRequest = { req -> handleCreateRoomRequest(req, true) },
                        isOnlineBusy = uiState.isOnlineBusy,
                        riskVictoryMode = riskUiState.selectedVictoryMode,
                        riskSetupStyle = riskUiState.selectedSetupStyle,
                        riskRevisedStaticSetup = riskUiState.revisedStaticSetup,
                        riskTroopLimitMode = riskUiState.troopLimitMode,
                        riskBotDifficulty = riskUiState.selectedBotDifficulty,
                        marsCorporateEra = marsUiState.corporateEraEnabled,
                        marsDraftEnabled = marsUiState.draftEnabled,
                        marsPreludeEnabled = marsUiState.preludeEnabled,
                        marsBonusExpansionsEnabled = marsUiState.bonusExpansionsEnabled,
                        onAcceptRoomInvite = { invite ->
                            viewModel.acceptRoomInviteAndJoin(invite) { targetGameId, roomCode ->
                                navController.navigate(GuildHallRoutes.onlineLounge(targetGameId, roomCode)) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onDeclineRoomInvite = viewModel::declineRoomInvite,
                        callBannedUids = uiState.callPrivacyState.callBannedUids,
                        isDialingDirectCall = uiState.directCallState.isDialing,
                        onCallFriend = callFriendPreferringLocalNearby,
                        onToggleCallBanFriend = viewModel::toggleCallBanFriend,
                        onOpenCallPrivacy = { showCallPrivacySheet = true },
                        onClearFriendsStatusMessage = viewModel::clearFriendsStatusMessage,
                    )
                }

                composable(
                    route = GuildHallRoutes.PLAYER_PROFILE_PATTERN,
                    arguments = listOf(
                        navArgument("uid") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { backStackEntry ->
                    val targetUid = backStackEntry.arguments?.getString("uid")
                    PlayerProfileScreen(
                        uiState = uiState,
                        targetUid = targetUid,
                        onSignedIn = { uid ->
                            viewModel.startOnlineObserversForSignedInUser(uid)
                        },
                        onSaveProfile = viewModel::updateProfile,
                        onClaimDailyFreeCoins = viewModel::claimDailyFreeCoins,
                        onLoadRivalProfile = viewModel::loadPlayerProfile,
                        onSendFriendRequest = viewModel::sendFriendRequestToPlayer,
                        onBlockPlayer = viewModel::blockPlayer,
                        onUnblockPlayer = viewModel::unblockPlayer,
                        onCallFriend = callFriendPreferringLocalNearby,
                        onToggleCallBanFriend = viewModel::toggleCallBanFriend,
                        onOpenCallPrivacy = { showCallPrivacySheet = true },
                        onOpenHokmStats = {
                            navController.navigate(GuildHallRoutes.HOKM_STATS) {
                                launchSingleTop = true
                            }
                        },
                        onSelectFrame = viewModel::selectProfileFrame,
                        onSelectTitle = viewModel::selectProfileTitle,
                        onBack = {
                            viewModel.clearInspectedProfile()
                            navController.popBackStack()
                        },
                    )
                }

                composable(GuildHallRoutes.HOKM_STATS) {
                    com.example.games.hokm.ui.screens.HokmStatsScreen(
                        displayName = uiState.localDisplayName,
                        stats = uiState.hokmCareerStats,
                        records = uiState.hokmMatchRecords,
                        onPlayHokm = {
                            navController.navigate(GuildHallRoutes.gameLauncher(GameCatalog.HOKM_ID)) {
                                launchSingleTop = true
                            }
                        },
                        onClearLocalHistory = viewModel::clearLocalHokmHistory,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.SETTINGS) {
                    SettingsScreen(
                        appLanguage = uiState.appLanguage,
                        themeMode = uiState.themeMode,
                        soundEnabled = uiState.soundEnabled,
                        hapticsEnabled = uiState.hapticsEnabled,
                        musicTrack = uiState.musicTrack,
                        musicVolume = uiState.musicVolume,
                        currentVersion = uiState.currentAppVersion,
                        updateCheckState = uiState.updateCheckState,
                        onSelectLanguage = viewModel::setAppLanguage,
                        onSelectThemeMode = viewModel::setThemeMode,
                        onSetSoundEnabled = viewModel::setSoundEnabled,
                        onSetHapticsEnabled = viewModel::setHapticsEnabled,
                        onSelectMusicTrack = viewModel::setMusicTrack,
                        onChangeMusicVolume = viewModel::setMusicVolume,
                        onCheckForUpdates = { viewModel.checkForAppUpdates(manual = true) },
                        onOpenUpdateDownload = { _ ->
                            viewModel.openUpdateDialogIfAvailable()
                        },
                        isSignedIn = signedInUid != null,
                        callPrivacySummary = formatCallPrivacySummary(uiState.callPrivacyState, isPersian),
                        onOpenCallPrivacy = { showCallPrivacySheet = true },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = GuildHallRoutes.GAME_LAUNCHER_PATTERN,
                    arguments = listOf(navArgument("gameId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    val gameId = backStackEntry.arguments?.getString("gameId")
                    val game = GameCatalog.gameById(gameId) ?: GameCatalog.defaultGame()
                    val savedForGame = when (game.gameId) {
                        GameCatalog.MARS_ID -> marsUiState.savedLocalMatch
                        GameCatalog.RISK_ID -> riskUiState.savedLocalMatch
                        GameCatalog.DEAD_OF_WINTER_ID -> dowUiState.savedLocalMatch
                        GameCatalog.SHELEM_ID -> shelemUiState.savedLocalMatch
                        GameCatalog.HOKM_ID -> hokmUiState.savedLocalMatch
                        GameCatalog.HEARTS_ID -> heartsUiState.savedLocalMatch
                        GameCatalog.HAFT_KHABIS_ID -> haftKhabisUiState.savedLocalMatch
                        GameCatalog.MONOPOLY_ID -> monopolyUiState.savedLocalMatch
                        GameCatalog.CATAN_ID -> catanUiState.savedLocalMatch
                        GameCatalog.WINGSPAN_ID -> wingspanUiState.savedLocalMatch
                        GameCatalog.POWERGRID_ID -> powerGridUiState.savedLocalMatch
                        else -> uiState.savedLocalMatch
                    }
                    GameLauncherScreen(
                        game = game,
                        displayName = uiState.localDisplayName,
                        avatarId = uiState.localAvatarId,
                        achievementState = uiState.achievementState,
                        savedLocalMatch = savedForGame,
                        onResumeSavedMatch = { resumeSavedLocalMatchAndOpen(game.gameId) },
                        onRestartSavedMatch = { restartSavedLocalMatchSetup(game.gameId) },
                        profileFrameId = uiState.localFrameId,
                        profileTitleId = uiState.localTitleId,
                        onSaveProfile = viewModel::updateProfile,
                        onSelectPlayMode = { mode ->
                            when (game.gameId) {
                                GameCatalog.CHINATOWN_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.CHINATOWN_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.CHINATOWN_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                GameCatalog.RISK_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.RISK_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.RISK_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                GameCatalog.MARS_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.MARS_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.MARS_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                GameCatalog.DEAD_OF_WINTER_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.DOW_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.DOW_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                GameCatalog.SHELEM_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.SHELEM_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.SHELEM_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                GameCatalog.HOKM_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.HOKM_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.HOKM_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                GameCatalog.HEARTS_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.HEARTS_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.HEARTS_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                GameCatalog.HAFT_KHABIS_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.HAFT_KHABIS_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.HAFT_KHABIS_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                GameCatalog.MONOPOLY_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.MONOPOLY_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.MONOPOLY_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                GameCatalog.CATAN_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.CATAN_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.CATAN_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                GameCatalog.WINGSPAN_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.WINGSPAN_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.WINGSPAN_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                GameCatalog.POWERGRID_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.POWERGRID_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.POWERGRID_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                else -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                            }
                        },
                        onOpenTutorial = {
                            when (game.gameId) {
                                GameCatalog.CHINATOWN_ID -> navController.navigate(GuildHallRoutes.CHINATOWN_TUTORIAL) {
                                    launchSingleTop = true
                                }
                                GameCatalog.RISK_ID -> navController.navigate(GuildHallRoutes.RISK_TUTORIAL) {
                                    launchSingleTop = true
                                }
                                GameCatalog.MARS_ID -> navController.navigate(GuildHallRoutes.MARS_TUTORIAL) {
                                    launchSingleTop = true
                                }
                                GameCatalog.DEAD_OF_WINTER_ID -> navController.navigate(GuildHallRoutes.DOW_TUTORIAL) {
                                    launchSingleTop = true
                                }
                                GameCatalog.SHELEM_ID -> navController.navigate(GuildHallRoutes.SHELEM_TUTORIAL) {
                                    launchSingleTop = true
                                }
                                GameCatalog.HOKM_ID -> navController.navigate(GuildHallRoutes.HOKM_TUTORIAL) {
                                    launchSingleTop = true
                                }
                                GameCatalog.HEARTS_ID -> navController.navigate(GuildHallRoutes.HEARTS_TUTORIAL) {
                                    launchSingleTop = true
                                }
                                GameCatalog.HAFT_KHABIS_ID -> navController.navigate(GuildHallRoutes.HAFT_KHABIS_TUTORIAL) {
                                    launchSingleTop = true
                                }
                                GameCatalog.MONOPOLY_ID -> navController.navigate(GuildHallRoutes.MONOPOLY_TUTORIAL) {
                                    launchSingleTop = true
                                }
                                GameCatalog.CATAN_ID -> navController.navigate(GuildHallRoutes.CATAN_TUTORIAL) {
                                    launchSingleTop = true
                                }
                                GameCatalog.WINGSPAN_ID -> navController.navigate(GuildHallRoutes.WINGSPAN_TUTORIAL) {
                                    launchSingleTop = true
                                }
                                GameCatalog.POWERGRID_ID -> navController.navigate(GuildHallRoutes.POWERGRID_TUTORIAL) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = GuildHallRoutes.ONLINE_LOUNGE_PATTERN,
                    arguments = listOf(
                        navArgument("gameId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("roomCode") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { backStackEntry ->
                    val initialGameId = backStackEntry.arguments?.getString("gameId")
                    val initialRoomCode = backStackEntry.arguments?.getString("roomCode")
                    OnlineLoungeScreen(
                        uiState = uiState,
                        initialGameId = initialGameId,
                        initialRoomCode = initialRoomCode,
                        onSignedIn = {
                            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                            if (uid != null) viewModel.startOnlineObserversForSignedInUser(uid)
                        },
                        onBeforeSignOut = viewModel::markOfflineAndStopSocialObservers,
                        onCreateRoom = { chosenGameId ->
                            val initialExtra = if (chosenGameId == GameCatalog.RISK_ID) {
                                riskUiState.currentMatchOptions().toBoardStateEntries()
                            } else emptyMap()
                            viewModel.createOnlineRoom(
                                gameId = chosenGameId,
                                initialExtraBoardState = initialExtra,
                            )
                        },
                        onCreateRoomWithRequest = { req -> handleCreateRoomRequest(req, false) },
                        onJoinRoom = { code -> viewModel.joinOnlineRoom(code) },
                        onOpenRoom = viewModel::openOnlineRoom,
                        onStartOnlineMatch = {
                            val activeRoom = uiState.activeOnlineRoom
                            if (activeRoom?.isPreparationEnabled == true) {
                                viewModel.startOnlinePreparationAsHost(activeRoom)
                            } else {
                                when (activeRoom?.gameId) {
                                    GameCatalog.RISK_ID -> riskViewModel.startOnlineRiskMatchAsHost(activeRoom)
                                    GameCatalog.MARS_ID -> marsViewModel.startOnlineMatchAsHost(activeRoom)
                                    GameCatalog.DEAD_OF_WINTER_ID -> dowViewModel.startOnlineDowMatchAsHost(activeRoom)
                                    GameCatalog.SHELEM_ID -> shelemViewModel.startOnlineMatchAsHost(activeRoom)
                                    GameCatalog.HOKM_ID -> hokmViewModel.startOnlineMatchAsHost(activeRoom)
                                    GameCatalog.HEARTS_ID -> heartsViewModel.startOnlineMatchAsHost(activeRoom)
                                    GameCatalog.HAFT_KHABIS_ID -> haftKhabisViewModel.startOnlineMatchAsHost(activeRoom)
                                    GameCatalog.MONOPOLY_ID -> monopolyViewModel.startOnlineMatchAsHost(activeRoom)
                                    GameCatalog.CATAN_ID -> catanViewModel.startOnlineMatchAsHost(activeRoom)
                                    GameCatalog.WINGSPAN_ID -> wingspanViewModel.startOnlineMatchAsHost(activeRoom)
                                    GameCatalog.POWERGRID_ID -> powerGridViewModel.startOnlineMatchAsHost(activeRoom)
                                    else -> viewModel.startOnlineMatchAsHost()
                                }
                            }
                        },
                        onEnterActiveMatch = {
                            when (uiState.activeOnlineRoom?.gameId) {
                                GameCatalog.RISK_ID -> if (riskUiState.gameState != null) {
                                    navController.navigate(GuildHallRoutes.RISK_MATCH) { launchSingleTop = true }
                                }
                                GameCatalog.MARS_ID -> if (marsUiState.matchState != null) {
                                    navController.navigate(GuildHallRoutes.MARS_MATCH) { launchSingleTop = true }
                                }
                                GameCatalog.DEAD_OF_WINTER_ID -> if (dowUiState.gameState != null) {
                                    navController.navigate(GuildHallRoutes.DOW_MATCH) { launchSingleTop = true }
                                }
                                GameCatalog.SHELEM_ID -> if (shelemUiState.matchState != null) {
                                    navController.navigate(GuildHallRoutes.SHELEM_MATCH) { launchSingleTop = true }
                                }
                                GameCatalog.HOKM_ID -> if (hokmUiState.matchState != null) {
                                    navController.navigate(GuildHallRoutes.HOKM_MATCH) { launchSingleTop = true }
                                }
                                GameCatalog.HEARTS_ID -> if (heartsUiState.matchState != null) {
                                    navController.navigate(GuildHallRoutes.HEARTS_MATCH) { launchSingleTop = true }
                                }
                                GameCatalog.HAFT_KHABIS_ID -> if (haftKhabisUiState.matchState != null) {
                                    navController.navigate(GuildHallRoutes.HAFT_KHABIS_MATCH) { launchSingleTop = true }
                                }
                                GameCatalog.MONOPOLY_ID -> if (monopolyUiState.matchState != null) {
                                    navController.navigate(GuildHallRoutes.MONOPOLY_MATCH) { launchSingleTop = true }
                                }
                                GameCatalog.CATAN_ID -> if (catanUiState.matchState != null) {
                                    navController.navigate(GuildHallRoutes.CATAN_MATCH) { launchSingleTop = true }
                                }
                                GameCatalog.WINGSPAN_ID -> if (wingspanUiState.matchState != null) {
                                    navController.navigate(GuildHallRoutes.WINGSPAN_MATCH) { launchSingleTop = true }
                                }
                                GameCatalog.POWERGRID_ID -> if (powerGridUiState.matchState != null) {
                                    navController.navigate(GuildHallRoutes.POWERGRID_MATCH) { launchSingleTop = true }
                                }
                                else -> if (uiState.gameState != null) {
                                    navController.navigate(GuildHallRoutes.CHINATOWN_MATCH) { launchSingleTop = true }
                                }
                            }
                        },
                        onLeaveLobby = { viewModel.leaveActiveOnlineLobby(terminateIfHost = false) },
                        onTerminateLobby = { viewModel.leaveActiveOnlineLobby(terminateIfHost = true) },
                        onToggleOnlineVoiceChat = viewModel::setOnlineVoiceChatEnabled,
                        onToggleOnlinePreparation = viewModel::setOnlinePreparationEnabled,
                        onRollOnlinePrepDie = viewModel::submitOnlinePreparationRoll,
                        onPickOnlinePrepColor = viewModel::submitOnlinePreparationColor,
                        onLaunchOnlinePreparedMatch = {
                            val activeRoom = uiState.activeOnlineRoom
                            val prep = activeRoom?.decodedPreparationState()
                            if (activeRoom != null && prep != null && prep.phaseEnum() == PreparationPhase.ORDER_REVEAL) {
                                val finalSeats = GamePreparationEngine.buildFinalOrderedSeats(prep)
                                when (activeRoom.gameId) {
                                    GameCatalog.RISK_ID -> riskViewModel.startOnlineRiskMatchAsHost(
                                        room = activeRoom,
                                        victoryMode = riskUiState.selectedVictoryMode,
                                        overrideSeats = finalSeats,
                                    )
                                    GameCatalog.MARS_ID -> marsViewModel.startOnlineMatchAsHost(
                                        room = activeRoom,
                                        overrideSeats = finalSeats,
                                    )
                                    GameCatalog.DEAD_OF_WINTER_ID -> dowViewModel.startOnlineDowMatchAsHost(
                                        room = activeRoom,
                                        overrideSeats = finalSeats,
                                    )
                                    GameCatalog.SHELEM_ID -> shelemViewModel.startOnlineMatchAsHost(
                                        room = activeRoom,
                                        overrideSeats = finalSeats,
                                    )
                                    GameCatalog.HOKM_ID -> hokmViewModel.startOnlineMatchAsHost(
                                        room = activeRoom,
                                        overrideSeats = finalSeats,
                                    )
                                    GameCatalog.HEARTS_ID -> heartsViewModel.startOnlineMatchAsHost(
                                        room = activeRoom,
                                        overrideSeats = finalSeats,
                                    )
                                    GameCatalog.HAFT_KHABIS_ID -> haftKhabisViewModel.startOnlineMatchAsHost(
                                        room = activeRoom,
                                        overrideSeats = finalSeats,
                                    )
                                    GameCatalog.MONOPOLY_ID -> monopolyViewModel.startOnlineMatchAsHost(
                                        room = activeRoom,
                                        overrideSeats = finalSeats,
                                    )
                                    GameCatalog.CATAN_ID -> catanViewModel.startOnlineMatchAsHost(
                                        room = activeRoom,
                                        overrideSeats = finalSeats,
                                    )
                                    GameCatalog.WINGSPAN_ID -> wingspanViewModel.startOnlineMatchAsHost(
                                        room = activeRoom,
                                        overrideSeats = finalSeats,
                                    )
                                    GameCatalog.POWERGRID_ID -> powerGridViewModel.startOnlineMatchAsHost(
                                        room = activeRoom,
                                        overrideSeats = finalSeats,
                                    )
                                    else -> viewModel.startOnlineMatchAsHost(overrideSeats = finalSeats)
                                }
                            }
                        },
                        onCancelOnlinePreparation = viewModel::cancelOnlinePreparationAsHost,
                        onInviteFriendToActiveRoom = viewModel::inviteFriendToActiveRoom,
                        onSendRoomChat = viewModel::sendRoomChatMessage,
                        onSetRoomChatOpen = viewModel::setRoomChatOpen,
                        onClearRoomChatError = viewModel::clearRoomChatError,
                        riskVictoryMode = riskUiState.selectedVictoryMode,
                        onSelectRiskVictoryMode = riskViewModel::setVictoryMode,
                        riskSetupStyle = riskUiState.selectedSetupStyle,
                        onSelectRiskSetupStyle = riskViewModel::setSetupStyle,
                        riskRevisedStaticSetup = riskUiState.revisedStaticSetup,
                        onSelectRiskRevisedStaticSetup = riskViewModel::setRevisedStaticSetup,
                        riskTroopLimitMode = riskUiState.troopLimitMode,
                        onSelectRiskTroopLimitMode = riskViewModel::setTroopLimitMode,
                        riskBotDifficulty = riskUiState.selectedBotDifficulty,
                        onSelectRiskBotDifficulty = riskViewModel::setGlobalBotDifficulty,
                        onUpdateOnlineRiskOptions = { options ->
                            viewModel.updateOnlineLobbyBoardOptions(
                                expectedGameId = GameCatalog.RISK_ID,
                                optionsEntries = options.normalized().toBoardStateEntries(),
                                failureMessage = "Could not update Risk match options.",
                            )
                        },
                        marsCorporateEra = marsUiState.corporateEraEnabled,
                        marsDraftEnabled = marsUiState.draftEnabled,
                        marsPreludeEnabled = marsUiState.preludeEnabled,
                        marsBonusExpansionsEnabled = marsUiState.bonusExpansionsEnabled,
                        shelemDeckVariant = shelemUiState.selectedDeckVariant,
                        onSelectShelemDeckVariant = shelemViewModel::setSelectedDeckVariant,
                        shelemTargetScore = shelemUiState.selectedTargetScore,
                        onSelectShelemTargetScore = shelemViewModel::setSelectedTargetScore,
                        shelemDoubleNegativeEnabled = shelemUiState.doubleNegativeEnabled,
                        onSetShelemDoubleNegative = shelemViewModel::setDoubleNegativeEnabled,
                        shelemFivePlayerPartnerEnabled = shelemUiState.fivePlayerPartnerEnabled,
                        onSetShelemFivePlayerPartner = shelemViewModel::setFivePlayerPartnerEnabled,
                        shelemFreezeRuleEnabled = shelemUiState.freezeRuleEnabled,
                        onSetShelemFreezeRule = shelemViewModel::setFreezeRuleEnabled,
                        shelemScoreSpreadWinEnabled = shelemUiState.scoreSpreadWinEnabled,
                        onSetShelemScoreSpreadWin = shelemViewModel::setScoreSpreadWinEnabled,
                        shelemContractOnlyScoringEnabled = shelemUiState.contractOnlyScoringEnabled,
                        onSetShelemContractOnlyScoring = shelemViewModel::setContractOnlyScoringEnabled,
                        shelemTableTheme = shelemUiState.tableTheme,
                        onSelectShelemTableTheme = shelemViewModel::setTableTheme,
                        hokmTargetScore = hokmUiState.targetScore,
                        onSelectHokmTargetScore = hokmViewModel::setTargetScore,
                        hokmAllowBaamPush = hokmUiState.allowBaamPush,
                        onSetHokmAllowBaamPush = hokmViewModel::setAllowBaamPush,
                        hokmAllowNoTrumpModes = hokmUiState.allowNoTrumpModes,
                        onSetHokmAllowNoTrumpModes = hokmViewModel::setAllowNoTrumpModes,
                        heartsTargetScore = heartsUiState.targetScore,
                        onSelectHeartsTargetScore = heartsViewModel::setTargetScore,
                        heartsJackOfDiamondsBonus = heartsUiState.jackOfDiamondsBonus,
                        onSetHeartsJackOfDiamondsBonus = heartsViewModel::setJackOfDiamondsBonus,
                        haftKhabisMatchMode = haftKhabisUiState.matchMode,
                        onSelectHaftKhabisMatchMode = haftKhabisViewModel::setMatchMode,
                        onUpdatePowerGridOnlineOptions = { options ->
                            val modules = (options["modules"] as? List<*>)
                                ?.mapNotNull { raw ->
                                    (raw as? String)?.let { name ->
                                        runCatching { PowerGridModule.valueOf(name) }.getOrNull()
                                    }
                                }
                                ?.toSet()
                                .orEmpty()
                            val fabled = options["fabledCardId"] as? String
                            powerGridViewModel.setOnlineOptions(modules, fabled)
                            viewModel.updateOnlineLobbyBoardOptions(
                                expectedGameId = GameCatalog.POWERGRID_ID,
                                optionsEntries = options,
                                failureMessage = "Could not update Power Grid options.",
                            )
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                strategyBoardNavGraph(
                    ctx = navContext,
                    riskViewModel = riskViewModel,
                )
                thematicBoardNavGraph(
                    ctx = navContext,
                    marsViewModel = marsViewModel,
                    dowViewModel = dowViewModel,
                )
                persianCardNavGraph(
                    ctx = navContext,
                    shelemViewModel = shelemViewModel,
                    hokmViewModel = hokmViewModel,
                )
                parlorCardNavGraph(
                    ctx = navContext,
                    heartsViewModel = heartsViewModel,
                    haftKhabisViewModel = haftKhabisViewModel,
                )
                tabletopBoardNavGraph(
                    ctx = navContext,
                    monopolyViewModel = monopolyViewModel,
                    catanViewModel = catanViewModel,
                )
                wingspanNavGraph(
                    ctx = navContext,
                    wingspanViewModel = wingspanViewModel,
                )
                powerGridNavGraph(
                    ctx = navContext,
                    powerGridViewModel = powerGridViewModel,
                )
            }

            // Global Floating Walkie-Talkie & Live Direct Friend Voice Call Overlay
            WalkieTalkieFloatingOverlay(
                uiState = walkieUiState,
                isPersian = isPersian,
                onStartTransmit = walkieController::startTransmit,
                onStopTransmit = { walkieController.stopTransmit(playRogerBeep = true) },
                onSetMenuOpen = walkieController::setMenuOpen,
                onCallPeer = walkieController::requestPrivateCall,
                onCancelOutgoingCall = { walkieController.cancelOutgoingRing() },
                onAnswerIncomingCall = walkieController::answerIncomingCall,
                onDeclineIncomingCall = walkieController::declineIncomingCall,
                onHangUpPrivateCall = {
                    if (walkieUiState.isDirectFriendCall) {
                        viewModel.endActiveDirectCall()
                    } else {
                        walkieController.hangUpPrivateCall()
                    }
                },
                onToggleMutePeer = walkieController::toggleMutePeer,
                onToggleDeafen = walkieController::toggleDeafen,
                onToggleRadioSfx = walkieController::toggleRadioSfx,
                onChangeVoiceVolume = { vol ->
                    walkieController.setVoiceVolume(vol)
                    viewModel.setWalkieVoiceVolume(vol)
                },
                onChangeMicBoost = { boost ->
                    walkieController.setMicBoost(boost)
                    viewModel.setWalkieMicBoost(boost)
                },
                onToggleNoiseCancel = { enabled ->
                    walkieController.setNoiseCancelEnabled(enabled)
                    viewModel.setWalkieNoiseCancelEnabled(enabled)
                },
                onToggleHandsFreeMic = walkieController::toggleHandsFreeMic,
                onSetHandsFreeMic = walkieController::setHandsFreeMic,
                onOpenCallPrivacy = if (signedInUid != null) {
                    { showCallPrivacySheet = true }
                } else {
                    null
                },
            )

            // Global Incoming / Outgoing Direct Online Friend Call Banner & Neutral Notices
            DirectFriendCallOverlay(
                directCallState = uiState.directCallState,
                soundManager = viewModel.soundManager,
                isPersian = isPersian,
                onAnswerIncoming = {
                    if (!globalMicPermissionGate.hasPermission) {
                        globalMicPermissionGate.requestPermission()
                    }
                    viewModel.answerIncomingDirectCall()
                },
                onDeclineIncoming = viewModel::declineIncomingDirectCall,
                onCancelOutgoing = viewModel::cancelOutgoingDirectCall,
                onDismissNotice = viewModel::clearDirectCallNotice,
            )

            // Global Telegram-Style Call Privacy Settings Sheet
            if (showCallPrivacySheet && signedInUid != null) {
                CallPrivacySettingsSheet(
                    myUid = signedInUid,
                    callPrivacyState = uiState.callPrivacyState,
                    acceptedFriendships = acceptedFriendships,
                    friendProfiles = uiState.friendsState.friendProfiles,
                    blockedCount = uiState.blockedUsers.size,
                    isPersian = isPersian,
                    onDismiss = { showCallPrivacySheet = false },
                    onUpdatePrivacy = viewModel::updateCallPrivacy,
                    onSetException = viewModel::setCallException,
                    onRemoveException = viewModel::removeCallException,
                )
            }

            // Global Daily Mission Completion & Profile Coin-Transfer Celebration Overlay
            uiState.activeMissionCelebration?.let { celebration ->
                MissionRewardCelebrationOverlay(
                    event = celebration,
                    playerName = uiState.localDisplayName,
                    playerAvatarId = uiState.localAvatarId,
                    onClaimNow = viewModel::claimDailyMission,
                    onDismiss = viewModel::dismissMissionCelebration,
                )
            }

            // Global GitHub Release Update Notification Dialog (suppressed in dev/debug builds)
            val availableUpdate = (uiState.updateCheckState as? UpdateCheckState.UpdateAvailable)?.release
            if (!BuildConfig.DEBUG && uiState.showUpdateDialog && availableUpdate != null) {
                UpdateAvailableDialog(
                    currentVersion = uiState.currentAppVersion,
                    release = availableUpdate,
                    onConfirmUpdate = { release ->
                        viewModel.dismissUpdateDialog()
                        GitHubUpdateManager.openReleaseInBrowser(context, release)
                    },
                    onLater = viewModel::dismissUpdateDialog,
                    onSkipVersion = viewModel::skipUpdateVersion,
                )
            }
            }
        }
    }
}
