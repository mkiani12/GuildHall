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
import com.example.core.achievements.EndGameAchievementPopupDialog
import com.example.core.audio.LocalHapticsEnabled
import com.example.core.audio.LocalSoundManager
import com.example.core.i18n.AppLanguage
import com.example.core.missions.MissionRewardCelebrationOverlay
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.preparation.GamePreparationEngine
import com.example.core.preparation.GamePreparationMapDock
import com.example.core.preparation.GamePreparationOverlay
import com.example.core.preparation.PreparationPhase
import com.example.core.registry.GameCatalog
import com.example.core.registry.GuildPlayMode
import com.example.core.theme.GuildHallTheme
import com.example.core.update.GitHubUpdateManager
import com.example.core.update.UpdateCheckState
import com.example.core.missions.MissionEvent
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
import com.example.games.chinatown.ui.screens.InteractiveTutorialScreen
import com.example.games.chinatown.ui.screens.MatchWorkspaceScreen
import com.example.games.chinatown.ui.screens.NearbyLocalLobbyScreen
import com.example.games.chinatown.ui.screens.PassAndPlayLobbyScreen
import com.example.games.chinatown.viewmodel.GameSessionViewModel
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.ui.screens.DowNearbyLobbyScreen
import com.example.games.deadofwinter.ui.screens.DowPassAndPlayLobbyScreen
import com.example.games.deadofwinter.ui.screens.DowTutorialScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.ui.screens.MarsInteractiveTutorialScreen
import com.example.games.mars.ui.screens.MarsMatchWorkspaceScreen
import com.example.games.mars.ui.screens.MarsNearbyLobbyScreen
import com.example.games.mars.ui.screens.MarsPassAndPlaySetupScreen
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.risk.model.RiskMatchOptions
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.ui.screens.RiskInteractiveTutorialScreen
import com.example.games.risk.ui.screens.RiskMatchWorkspaceScreen
import com.example.games.risk.ui.screens.RiskNearbyLobbyScreen
import com.example.games.risk.ui.screens.RiskPassAndPlayLobbyScreen
import com.example.games.risk.viewmodel.RiskSessionViewModel
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.ui.screens.ShelemMatchWorkspaceScreen
import com.example.games.shelem.ui.screens.ShelemNearbyLobbyScreen
import com.example.games.shelem.ui.screens.ShelemPassAndPlayLobbyScreen
import com.example.games.shelem.ui.screens.ShelemTutorialScreen
import com.example.games.shelem.viewmodel.ShelemSessionViewModel
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.ui.screens.HokmMatchWorkspaceScreen
import com.example.games.hokm.ui.screens.HokmNearbyLobbyScreen
import com.example.games.hokm.ui.screens.HokmPassAndPlayLobbyScreen
import com.example.games.hokm.ui.screens.HokmTutorialScreen
import com.example.games.hokm.viewmodel.HokmSessionViewModel
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsPlayMode
import com.example.games.hearts.ui.screens.HeartsMatchWorkspaceScreen
import com.example.games.hearts.ui.screens.HeartsNearbyLobbyScreen
import com.example.games.hearts.ui.screens.HeartsPassAndPlayLobbyScreen
import com.example.games.hearts.ui.screens.HeartsTutorialScreen
import com.example.games.hearts.viewmodel.HeartsSessionViewModel
import com.example.games.haftkhabis.model.HaftKhabisPhase
import com.example.games.haftkhabis.model.HaftKhabisPlayMode
import com.example.games.haftkhabis.ui.screens.HaftKhabisMatchWorkspaceScreen
import com.example.games.haftkhabis.ui.screens.HaftKhabisNearbyLobbyScreen
import com.example.games.haftkhabis.ui.screens.HaftKhabisPassAndPlayLobbyScreen
import com.example.games.haftkhabis.ui.screens.HaftKhabisTutorialScreen
import com.example.games.haftkhabis.viewmodel.HaftKhabisSessionViewModel
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.ui.screens.MonopolyMatchWorkspaceScreen
import com.example.games.monopoly.ui.screens.MonopolyNearbyLobbyScreen
import com.example.games.monopoly.ui.screens.MonopolyPassAndPlayLobbyScreen
import com.example.games.monopoly.ui.screens.MonopolyTutorialScreen
import com.example.games.monopoly.viewmodel.MonopolySessionViewModel
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.ui.screens.CatanMatchWorkspaceScreen
import com.example.games.catan.ui.screens.CatanNearbyLobbyScreen
import com.example.games.catan.ui.screens.CatanPassAndPlayLobbyScreen
import com.example.games.catan.ui.screens.CatanTutorialScreen
import com.example.games.catan.viewmodel.CatanSessionViewModel
import com.example.hub.GameLauncherScreen
import com.example.hub.GuildHallHomeScreen
import com.example.hub.OnlineLoungeScreen
import com.example.hub.PlayerProfileScreen
import com.example.hub.RoomChatModalSheet
import com.example.hub.RoomCreationRequest
import com.example.hub.SettingsScreen
import com.example.hub.UpdateAvailableDialog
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
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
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

    val canReplaceWithBot = when (uiState.gameState?.modeEnum()) {
        GameMode.PASS_AND_PLAY -> true
        GameMode.NEARBY_LOCAL -> nearbyState.role == NearbyRole.HOST
        GameMode.ONLINE -> {
            val uid = uiState.signedInUid
            uid != null && uiState.activeOnlineRoom?.hostUid == uid
        }
        null -> false
    }

    val canHostKickRiskPlayers = when (riskUiState.gameState?.modeEnum()) {
        GameMode.PASS_AND_PLAY -> true
        GameMode.NEARBY_LOCAL -> riskNearbyState.role == NearbyRole.HOST
        GameMode.ONLINE -> {
            val uid = uiState.signedInUid
            uid != null && riskUiState.activeOnlineHostUid == uid
        }
        null -> false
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
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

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
            (currentRoute == GuildHallRoutes.CATAN_MATCH && catanUiState.isOnline)

        val chinatownLocalConnected = nearbyState.connectedEndpoints.isNotEmpty() &&
            nearbyState.activeGameId == GameCatalog.CHINATOWN_ID
        val riskLocalConnected = riskNearbyState.connectedEndpoints.isNotEmpty() &&
            riskNearbyState.activeGameId == GameCatalog.RISK_ID
        val marsLocalConnected = marsNearbyState.connectedEndpoints.isNotEmpty() &&
            marsNearbyState.activeGameId == GameCatalog.MARS_ID

        val chinatownLocalActive = uiState.nearbyVoiceChatEnabled &&
            chinatownLocalConnected &&
            !isOnOnlineMatchOrLounge
        val riskLocalActive = riskUiState.nearbyVoiceChatEnabled &&
            riskLocalConnected &&
            !isOnOnlineMatchOrLounge
        val marsLocalActive = marsUiState.nearbyVoiceChatEnabled &&
            marsLocalConnected &&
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

    val callFriendPreferringLocalNearby: (String, String, Int) -> Unit = { friendUid, friendName, friendAvatarId ->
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
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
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
                        onUpdateOnlineRiskOptions = viewModel::updateOnlineRiskMatchOptions,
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
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.CHINATOWN_TUTORIAL) {
                    InteractiveTutorialScreen(
                        onFinishTutorial = {
                            viewModel.markTutorialCompleted()
                            navController.popBackStack()
                        },
                    )
                }

                composable(GuildHallRoutes.CHINATOWN_PASS_AND_PLAY) {
                    PassAndPlayLobbyScreen(
                        seats = uiState.passAndPlaySeats,
                        savedLocalMatch = uiState.savedLocalMatch,
                        onResumeSavedMatch = { resumeSavedLocalMatchAndOpen(GameCatalog.CHINATOWN_ID) },
                        onUpdateSeatName = { idx, name ->
                            uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                                viewModel.updatePassAndPlaySeatName(seat.id, name)
                            }
                        },
                        onCycleSeatColor = { idx ->
                            uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                                viewModel.cyclePassAndPlaySeatColor(seat.id)
                            }
                        },
                        onUpdateSeatAvatar = { idx, avatarId ->
                            uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                                viewModel.updatePassAndPlaySeatAvatar(seat.id, avatarId)
                            }
                        },
                        onToggleSeatBot = { idx ->
                            uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                                viewModel.togglePassAndPlaySeatBot(seat.id)
                            }
                        },
                        onAddSeat = viewModel::addPassAndPlaySeat,
                        onRemoveSeat = { idx ->
                            uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                                viewModel.removePassAndPlaySeat(seat.id)
                            }
                        },
                        onStartMatch = {
                            viewModel.restartLocalMatch()
                            if (viewModel.uiState.value.gameState != null) {
                                navController.navigate(GuildHallRoutes.CHINATOWN_MATCH) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onBack = { navController.popBackStack() },
                        preparationStageEnabled = uiState.preparationStageEnabled,
                        activePreparation = uiState.activePreparation,
                        onTogglePreparationStage = viewModel::setPreparationStageEnabled,
                        onRollPrepDie = viewModel::rollPreparationDie,
                        onRollAllPrepDice = viewModel::rollAllPendingPreparationDice,
                        onPickPrepColor = viewModel::pickPreparationColor,
                        onLaunchPreparedMatch = viewModel::launchPreparedMatch,
                        onCancelPreparation = viewModel::cancelPreparation,
                        botDifficulty = uiState.chinatownBotDifficulty,
                        onSelectBotDifficulty = viewModel::setChinatownBotDifficulty,
                        onCycleSeatBotDifficulty = { idx ->
                            uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                                viewModel.cyclePassAndPlaySeatBotDifficulty(seat.id)
                            }
                        },
                    )
                }

                composable(GuildHallRoutes.CHINATOWN_NEARBY) {
                    NearbyLocalLobbyScreen(
                        displayName = uiState.localDisplayName,
                        nearbyState = nearbyState,
                        roster = uiState.nearbyRoster,
                        voiceChatEnabled = uiState.nearbyVoiceChatEnabled,
                        onToggleVoiceChat = viewModel::setNearbyVoiceChatEnabled,
                        onStartHosting = viewModel::startNearbyHost,
                        onStartScanning = viewModel::startNearbyScan,
                        onConnectToTable = viewModel::connectToNearbyTable,
                        onStartMatchAsHost = { viewModel.startNearbyMatchAsHost() },
                        onStopAndBack = {
                            viewModel.stopNearbySession()
                            navController.popBackStack()
                        },
                        localPlayerId = uiState.localPlayerId,
                        preparationStageEnabled = uiState.preparationStageEnabled,
                        activePreparation = uiState.activePreparation,
                        onTogglePreparationStage = viewModel::setPreparationStageEnabled,
                        onRollPrepDie = viewModel::rollPreparationDie,
                        onPickPrepColor = viewModel::pickPreparationColor,
                        onLaunchPreparedMatch = viewModel::launchPreparedMatch,
                        onCancelPreparation = viewModel::cancelPreparation,
                        botDifficulty = uiState.chinatownBotDifficulty,
                        onSelectBotDifficulty = viewModel::setChinatownBotDifficulty,
                        onCycleSeatBotDifficulty = { idx ->
                            uiState.passAndPlaySeats.getOrNull(idx)?.let { seat ->
                                viewModel.cyclePassAndPlaySeatBotDifficulty(seat.id)
                            }
                        },
                    )
                }

                composable(GuildHallRoutes.CHINATOWN_MATCH) {
                    MatchWorkspaceScreen(
                        uiState = uiState,
                        soundEnabled = uiState.soundEnabled,
                        canReplaceWithBot = canReplaceWithBot,
                        onToggleSound = viewModel::toggleSoundEnabled,
                        onFocusBlock = viewModel::focusBlock,
                        onLotTapped = viewModel::onLotTappedOnBoard,
                        onToggleKeepLot = viewModel::toggleKeepLotSelection,
                        onConfirmKeepLots = viewModel::confirmKeepLots,
                        onDrawShops = viewModel::drawShopsForActivePlayer,
                        onSelectShopToBuild = viewModel::selectShopToBuild,
                        onUpdateTradeDraft = viewModel::updateTradeDraft,
                        onSendTradeOffer = viewModel::sendTradeOffer,
                        onRespondTradeOffer = viewModel::respondToTradeOffer,
                        onCounterTradeOffer = viewModel::prepareCounterOffer,
                        onToggleDoneTrading = viewModel::toggleDoneTrading,
                        onToggleDoneBuilding = viewModel::toggleDoneBuilding,
                        onUndoLastBuild = viewModel::undoLastBuild,
                        onUndoAllBuilds = viewModel::undoAllBuilds,
                        onAdvanceIncome = viewModel::advanceFromIncome,
                        onRevealPrivacyCurtain = viewModel::revealPrivacyCurtain,
                        onSwitchPassAndPlayPlayer = { pid -> viewModel.switchPassAndPlayViewingPlayer(pid) },
                        onReplacePlayerWithBot = viewModel::replacePlayerWithBot,
                        onDismissEndGameAwards = viewModel::dismissEndGameAwards,
                        onReplayEndGameAwards = viewModel::replayEndGameAwards,
                        onClearBanner = viewModel::clearBanner,
                        onRematchPassAndPlay = { viewModel.startPassAndPlayMatch() },
                        onSendRoomChat = viewModel::sendRoomChatMessage,
                        onSetRoomChatOpen = viewModel::setRoomChatOpen,
                        onClearRoomChatError = viewModel::clearRoomChatError,
                        nearbyState = nearbyState,
                        onReconnectNearby = viewModel::reconnectToNearbyMatch,
                        onReclaimOnlineSeat = viewModel::reclaimOnlineChinatownSeat,
                        friendUids = friendUids,
                        pendingFriendUids = pendingFriendUids,
                        blockedUids = uiState.blockedUids,
                        onSendFriendRequest = viewModel::sendFriendRequestToPlayer,
                        onViewPlayerProfile = { uid ->
                            navController.navigate(GuildHallRoutes.playerProfile(uid)) {
                                launchSingleTop = true
                            }
                        },
                        savedLocalMatch = uiState.savedLocalMatch,
                        isReconnectingOnline = uiState.isReconnectingOnlineMatch,
                        onResumeSavedMatch = { viewModel.resumeSavedLocalMatch() },
                        onRestartLocalMatch = { viewModel.restartLocalMatch() },
                        onExitToHub = {
                            viewModel.exitMatchToHub(terminateOnlineIfHost = false)
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onTerminateMatchAsHost = {
                            viewModel.exitMatchToHub(terminateOnlineIfHost = true)
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                    )
                    uiState.activePreparation?.let { prep ->
                        val isPassPlay = prep.mode == GameMode.PASS_AND_PLAY.name
                        GamePreparationOverlay(
                            state = prep,
                            localSeatId = if (isPassPlay) null else uiState.localPlayerId,
                            isPassAndPlay = isPassPlay,
                            isHostOrLocal = isPassPlay || nearbyState.role == NearbyRole.HOST,
                            isPersian = isPersian,
                            onRollDie = viewModel::rollPreparationDie,
                            onRollAllRemaining = if (isPassPlay) viewModel::rollAllPendingPreparationDice else null,
                            onPickColor = viewModel::pickPreparationColor,
                            onLaunchMatch = viewModel::launchPreparedMatch,
                            onCancel = viewModel::cancelPreparation,
                        )
                    }
                }

                composable(GuildHallRoutes.RISK_TUTORIAL) {
                    RiskInteractiveTutorialScreen(
                        onFinishTutorial = {
                            viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.RISK_ID))
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.RISK_PASS_AND_PLAY) {
                    RiskPassAndPlayLobbyScreen(
                        seats = riskUiState.passAndPlaySeats,
                        victoryMode = riskUiState.selectedVictoryMode,
                        setupStyle = riskUiState.selectedSetupStyle,
                        revisedStaticSetup = riskUiState.revisedStaticSetup,
                        troopLimitMode = riskUiState.troopLimitMode,
                        botDifficulty = riskUiState.selectedBotDifficulty,
                        bannerMessage = riskUiState.bannerMessage,
                        savedLocalMatch = riskUiState.savedLocalMatch,
                        onResumeSavedMatch = { resumeSavedLocalMatchAndOpen(GameCatalog.RISK_ID) },
                        onSelectVictoryMode = riskViewModel::setVictoryMode,
                        onSelectSetupStyle = riskViewModel::setSetupStyle,
                        onSelectRevisedStaticSetup = riskViewModel::setRevisedStaticSetup,
                        onSelectTroopLimitMode = riskViewModel::setTroopLimitMode,
                        onSelectBotDifficulty = riskViewModel::setGlobalBotDifficulty,
                        onUpdateSeatName = riskViewModel::updatePassAndPlaySeatName,
                        onCycleSeatColor = riskViewModel::cyclePassAndPlaySeatColor,
                        onUpdateSeatAvatar = riskViewModel::updatePassAndPlaySeatAvatar,
                        onToggleSeatBot = riskViewModel::togglePassAndPlaySeatBot,
                        onCycleSeatBotDifficulty = riskViewModel::cyclePassAndPlaySeatBotDifficulty,
                        onAddSeat = riskViewModel::addPassAndPlaySeat,
                        onRemoveSeat = riskViewModel::removePassAndPlaySeat,
                        onStartMatch = {
                            riskViewModel.restartLocalMatch()
                            if (riskViewModel.uiState.value.gameState != null) {
                                navController.navigate(GuildHallRoutes.RISK_MATCH) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onBack = { navController.popBackStack() },
                        preparationStageEnabled = riskUiState.preparationStageEnabled,
                        activePreparation = riskUiState.activePreparation,
                        onTogglePreparationStage = riskViewModel::setPreparationStageEnabled,
                        onRollPrepDie = riskViewModel::rollPreparationDie,
                        onRollAllPrepDice = riskViewModel::rollAllPendingPreparationDice,
                        onPickPrepColor = riskViewModel::pickPreparationColor,
                        onLaunchPreparedMatch = riskViewModel::launchPreparedMatch,
                        onCancelPreparation = riskViewModel::cancelPreparation,
                    )
                }

                composable(GuildHallRoutes.RISK_NEARBY) {
                    RiskNearbyLobbyScreen(
                        displayName = uiState.localDisplayName,
                        nearbyState = riskNearbyState,
                        roster = riskUiState.nearbyRoster,
                        victoryMode = riskUiState.selectedVictoryMode,
                        setupStyle = riskUiState.selectedSetupStyle,
                        revisedStaticSetup = riskUiState.revisedStaticSetup,
                        troopLimitMode = riskUiState.troopLimitMode,
                        botDifficulty = riskUiState.selectedBotDifficulty,
                        voiceChatEnabled = riskUiState.nearbyVoiceChatEnabled,
                        onToggleVoiceChat = riskViewModel::setNearbyVoiceChatEnabled,
                        onSelectVictoryMode = riskViewModel::setVictoryMode,
                        onSelectSetupStyle = riskViewModel::setSetupStyle,
                        onSelectRevisedStaticSetup = riskViewModel::setRevisedStaticSetup,
                        onSelectTroopLimitMode = riskViewModel::setTroopLimitMode,
                        onSelectBotDifficulty = riskViewModel::setGlobalBotDifficulty,
                        onStartHosting = riskViewModel::startNearbyHost,
                        onStartScanning = riskViewModel::startNearbyScan,
                        onConnectToTable = riskViewModel::connectToNearbyTable,
                        onStartMatchAsHost = { riskViewModel.startNearbyMatchAsHost() },
                        onStopAndBack = {
                            riskViewModel.stopNearbySession()
                            navController.popBackStack()
                        },
                        localPlayerId = riskUiState.localPlayerId,
                        preparationStageEnabled = riskUiState.preparationStageEnabled,
                        activePreparation = riskUiState.activePreparation,
                        onTogglePreparationStage = riskViewModel::setPreparationStageEnabled,
                        onRollPrepDie = riskViewModel::rollPreparationDie,
                        onPickPrepColor = riskViewModel::pickPreparationColor,
                        onLaunchPreparedMatch = riskViewModel::launchPreparedMatch,
                        onCancelPreparation = riskViewModel::cancelPreparation,
                    )
                }

                composable(GuildHallRoutes.RISK_MATCH) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        RiskMatchWorkspaceScreen(
                            uiState = riskUiState,
                            soundEnabled = uiState.soundEnabled,
                            canHostKickPlayers = canHostKickRiskPlayers,
                            roomChatState = uiState.roomChatState,
                            onToggleSound = viewModel::toggleSoundEnabled,
                            onTerritoryTapped = riskViewModel::onTerritoryTapped,
                            onSetDeployBatch = riskViewModel::setDeployBatchSize,
                            onUndoLastReinforce = riskViewModel::undoLastReinforcement,
                            onUndoAllReinforce = riskViewModel::undoAllReinforcements,
                            onConfirmReinforce = riskViewModel::confirmReinforcements,
                            onDismissBattleAnimation = riskViewModel::dismissBattleAnimation,
                            onSelectAttackDice = riskViewModel::setSelectedAttackDice,
                            onRollAttack = riskViewModel::executeManualAttack,
                            onAutoBlitz = { keep -> riskViewModel.executeAutoBlitz(stopAtArmies = keep) },
                            onAutoBlitzWithRounds = riskViewModel::executeAutoBlitz,
                            onConfirmOccupy = riskViewModel::confirmOccupyArmies,
                            onEndAttack = riskViewModel::endAttackPhase,
                            onConfirmFortify = riskViewModel::confirmFortify,
                            onSkipFortify = riskViewModel::skipFortifyAndEndTurn,
                            onSkipStartingManeuver = riskViewModel::skipStartingManeuver,
                            onToggleCardSelection = riskViewModel::toggleCardSelection,
                            onAutoPickCardSet = riskViewModel::autoSelectBestCardSet,
                            onConfirmTradeCards = riskViewModel::confirmTradeSelectedCards,
                            onSetCardsSheetOpen = riskViewModel::setCardsSheetOpen,
                            onSetObjectivesSheetOpen = riskViewModel::setObjectivesSheetOpen,
                            onClaimObjective = riskViewModel::claimObjective,
                            onDismissRevealedObjective = riskViewModel::dismissRevealedObjective,
                            onSetMissionDialogOpen = riskViewModel::setMissionDialogOpen,
                            onSetRulesDialogOpen = riskViewModel::setRulesDialogOpen,
                            onToggleBattleLog = riskViewModel::toggleBattleLogExpanded,
                            onToggleMapAutoZoom = riskViewModel::toggleMapAutoZoom,
                            onToggleOtherPlayersDiceRolls = riskViewModel::toggleShowOtherPlayersDiceRolls,
                            onToggleMapFlagsLayer = riskViewModel::toggleShowOwnerFlagsLayer,
                            onSetCommandersSheetOpen = riskViewModel::setCommandersSheetOpen,
                            onKickPlayerToBot = riskViewModel::kickPlayerAndReplaceWithBot,
                            onReclaimLocalSeat = riskViewModel::reclaimLocalSeat,
                            onRevealPrivacyCurtain = riskViewModel::revealPrivacyCurtain,
                            onClearSelection = riskViewModel::clearSelection,
                            onSendRoomChat = viewModel::sendRoomChatMessage,
                            onSetRoomChatOpen = viewModel::setRoomChatOpen,
                            onClearRoomChatError = viewModel::clearRoomChatError,
                            onRematchPassAndPlay = { riskViewModel.startPassAndPlayMatch() },
                            nearbyState = riskNearbyState,
                            onReconnectNearby = riskViewModel::reconnectToNearbyMatch,
                            friendUids = friendUids,
                            pendingFriendUids = pendingFriendUids,
                            blockedUids = uiState.blockedUids,
                            onSendFriendRequest = viewModel::sendFriendRequestToPlayer,
                            onViewPlayerProfile = { uid ->
                                navController.navigate(GuildHallRoutes.playerProfile(uid)) {
                                    launchSingleTop = true
                                }
                            },
                            savedLocalMatch = riskUiState.savedLocalMatch,
                            isReconnectingOnline = uiState.isReconnectingOnlineMatch,
                            onResumeSavedMatch = { riskViewModel.resumeSavedLocalMatch() },
                            onRestartLocalMatch = { riskViewModel.restartLocalMatch() },
                            onExitToHub = {
                                riskViewModel.exitMatchToHub()
                                viewModel.clearOnlineRecoveryPointer()
                                val room = uiState.activeOnlineRoom
                                if (room?.gameId == GameCatalog.RISK_ID) {
                                    if (room.status == "IN_PROGRESS") {
                                        viewModel.detachActiveOnlineRoomToBackground()
                                    } else {
                                        viewModel.leaveActiveOnlineLobby(terminateIfHost = false)
                                    }
                                }
                                navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                            },
                            onTerminateMatchAsHost = {
                                riskViewModel.exitMatchToHub()
                                viewModel.terminateActiveOnlineRoomAsHost()
                                navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                            },
                        )
                        riskUiState.activePreparation?.let { prep ->
                            val isPassPlay = prep.mode == GameMode.PASS_AND_PLAY.name
                            val prepSelfSeatId = if (isPassPlay) {
                                prep.passAndPlaySelfSeatId()
                                    ?: riskUiState.viewingPlayerId
                            } else {
                                riskUiState.localPlayerId
                            }
                            GamePreparationMapDock(
                                state = prep,
                                localSeatId = prepSelfSeatId,
                                isPassAndPlay = isPassPlay,
                                isHostOrLocal = isPassPlay || riskNearbyState.role == NearbyRole.HOST,
                                isPersian = isPersian,
                                allowCancel = false,
                                onRollDie = riskViewModel::rollPreparationDie,
                                onRollAllRemaining = if (isPassPlay) riskViewModel::rollAllPendingPreparationDice else null,
                                onPickColor = riskViewModel::pickPreparationColor,
                                onLaunchMatch = riskViewModel::launchPreparedMatch,
                                onCancel = riskViewModel::cancelPreparation,
                            )
                        }
                    }
                    if (riskUiState.gameState?.phaseEnum() == RiskPhase.GAME_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
                        EndGameAchievementPopupDialog(
                            awards = uiState.pendingEndGameAwards,
                            onDismiss = viewModel::dismissEndGameAwards,
                        )
                    }
                }

                composable(GuildHallRoutes.MARS_TUTORIAL) {
                    MarsInteractiveTutorialScreen(
                        onComplete = {
                            viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.MARS_ID))
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.MARS_PASS_AND_PLAY) {
                    MarsPassAndPlaySetupScreen(
                        uiState = marsUiState,
                        viewModel = marsViewModel,
                        savedLocalMatch = marsUiState.savedLocalMatch,
                        onResumeSavedMatch = {
                            resumeSavedLocalMatchAndOpen(GameCatalog.MARS_ID)
                        },
                        onStartMatch = {
                            navController.navigate(GuildHallRoutes.MARS_MATCH) {
                                launchSingleTop = true
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.MARS_NEARBY) {
                    MarsNearbyLobbyScreen(
                        uiState = marsUiState,
                        nearbyState = marsNearbyState,
                        viewModel = marsViewModel,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.MARS_MATCH) {
                    val marsRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.MARS_ID }
                    val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                    MarsMatchWorkspaceScreen(
                        uiState = marsUiState,
                        viewModel = marsViewModel,
                        nearbyState = marsNearbyState,
                        activeOnlineHostUid = marsRoom?.hostUid,
                        currentOnlineUid = currentUid,
                        savedLocalMatch = marsUiState.savedLocalMatch,
                        isReconnectingOnline = uiState.isReconnectingOnlineMatch,
                        soundEnabled = uiState.soundEnabled,
                        onToggleSound = viewModel::toggleSoundEnabled,
                        roomChatState = uiState.roomChatState,
                        onSendRoomChat = viewModel::sendRoomChatMessage,
                        onSetRoomChatOpen = viewModel::setRoomChatOpen,
                        onClearRoomChatError = viewModel::clearRoomChatError,
                        pendingEndGameAwards = uiState.pendingEndGameAwards,
                        onDismissEndGameAwards = viewModel::dismissEndGameAwards,
                        onResumeSavedMatch = { marsViewModel.resumeSavedLocalMatch() },
                        onRestartLocalMatch = { marsViewModel.restartLocalMatch() },
                        onExitToHub = {
                            marsViewModel.leaveMatch()
                            viewModel.clearOnlineRecoveryPointer()
                            val room = uiState.activeOnlineRoom
                            if (room?.gameId == GameCatalog.MARS_ID) {
                                if (room.status == "IN_PROGRESS") {
                                    viewModel.detachActiveOnlineRoomToBackground()
                                } else {
                                    viewModel.leaveActiveOnlineLobby(terminateIfHost = false)
                                }
                            }
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onTerminateMatchAsHost = {
                            marsViewModel.leaveMatch()
                            viewModel.terminateActiveOnlineRoomAsHost()
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                    )
                    marsUiState.activePreparation?.let { prep ->
                        val isPassPlay = prep.mode == MarsPlayMode.PASS_AND_PLAY.name
                        GamePreparationOverlay(
                            state = prep,
                            localSeatId = if (isPassPlay) null else marsUiState.localPlayerId,
                            isPassAndPlay = isPassPlay,
                            isHostOrLocal = isPassPlay || marsNearbyState.role == NearbyRole.HOST,
                            isPersian = isPersian,
                            onRollDie = marsViewModel::rollPreparationDie,
                            onRollAllRemaining = if (isPassPlay) marsViewModel::rollAllPendingPreparationDice else null,
                            onPickColor = marsViewModel::pickPreparationColor,
                            onLaunchMatch = marsViewModel::launchPreparedMatch,
                            onCancel = marsViewModel::cancelPreparation,
                        )
                    }
                }

                composable(GuildHallRoutes.DOW_TUTORIAL) {
                    val dowStrings = remember(isPersian) { DowStrings(isPersian) }
                    DowTutorialScreen(
                        strings = dowStrings,
                        onFinishTutorial = {
                            viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.DEAD_OF_WINTER_ID))
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.DOW_PASS_AND_PLAY) {
                    val dowStrings = remember(isPersian) { DowStrings(isPersian) }
                    DowPassAndPlayLobbyScreen(
                        uiState = dowUiState,
                        strings = dowStrings,
                        viewModel = dowViewModel,
                        onBack = { navController.popBackStack() },
                        onStartMatch = {
                            navController.navigate(GuildHallRoutes.DOW_MATCH) { launchSingleTop = true }
                        },
                    )
                }

                composable(GuildHallRoutes.DOW_NEARBY) {
                    val dowStrings = remember(isPersian) { DowStrings(isPersian) }
                    DowNearbyLobbyScreen(
                        uiState = dowUiState,
                        nearbyState = dowNearbyState,
                        strings = dowStrings,
                        viewModel = dowViewModel,
                        onBack = { navController.popBackStack() },
                        onStartMatch = {
                            navController.navigate(GuildHallRoutes.DOW_MATCH) { launchSingleTop = true }
                        },
                    )
                }

                composable(GuildHallRoutes.DOW_MATCH) {
                    val dowStrings = remember(isPersian) { DowStrings(isPersian) }
                    val dowRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.DEAD_OF_WINTER_ID }
                    val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                    DowMatchWorkspaceScreen(
                        uiState = dowUiState,
                        nearbyState = dowNearbyState,
                        strings = dowStrings,
                        viewModel = dowViewModel,
                        activeOnlineHostUid = dowRoom?.hostUid,
                        currentOnlineUid = currentUid,
                        soundEnabled = uiState.soundEnabled,
                        onToggleSound = viewModel::toggleSoundEnabled,
                        roomChatState = uiState.roomChatState,
                        onSendRoomChat = viewModel::sendRoomChatMessage,
                        onSetRoomChatOpen = viewModel::setRoomChatOpen,
                        onClearRoomChatError = viewModel::clearRoomChatError,
                        onExitToHub = {
                            dowViewModel.exitMatchToHub()
                            viewModel.clearOnlineRecoveryPointer()
                            val room = uiState.activeOnlineRoom
                            if (room?.gameId == GameCatalog.DEAD_OF_WINTER_ID) {
                                if (room.status == "IN_PROGRESS") {
                                    viewModel.detachActiveOnlineRoomToBackground()
                                } else {
                                    viewModel.leaveActiveOnlineLobby(terminateIfHost = false)
                                }
                            }
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onTerminateMatchAsHost = {
                            dowViewModel.exitMatchToHub()
                            viewModel.terminateActiveOnlineRoomAsHost()
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                    )
                    dowUiState.activePreparation?.let { prep ->
                        val isPassPlay = prep.mode == GameMode.PASS_AND_PLAY.name
                        GamePreparationOverlay(
                            state = prep,
                            localSeatId = if (isPassPlay) null else dowUiState.localPlayerId,
                            isPassAndPlay = isPassPlay,
                            isHostOrLocal = isPassPlay || dowNearbyState.role == NearbyRole.HOST,
                            isPersian = isPersian,
                            onRollDie = dowViewModel::rollPreparationDie,
                            onRollAllRemaining = if (isPassPlay) dowViewModel::rollAllPendingPreparationDice else null,
                            onPickColor = dowViewModel::pickPreparationColor,
                            onLaunchMatch = dowViewModel::launchPreparedMatch,
                            onCancel = dowViewModel::cancelPreparation,
                        )
                    }
                    if (dowUiState.gameState?.phaseEnum() == DowPhase.GAME_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
                        EndGameAchievementPopupDialog(
                            awards = uiState.pendingEndGameAwards,
                            onDismiss = viewModel::dismissEndGameAwards,
                        )
                    }
                }

                composable(GuildHallRoutes.SHELEM_TUTORIAL) {
                    ShelemTutorialScreen(
                        onBack = { navController.popBackStack() },
                        onStartPracticeMatch = {
                            viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.SHELEM_ID))
                            shelemViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.SHELEM_MATCH) { launchSingleTop = true }
                        },
                    )
                }

                composable(GuildHallRoutes.SHELEM_PASS_AND_PLAY) {
                    ShelemPassAndPlayLobbyScreen(
                        uiState = shelemUiState,
                        onSelectPlayerCount = shelemViewModel::setSelectedPlayerCount,
                        onSelectDeckVariant = shelemViewModel::setSelectedDeckVariant,
                        onSelectTargetScore = shelemViewModel::setSelectedTargetScore,
                        onSetDoubleNegative = shelemViewModel::setDoubleNegativeEnabled,
                        onSetFivePlayerPartner = shelemViewModel::setFivePlayerPartnerEnabled,
                        onSetFreezeRule = shelemViewModel::setFreezeRuleEnabled,
                        onSetScoreSpreadWin = shelemViewModel::setScoreSpreadWinEnabled,
                        onSetContractOnlyScoring = shelemViewModel::setContractOnlyScoringEnabled,
                        onSetStartingBid = shelemViewModel::setStartingBid,
                        onSelectTableTheme = shelemViewModel::setTableTheme,
                        onSelectDeckSkin = shelemViewModel::setDeckSkin,
                        onUpdateSeatName = shelemViewModel::updatePassAndPlaySeatName,
                        onToggleSeatBot = shelemViewModel::togglePassAndPlaySeatBot,
                        onSelectSeatDifficulty = shelemViewModel::setPassAndPlaySeatDifficulty,
                        onStartMatch = {
                            shelemViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.SHELEM_MATCH) { launchSingleTop = true }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.SHELEM_NEARBY) {
                    ShelemNearbyLobbyScreen(
                        uiState = shelemUiState,
                        nearbyState = shelemNearbyState,
                        onHostTable = shelemViewModel::hostNearbyTable,
                        onScanTables = shelemViewModel::scanNearbyTables,
                        onConnectToTable = shelemViewModel::connectToNearbyTable,
                        onStopNearby = shelemViewModel::stopNearbySession,
                        onAddBot = shelemViewModel::addNearbyBotSeat,
                        onRemoveBot = shelemViewModel::removeNearbyBotSeat,
                        onSelectDeckVariant = shelemViewModel::setSelectedDeckVariant,
                        onSelectTargetScore = shelemViewModel::setSelectedTargetScore,
                        onSetDoubleNegative = shelemViewModel::setDoubleNegativeEnabled,
                        onSetFivePlayerPartner = shelemViewModel::setFivePlayerPartnerEnabled,
                        onSetFreezeRule = shelemViewModel::setFreezeRuleEnabled,
                        onSetScoreSpreadWin = shelemViewModel::setScoreSpreadWinEnabled,
                        onSetContractOnlyScoring = shelemViewModel::setContractOnlyScoringEnabled,
                        onSetStartingBid = shelemViewModel::setStartingBid,
                        onSelectTableTheme = shelemViewModel::setTableTheme,
                        onSelectDeckSkin = shelemViewModel::setDeckSkin,
                        onToggleNearbyVoice = shelemViewModel::setNearbyVoiceChatEnabled,
                        onStartMatchAsHost = {
                            shelemViewModel.startNearbyMatchAsHost()
                            navController.navigate(GuildHallRoutes.SHELEM_MATCH) { launchSingleTop = true }
                        },
                        onBack = {
                            shelemViewModel.stopNearbySession()
                            navController.popBackStack()
                        },
                    )
                }

                composable(GuildHallRoutes.SHELEM_MATCH) {
                    val shelemRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.SHELEM_ID }
                    val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
                    val isHostOfShelem = when (shelemUiState.matchState?.mode) {
                        ShelemPlayMode.PASS_AND_PLAY -> true
                        ShelemPlayMode.NEARBY -> shelemNearbyState.role == NearbyRole.HOST
                        ShelemPlayMode.ONLINE -> currentUid.isNotBlank() && shelemRoom?.hostUid == currentUid
                        null -> false
                    }
                    ShelemMatchWorkspaceScreen(
                        uiState = shelemUiState,
                        soundEnabled = uiState.soundEnabled,
                        isCurrentUserHost = isHostOfShelem,
                        roomChatState = uiState.roomChatState,
                        currentUid = currentUid,
                        onToggleSound = viewModel::toggleSoundEnabled,
                        onDispatchAction = shelemViewModel::dispatchAction,
                        onDismissPrivacyCurtain = shelemViewModel::dismissPrivacyCurtain,
                        onSelectTableTheme = shelemViewModel::setTableTheme,
                        onSelectDeckSkin = shelemViewModel::setDeckSkin,
                        onClearError = shelemViewModel::clearError,
                        onClearBanner = shelemViewModel::clearBanner,
                        onClearDramaticCue = shelemViewModel::clearDramaticCue,
                        onSendRoomChat = viewModel::sendRoomChatMessage,
                        onClearRoomChatError = viewModel::clearRoomChatError,
                        onMarkRoomChatRead = { viewModel.setRoomChatOpen(true) },
                        onRestartLocalMatch = shelemViewModel::restartLocalMatch,
                        onLeaveTable = {
                            shelemViewModel.exitMatch()
                            viewModel.clearOnlineRecoveryPointer()
                            val room = uiState.activeOnlineRoom
                            if (room?.gameId == GameCatalog.SHELEM_ID) {
                                if (room.status == "IN_PROGRESS") {
                                    viewModel.detachActiveOnlineRoomToBackground()
                                } else {
                                    viewModel.leaveActiveOnlineLobby(terminateIfHost = false)
                                }
                            }
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onTerminateHostMatch = {
                            shelemViewModel.exitMatch()
                            viewModel.terminateActiveOnlineRoomAsHost()
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onLeaveKeepOpen = if (shelemUiState.matchState?.mode == ShelemPlayMode.ONLINE) {
                            {
                                shelemViewModel.exitMatch()
                                viewModel.detachActiveOnlineRoomToBackground()
                                navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                            }
                        } else {
                            null
                        },
                    )
                    if (shelemUiState.matchState?.phase == ShelemPhase.MATCH_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
                        EndGameAchievementPopupDialog(
                            awards = uiState.pendingEndGameAwards,
                            onDismiss = viewModel::dismissEndGameAwards,
                        )
                    }
                }

                composable(GuildHallRoutes.HOKM_TUTORIAL) {
                    HokmTutorialScreen(
                        onStartPractice = {
                            viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.HOKM_ID))
                            hokmViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.HOKM_MATCH) { launchSingleTop = true }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.HOKM_PASS_AND_PLAY) {
                    HokmPassAndPlayLobbyScreen(
                        uiState = hokmUiState,
                        onSelectTargetScore = hokmViewModel::setTargetScore,
                        onSetAllowNoTrumpModes = hokmViewModel::setAllowNoTrumpModes,
                        onSetAllowBaamPush = hokmViewModel::setAllowBaamPush,
                        onSelectBotDifficulty = hokmViewModel::setBotDifficulty,
                        onSelectDeckSkin = hokmViewModel::setDeckSkin,
                        onUpdateSeatName = { idx, name -> hokmViewModel.updatePassSeat(index = idx, name = name) },
                        onToggleSeatBot = { idx ->
                            val currentIsBot = hokmUiState.passAndPlaySeats.getOrNull(idx)?.isBot ?: true
                            hokmViewModel.updatePassSeat(index = idx, isBot = !currentIsBot)
                        },
                        onSelectSeatDifficulty = { idx, diff -> hokmViewModel.updatePassSeat(index = idx, difficulty = diff) },
                        onResumeSavedMatch = {
                            if (hokmViewModel.resumeSavedLocalMatch()) {
                                navController.navigate(GuildHallRoutes.HOKM_MATCH) { launchSingleTop = true }
                            }
                        },
                        onDiscardSavedMatch = hokmViewModel::discardSavedLocalMatch,
                        onStartMatch = {
                            hokmViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.HOKM_MATCH) { launchSingleTop = true }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.HOKM_NEARBY) {
                    HokmNearbyLobbyScreen(
                        uiState = hokmUiState,
                        nearbyState = hokmNearbyState,
                        onHostTable = hokmViewModel::hostNearbyTable,
                        onScanTables = hokmViewModel::scanNearbyTables,
                        onConnectToTable = hokmViewModel::connectToNearbyTable,
                        onStopNearby = hokmViewModel::stopNearbySession,
                        onSelectTargetScore = hokmViewModel::setTargetScore,
                        onSetAllowNoTrumpModes = hokmViewModel::setAllowNoTrumpModes,
                        onSetAllowBaamPush = hokmViewModel::setAllowBaamPush,
                        onSelectBotDifficulty = hokmViewModel::setBotDifficulty,
                        onSelectDeckSkin = hokmViewModel::setDeckSkin,
                        onToggleNearbyVoice = hokmViewModel::setNearbyVoiceChatEnabled,
                        onStartMatchAsHost = {
                            hokmViewModel.startNearbyMatchAsHost()
                            navController.navigate(GuildHallRoutes.HOKM_MATCH) { launchSingleTop = true }
                        },
                        onBack = {
                            hokmViewModel.stopNearbySession()
                            navController.popBackStack()
                        },
                    )
                }

                composable(GuildHallRoutes.HOKM_MATCH) {
                    val hokmRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.HOKM_ID }
                    val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
                    val isHostOfHokm = when (hokmUiState.matchState?.mode) {
                        HokmPlayMode.PASS_AND_PLAY -> true
                        HokmPlayMode.NEARBY -> hokmNearbyState.role == NearbyRole.HOST
                        HokmPlayMode.ONLINE -> currentUid.isNotBlank() && hokmRoom?.hostUid == currentUid
                        null -> false
                    }
                    HokmMatchWorkspaceScreen(
                        uiState = hokmUiState,
                        soundEnabled = uiState.soundEnabled,
                        isCurrentUserHost = isHostOfHokm,
                        roomChatState = uiState.roomChatState,
                        currentUid = currentUid,
                        onToggleSound = viewModel::toggleSoundEnabled,
                        onDispatchAction = hokmViewModel::dispatchAction,
                        onDismissPrivacyCurtain = hokmViewModel::dismissPrivacyCurtain,
                        onSelectDeckSkin = hokmViewModel::setDeckSkin,
                        onClearError = hokmViewModel::clearError,
                        onClearBanner = hokmViewModel::clearBanner,
                        onClearDramaticCue = hokmViewModel::clearDramaticCue,
                        onSendRoomChat = viewModel::sendRoomChatMessage,
                        onClearRoomChatError = viewModel::clearRoomChatError,
                        onMarkRoomChatRead = { viewModel.setRoomChatOpen(true) },
                        onRestartLocalMatch = hokmViewModel::restartLocalMatch,
                        onLeaveTable = {
                            hokmViewModel.exitMatch()
                            viewModel.clearOnlineRecoveryPointer()
                            val room = uiState.activeOnlineRoom
                            if (room?.gameId == GameCatalog.HOKM_ID) {
                                if (room.status == "IN_PROGRESS") {
                                    viewModel.detachActiveOnlineRoomToBackground()
                                } else {
                                    viewModel.leaveActiveOnlineLobby(terminateIfHost = false)
                                }
                            }
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onTerminateHostMatch = {
                            hokmViewModel.exitMatch()
                            viewModel.terminateActiveOnlineRoomAsHost()
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onLeaveKeepOpen = if (hokmUiState.matchState?.mode == HokmPlayMode.ONLINE) {
                            {
                                hokmViewModel.exitMatch()
                                viewModel.detachActiveOnlineRoomToBackground()
                                navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                            }
                        } else {
                            null
                        },
                    )
                    if (hokmUiState.matchState?.phase == HokmPhase.MATCH_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
                        EndGameAchievementPopupDialog(
                            awards = uiState.pendingEndGameAwards,
                            onDismiss = viewModel::dismissEndGameAwards,
                        )
                    }
                }

                composable(GuildHallRoutes.HEARTS_TUTORIAL) {
                    HeartsTutorialScreen(
                        onPlayNow = {
                            viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.HEARTS_ID))
                            heartsViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.HEARTS_MATCH) { launchSingleTop = true }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.HEARTS_PASS_AND_PLAY) {
                    HeartsPassAndPlayLobbyScreen(
                        uiState = heartsUiState,
                        onSelectVariant = heartsViewModel::setVariant,
                        onSelectPlayerCount = heartsViewModel::setPlayerCount,
                        onSelectTargetScore = heartsViewModel::setTargetScore,
                        onSetJackOfDiamondsBonus = heartsViewModel::setJackOfDiamondsBonus,
                        onSetQueenBreaksHearts = heartsViewModel::setQueenBreaksHearts,
                        onSelectBotDifficulty = heartsViewModel::setBotDifficulty,
                        onSelectDeckSkin = heartsViewModel::setDeckSkin,
                        onUpdateSeatName = { idx, name -> heartsViewModel.updatePassSeat(index = idx, name = name) },
                        onToggleSeatBot = { idx ->
                            val currentIsBot = heartsUiState.passAndPlaySeats.getOrNull(idx)?.isBot ?: true
                            heartsViewModel.updatePassSeat(index = idx, isBot = !currentIsBot)
                        },
                        onSelectSeatDifficulty = { idx, diff -> heartsViewModel.updatePassSeat(index = idx, difficulty = diff) },
                        onResumeSavedMatch = {
                            if (heartsViewModel.resumeSavedLocalMatch()) {
                                navController.navigate(GuildHallRoutes.HEARTS_MATCH) { launchSingleTop = true }
                            }
                        },
                        onDiscardSavedMatch = heartsViewModel::discardSavedLocalMatch,
                        onStartMatch = {
                            heartsViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.HEARTS_MATCH) { launchSingleTop = true }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.HEARTS_NEARBY) {
                    HeartsNearbyLobbyScreen(
                        uiState = heartsUiState,
                        nearbyState = heartsNearbyState,
                        onHostTable = heartsViewModel::hostNearbyTable,
                        onScanTables = heartsViewModel::scanNearbyTables,
                        onConnectTable = heartsViewModel::connectToNearbyTable,
                        onStopNearby = heartsViewModel::stopNearbySession,
                        onSelectVariant = heartsViewModel::setVariant,
                        onSelectPlayerCount = heartsViewModel::setPlayerCount,
                        onSelectTargetScore = heartsViewModel::setTargetScore,
                        onSetJackOfDiamondsBonus = heartsViewModel::setJackOfDiamondsBonus,
                        onSetQueenBreaksHearts = heartsViewModel::setQueenBreaksHearts,
                        onSelectBotDifficulty = heartsViewModel::setBotDifficulty,
                        onSelectDeckSkin = heartsViewModel::setDeckSkin,
                        onToggleVoiceChat = heartsViewModel::setNearbyVoiceChatEnabled,
                        onStartNearbyMatch = {
                            heartsViewModel.startNearbyMatchAsHost()
                            navController.navigate(GuildHallRoutes.HEARTS_MATCH) { launchSingleTop = true }
                        },
                        onBack = {
                            heartsViewModel.stopNearbySession()
                            navController.popBackStack()
                        },
                    )
                }

                composable(GuildHallRoutes.HEARTS_MATCH) {
                    val heartsRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.HEARTS_ID }
                    val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
                    val isHostOfHearts = when (heartsUiState.matchState?.mode) {
                        HeartsPlayMode.PASS_AND_PLAY -> true
                        HeartsPlayMode.NEARBY -> heartsNearbyState.role == NearbyRole.HOST
                        HeartsPlayMode.ONLINE -> currentUid.isNotBlank() && heartsRoom?.hostUid == currentUid
                        null -> false
                    }
                    HeartsMatchWorkspaceScreen(
                        uiState = heartsUiState,
                        soundEnabled = uiState.soundEnabled,
                        isCurrentUserHost = isHostOfHearts,
                        roomChatState = uiState.roomChatState,
                        currentUid = currentUid,
                        onToggleSound = viewModel::toggleSoundEnabled,
                        onTogglePassCard = heartsViewModel::togglePassCard,
                        onClearPassSelection = heartsViewModel::clearPassSelection,
                        onConfirmPass = heartsViewModel::confirmPassSelection,
                        onDispatchAction = heartsViewModel::dispatchAction,
                        onDismissPrivacyCurtain = heartsViewModel::dismissPrivacyCurtain,
                        onSelectDeckSkin = heartsViewModel::setDeckSkin,
                        onClearError = heartsViewModel::clearError,
                        onClearBanner = heartsViewModel::clearBanner,
                        onClearDramaticCue = heartsViewModel::clearDramaticCue,
                        onSendRoomChat = viewModel::sendRoomChatMessage,
                        onClearRoomChatError = viewModel::clearRoomChatError,
                        onMarkRoomChatRead = { viewModel.setRoomChatOpen(true) },
                        onRestartLocalMatch = heartsViewModel::restartLocalMatch,
                        onLeaveTable = {
                            heartsViewModel.exitMatch()
                            viewModel.clearOnlineRecoveryPointer()
                            val room = uiState.activeOnlineRoom
                            if (room?.gameId == GameCatalog.HEARTS_ID) {
                                if (room.status == "IN_PROGRESS") {
                                    viewModel.detachActiveOnlineRoomToBackground()
                                } else {
                                    viewModel.leaveActiveOnlineLobby(terminateIfHost = false)
                                }
                            }
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onTerminateHostMatch = {
                            heartsViewModel.exitMatch()
                            viewModel.terminateActiveOnlineRoomAsHost()
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onLeaveKeepOpen = if (heartsUiState.matchState?.mode == HeartsPlayMode.ONLINE) {
                            {
                                heartsViewModel.exitMatch()
                                viewModel.detachActiveOnlineRoomToBackground()
                                navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                            }
                        } else {
                            null
                        },
                    )
                    if (heartsUiState.matchState?.phase == HeartsPhase.MATCH_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
                        EndGameAchievementPopupDialog(
                            awards = uiState.pendingEndGameAwards,
                            onDismiss = viewModel::dismissEndGameAwards,
                        )
                    }
                }

                composable(GuildHallRoutes.HAFT_KHABIS_TUTORIAL) {
                    HaftKhabisTutorialScreen(
                        onPlayNow = {
                            viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.HAFT_KHABIS_ID))
                            haftKhabisViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.HAFT_KHABIS_MATCH) { launchSingleTop = true }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.HAFT_KHABIS_PASS_AND_PLAY) {
                    HaftKhabisPassAndPlayLobbyScreen(
                        uiState = haftKhabisUiState,
                        onSelectPlayerCount = haftKhabisViewModel::setPlayerCount,
                        onSelectMatchMode = haftKhabisViewModel::setMatchMode,
                        onSelectBotDifficulty = haftKhabisViewModel::setBotDifficulty,
                        onSelectDeckSkin = haftKhabisViewModel::selectDeckSkin,
                        onUpdateSeatName = haftKhabisViewModel::updateSeatName,
                        onToggleSeatBot = haftKhabisViewModel::toggleSeatBot,
                        onSelectSeatDifficulty = haftKhabisViewModel::setSeatDifficulty,
                        onResumeSavedMatch = {
                            if (haftKhabisViewModel.resumeSavedLocalMatch()) {
                                navController.navigate(GuildHallRoutes.HAFT_KHABIS_MATCH) { launchSingleTop = true }
                            }
                        },
                        onDiscardSavedMatch = haftKhabisViewModel::discardSavedLocalMatch,
                        onStartMatch = {
                            haftKhabisViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.HAFT_KHABIS_MATCH) { launchSingleTop = true }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.HAFT_KHABIS_NEARBY) {
                    HaftKhabisNearbyLobbyScreen(
                        uiState = haftKhabisUiState,
                        nearbyState = haftKhabisNearbyState,
                        onHostTable = haftKhabisViewModel::hostNearbyTable,
                        onScanTables = haftKhabisViewModel::scanNearbyTables,
                        onConnectTable = haftKhabisViewModel::connectToNearbyTable,
                        onStopNearby = haftKhabisViewModel::stopNearbySession,
                        onSelectPlayerCount = haftKhabisViewModel::setPlayerCount,
                        onSelectMatchMode = haftKhabisViewModel::setMatchMode,
                        onSelectBotDifficulty = haftKhabisViewModel::setBotDifficulty,
                        onSelectDeckSkin = haftKhabisViewModel::selectDeckSkin,
                        onToggleVoiceChat = haftKhabisViewModel::setNearbyVoiceChatEnabled,
                        onStartNearbyMatch = {
                            haftKhabisViewModel.startNearbyMatchAsHost()
                            navController.navigate(GuildHallRoutes.HAFT_KHABIS_MATCH) { launchSingleTop = true }
                        },
                        onBack = {
                            haftKhabisViewModel.stopNearbySession()
                            navController.popBackStack()
                        },
                    )
                }

                composable(GuildHallRoutes.HAFT_KHABIS_MATCH) {
                    val haftKhabisRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.HAFT_KHABIS_ID }
                    val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
                    val isHostOfHaftKhabis = when (haftKhabisUiState.matchState?.mode) {
                        HaftKhabisPlayMode.PASS_AND_PLAY -> true
                        HaftKhabisPlayMode.NEARBY -> haftKhabisNearbyState.role == NearbyRole.HOST
                        HaftKhabisPlayMode.ONLINE -> currentUid.isNotBlank() && haftKhabisRoom?.hostUid == currentUid
                        null -> false
                    }
                    HaftKhabisMatchWorkspaceScreen(
                        uiState = haftKhabisUiState,
                        soundEnabled = uiState.soundEnabled,
                        isCurrentUserHost = isHostOfHaftKhabis,
                        roomChatState = uiState.roomChatState,
                        currentUid = currentUid,
                        onToggleSound = viewModel::toggleSoundEnabled,
                        onDispatchAction = haftKhabisViewModel::dispatchAction,
                        onDismissPrivacyCurtain = haftKhabisViewModel::dismissPrivacyCurtain,
                        onSelectDeckSkin = haftKhabisViewModel::selectDeckSkin,
                        onClearError = haftKhabisViewModel::clearError,
                        onClearBanner = haftKhabisViewModel::clearBanner,
                        onClearDramaticCue = haftKhabisViewModel::clearDramaticCue,
                        onSendRoomChat = viewModel::sendRoomChatMessage,
                        onClearRoomChatError = viewModel::clearRoomChatError,
                        onMarkRoomChatRead = { viewModel.setRoomChatOpen(true) },
                        onRestartLocalMatch = haftKhabisViewModel::restartLocalMatch,
                        onLeaveTable = {
                            haftKhabisViewModel.leaveActiveMatch()
                            viewModel.clearOnlineRecoveryPointer()
                            val room = uiState.activeOnlineRoom
                            if (room?.gameId == GameCatalog.HAFT_KHABIS_ID) {
                                if (room.status == "IN_PROGRESS") {
                                    viewModel.detachActiveOnlineRoomToBackground()
                                } else {
                                    viewModel.leaveActiveOnlineLobby(terminateIfHost = false)
                                }
                            }
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onTerminateHostMatch = {
                            haftKhabisViewModel.leaveActiveMatch()
                            viewModel.terminateActiveOnlineRoomAsHost()
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onLeaveKeepOpen = if (haftKhabisUiState.matchState?.mode == HaftKhabisPlayMode.ONLINE) {
                            {
                                haftKhabisViewModel.leaveActiveMatch()
                                viewModel.detachActiveOnlineRoomToBackground()
                                navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                            }
                        } else {
                            null
                        },
                    )
                    if (haftKhabisUiState.matchState?.phase == HaftKhabisPhase.MATCH_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
                        EndGameAchievementPopupDialog(
                            awards = uiState.pendingEndGameAwards,
                            onDismiss = viewModel::dismissEndGameAwards,
                        )
                    }
                }

                composable(GuildHallRoutes.MONOPOLY_TUTORIAL) {
                    MonopolyTutorialScreen(
                        onFinish = {
                            viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.MONOPOLY_ID))
                            monopolyViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.MONOPOLY_MATCH) { launchSingleTop = true }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.MONOPOLY_PASS_AND_PLAY) {
                    MonopolyPassAndPlayLobbyScreen(
                        uiState = monopolyUiState,
                        onSelectPlayerCount = monopolyViewModel::setPlayerCount,
                        onUpdateSeatName = monopolyViewModel::updateSeatName,
                        onToggleSeatBot = monopolyViewModel::toggleSeatBot,
                        onCycleSeatToken = monopolyViewModel::cycleSeatToken,
                        onSetAuctionsEnabled = monopolyViewModel::setAuctionsEnabled,
                        onSetFreeParkingJackpotEnabled = monopolyViewModel::setFreeParkingJackpotEnabled,
                        onSetDoubleGoBonusEnabled = monopolyViewModel::setDoubleGoBonusEnabled,
                        onSetBotDifficulty = monopolyViewModel::setBotDifficulty,
                        onResumeSavedMatch = {
                            if (monopolyViewModel.resumeSavedLocalMatch()) {
                                navController.navigate(GuildHallRoutes.MONOPOLY_MATCH) { launchSingleTop = true }
                            }
                        },
                        onDiscardSavedMatch = monopolyViewModel::discardSavedLocalMatch,
                        onStartMatch = {
                            monopolyViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.MONOPOLY_MATCH) { launchSingleTop = true }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.MONOPOLY_NEARBY) {
                    MonopolyNearbyLobbyScreen(
                        uiState = monopolyUiState,
                        nearbyState = monopolyNearbyState,
                        onHostTable = monopolyViewModel::hostNearbyTable,
                        onScanTables = monopolyViewModel::scanNearbyTables,
                        onConnectTable = monopolyViewModel::connectToNearbyTable,
                        onStopNearby = monopolyViewModel::stopNearbySession,
                        onStartNearbyMatch = {
                            monopolyViewModel.startNearbyMatchAsHost()
                            navController.navigate(GuildHallRoutes.MONOPOLY_MATCH) { launchSingleTop = true }
                        },
                        onSetAuctionsEnabled = monopolyViewModel::setAuctionsEnabled,
                        onSetFreeParkingJackpotEnabled = monopolyViewModel::setFreeParkingJackpotEnabled,
                        onSetDoubleGoBonusEnabled = monopolyViewModel::setDoubleGoBonusEnabled,
                        onSetBotDifficulty = monopolyViewModel::setBotDifficulty,
                        onBack = {
                            monopolyViewModel.stopNearbySession()
                            navController.popBackStack()
                        },
                    )
                }

                composable(GuildHallRoutes.MONOPOLY_MATCH) {
                    val monopolyRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.MONOPOLY_ID }
                    val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
                    val matchState = monopolyUiState.matchState
                    var showMonopolyChat by remember { mutableStateOf(false) }
                    val isHostOfMonopoly = when (monopolyUiState.playMode) {
                        GuildPlayMode.PASS_AND_PLAY -> true
                        GuildPlayMode.NEARBY_LOCAL -> monopolyNearbyState.role == NearbyRole.HOST
                        GuildPlayMode.ONLINE -> currentUid.isNotBlank() && monopolyRoom?.hostUid == currentUid
                    }

                    MonopolyMatchWorkspaceScreen(
                        uiState = monopolyUiState,
                        canLocalControlTurn = matchState != null && monopolyViewModel.canLocalUserControlActiveTurn(monopolyUiState, matchState),
                        canLocalBidAuction = matchState != null && monopolyViewModel.canLocalUserBidInAuction(monopolyUiState, matchState),
                        soundEnabled = uiState.soundEnabled,
                        showChatButton = monopolyRoom != null && monopolyUiState.isOnline,
                        unreadChatCount = uiState.roomChatState.unreadCount,
                        onToggleSound = viewModel::toggleSoundEnabled,
                        onOpenChat = {
                            showMonopolyChat = true
                            viewModel.setRoomChatOpen(true)
                        },
                        onBoardSpaceTapped = monopolyViewModel::onBoardSpaceTapped,
                        onDismissInspectedSpace = monopolyViewModel::dismissInspectedSpace,
                        onDismissHandoff = monopolyViewModel::dismissHandoff,
                        onRollDice = monopolyViewModel::onRollDice,
                        onPayJailBail = monopolyViewModel::onPayJailBail,
                        onUseJailCard = monopolyViewModel::onUseJailCard,
                        onBuyProperty = monopolyViewModel::onBuyProperty,
                        onDeclineProperty = monopolyViewModel::onDeclineProperty,
                        onPlaceAuctionBid = monopolyViewModel::onPlaceAuctionBid,
                        onPassAuction = monopolyViewModel::onPassAuction,
                        onBuildHouse = monopolyViewModel::onBuildHouse,
                        onSellHouse = monopolyViewModel::onSellHouse,
                        onMortgage = monopolyViewModel::onMortgageProperty,
                        onUnmortgage = monopolyViewModel::onUnmortgageProperty,
                        onOpenTradeDrawer = { monopolyViewModel.openTradeDrawer() },
                        onCloseTradeDrawer = monopolyViewModel::closeTradeDrawer,
                        onSelectTradePartner = monopolyViewModel::selectTradePartner,
                        onTradeOfferCashChange = monopolyViewModel::setTradeOfferCash,
                        onTradeRequestCashChange = monopolyViewModel::setTradeRequestCash,
                        onTradeOfferJailChange = monopolyViewModel::setTradeOfferJailCards,
                        onTradeRequestJailChange = monopolyViewModel::setTradeRequestJailCards,
                        onSubmitTradeOffer = monopolyViewModel::submitTradeDraft,
                        onRespondTrade = monopolyViewModel::onRespondToTrade,
                        onSettleDebt = monopolyViewModel::onSettleDebt,
                        onDeclareBankruptcy = monopolyViewModel::onDeclareBankruptcy,
                        onEndTurn = monopolyViewModel::onEndTurn,
                        onToggleLogs = monopolyViewModel::toggleLogsDialog,
                        onToggleRules = monopolyViewModel::toggleRulesDialog,
                        onConcludeByNetWorth = monopolyViewModel::onConcludeByNetWorth,
                        onPlayAgain = {
                            monopolyViewModel.startPassAndPlayMatch()
                        },
                        onDismissDrawnCard = monopolyViewModel::dismissDrawnCard,
                        onReopenLastDrawnCard = monopolyViewModel::reopenLastDrawnCard,
                        onToggleTradeEquityCalculator = { monopolyViewModel.toggleTradeEquityCalculator() },
                        onApplyTradeCashBalance = monopolyViewModel::applyTradeCashBalance,
                        onLeaveMatch = {
                            monopolyViewModel.leaveActiveMatch()
                            viewModel.clearOnlineRecoveryPointer()
                            val room = uiState.activeOnlineRoom
                            if (room?.gameId == GameCatalog.MONOPOLY_ID) {
                                if (room.status == "IN_PROGRESS") {
                                    viewModel.detachActiveOnlineRoomToBackground()
                                } else {
                                    viewModel.leaveActiveOnlineLobby(terminateIfHost = false)
                                }
                            }
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        isCurrentUserHost = isHostOfMonopoly,
                        onTerminateHostMatch = {
                            monopolyViewModel.leaveActiveMatch()
                            viewModel.terminateActiveOnlineRoomAsHost()
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onLeaveKeepOpen = if (monopolyUiState.isOnline) {
                            {
                                monopolyViewModel.leaveActiveMatch()
                                viewModel.detachActiveOnlineRoomToBackground()
                                navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                            }
                        } else {
                            null
                        },
                    )
                    if (showMonopolyChat && monopolyRoom != null) {
                        RoomChatModalSheet(
                            roomCode = monopolyRoom.roomCode,
                            currentUid = currentUid,
                            chatState = uiState.roomChatState,
                            onSendMessage = viewModel::sendRoomChatMessage,
                            onClearError = viewModel::clearRoomChatError,
                            onDismiss = {
                                showMonopolyChat = false
                                viewModel.setRoomChatOpen(false)
                            },
                        )
                    }
                    if (matchState?.phaseEnum() == MonopolyPhase.GAME_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
                        EndGameAchievementPopupDialog(
                            awards = uiState.pendingEndGameAwards,
                            onDismiss = viewModel::dismissEndGameAwards,
                        )
                    }
                }

                composable(GuildHallRoutes.CATAN_TUTORIAL) {
                    CatanTutorialScreen(
                        onBack = { navController.popBackStack() },
                        onCompleted = {
                            viewModel.recordExternalMissionEvent(MissionEvent.TutorialCompleted(GameCatalog.CATAN_ID))
                            catanViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.CATAN_MATCH) { launchSingleTop = true }
                        },
                    )
                }

                composable(GuildHallRoutes.CATAN_PASS_AND_PLAY) {
                    CatanPassAndPlayLobbyScreen(
                        uiState = catanUiState,
                        onBack = { navController.popBackStack() },
                        onSetPlayerCount = catanViewModel::setPlayerCount,
                        onUpdateSeatName = catanViewModel::updateSeatName,
                        onToggleSeatBot = catanViewModel::toggleSeatBot,
                        onSetBoardPreset = catanViewModel::setBoardPreset,
                        onSetFriendlyRobber = catanViewModel::setFriendlyRobber,
                        onSetHarborMasterEnabled = catanViewModel::setHarborMasterEnabled,
                        onSetGoldHexesEnabled = catanViewModel::setGoldHexesEnabled,
                        onSetTargetVp = catanViewModel::setTargetVictoryPoints,
                        onSetBotDifficulty = catanViewModel::setBotDifficulty,
                        onResumeSavedMatch = {
                            if (catanViewModel.resumeSavedLocalMatch()) {
                                navController.navigate(GuildHallRoutes.CATAN_MATCH) { launchSingleTop = true }
                            }
                        },
                        onDiscardSavedMatch = catanViewModel::discardSavedLocalMatch,
                        onStartMatch = {
                            catanViewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.CATAN_MATCH) { launchSingleTop = true }
                        },
                    )
                }

                composable(GuildHallRoutes.CATAN_NEARBY) {
                    CatanNearbyLobbyScreen(
                        uiState = catanUiState,
                        nearbyState = catanNearbyState,
                        onBack = {
                            catanViewModel.stopNearbySession()
                            navController.popBackStack()
                        },
                        onHostTable = catanViewModel::hostNearbyTable,
                        onScanTables = catanViewModel::scanNearbyTables,
                        onConnectTable = catanViewModel::connectToNearbyTable,
                        onStopNearby = catanViewModel::stopNearbySession,
                        onSetPlayerCount = catanViewModel::setPlayerCount,
                        onSetBoardPreset = catanViewModel::setBoardPreset,
                        onSetFriendlyRobber = catanViewModel::setFriendlyRobber,
                        onSetHarborMasterEnabled = catanViewModel::setHarborMasterEnabled,
                        onSetGoldHexesEnabled = catanViewModel::setGoldHexesEnabled,
                        onSetTargetVp = catanViewModel::setTargetVictoryPoints,
                        onSetBotDifficulty = catanViewModel::setBotDifficulty,
                        onSetVoiceEnabled = catanViewModel::setNearbyVoiceChatEnabled,
                        onStartNearbyMatch = {
                            catanViewModel.startNearbyMatchAsHost()
                            navController.navigate(GuildHallRoutes.CATAN_MATCH) { launchSingleTop = true }
                        },
                    )
                }

                composable(GuildHallRoutes.CATAN_MATCH) {
                    val catanRoom = uiState.activeOnlineRoom?.takeIf { it.gameId == GameCatalog.CATAN_ID }
                    val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
                    val matchState = catanUiState.matchState
                    var showCatanChat by remember { mutableStateOf(false) }
                    val isHostOfCatan = when {
                        catanUiState.isOnline -> currentUid.isNotBlank() && catanRoom?.hostUid == currentUid
                        catanUiState.isNearby -> catanNearbyState.role == NearbyRole.HOST
                        else -> true
                    }

                    CatanMatchWorkspaceScreen(
                        uiState = catanUiState,
                        soundEnabled = uiState.soundEnabled,
                        unreadChatCount = uiState.roomChatState.unreadCount,
                        onToggleSound = viewModel::toggleSoundEnabled,
                        onOpenOnlineChat = {
                            if (catanRoom != null && catanUiState.isOnline) {
                                showCatanChat = true
                                viewModel.setRoomChatOpen(true)
                            }
                        },
                        onVertexTapped = catanViewModel::onBoardVertexTapped,
                        onEdgeTapped = catanViewModel::onBoardEdgeTapped,
                        onHexTapped = catanViewModel::onBoardHexTapped,
                        onRollDice = catanViewModel::rollDice,
                        onEndTurn = catanViewModel::endTurn,
                        onSelectBuildTool = catanViewModel::selectBuildTool,
                        onBuyDevCard = catanViewModel::buyDevCard,
                        onOpenTradeDrawer = { catanViewModel.openTradeDrawer() },
                        onHarborTapped = catanViewModel::openMaritimeTradeForHarbor,
                        onConfirmBoardPin = catanViewModel::confirmPendingBoardPin,
                        onCancelBoardPin = catanViewModel::cancelPendingBoardPin,
                        onUndoSetup = catanViewModel::undoSetupSettlement,
                        onClaimGoldResources = catanViewModel::claimGoldResources,
                        onOpenCounterTrade = catanViewModel::openCounterTrade,
                        onTogglePipHeatmap = catanViewModel::togglePipHeatmap,
                        onSetShowTacticalStats = catanViewModel::setShowTacticalStatsSheet,
                        onCloseTradeDrawer = catanViewModel::closeTradeDrawer,
                        onSelectTradeTab = catanViewModel::setTradeTab,
                        onSelectTradeTarget = catanViewModel::setTradeTarget,
                        onAdjustOffering = catanViewModel::adjustTradeOffering,
                        onAdjustRequesting = catanViewModel::adjustTradeRequesting,
                        onSubmitPlayerTrade = catanViewModel::submitPlayerTradeOffer,
                        onSelectMaritimeGive = catanViewModel::setMaritimeGive,
                        onSelectMaritimeReceive = catanViewModel::setMaritimeReceive,
                        onExecuteMaritimeTrade = catanViewModel::executeMaritimeTrade,
                        onRespondTrade = catanViewModel::respondToTrade,
                        onFinalizeTrade = catanViewModel::finalizeTradeWith,
                        onCancelTrade = catanViewModel::cancelActiveTrade,
                        onSetShowDevCards = catanViewModel::setShowDevCardsSheet,
                        onPlayKnight = catanViewModel::playKnight,
                        onPlayRoadBuilding = catanViewModel::playRoadBuilding,
                        onOpenDevPrompt = catanViewModel::openDevCardPrompt,
                        onPlayYearOfPlenty = catanViewModel::playYearOfPlenty,
                        onPlayMonopoly = catanViewModel::playMonopoly,
                        onDismissDevReveal = catanViewModel::dismissDevRevealDialog,
                        onConfirmDiscard = catanViewModel::submitDiscard,
                        onStealVictim = catanViewModel::stealFromPlayer,
                        onDismissHandoff = catanViewModel::dismissHandoff,
                        onSetShowLogs = catanViewModel::setShowLogsDialog,
                        onSetShowRules = catanViewModel::setShowRulesDialog,
                        onSetShowBuildCosts = catanViewModel::setShowBuildCostsDialog,
                        onClearError = catanViewModel::clearError,
                        onPlayAgain = {
                            catanViewModel.startPassAndPlayMatch()
                        },
                        onLeaveTable = {
                            catanViewModel.leaveMatch()
                            viewModel.clearOnlineRecoveryPointer()
                            val room = uiState.activeOnlineRoom
                            if (room?.gameId == GameCatalog.CATAN_ID) {
                                if (room.status == "IN_PROGRESS") {
                                    viewModel.detachActiveOnlineRoomToBackground()
                                } else {
                                    viewModel.leaveActiveOnlineLobby(terminateIfHost = false)
                                }
                            }
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        isCurrentUserHost = isHostOfCatan,
                        onTerminateHostMatch = {
                            catanViewModel.leaveMatch()
                            viewModel.terminateActiveOnlineRoomAsHost()
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                        onLeaveKeepOpen = if (catanUiState.isOnline) {
                            {
                                catanViewModel.leaveMatch()
                                viewModel.detachActiveOnlineRoomToBackground()
                                navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                            }
                        } else {
                            null
                        },
                    )
                    if (showCatanChat && catanRoom != null) {
                        RoomChatModalSheet(
                            roomCode = catanRoom.roomCode,
                            currentUid = currentUid,
                            chatState = uiState.roomChatState,
                            onSendMessage = viewModel::sendRoomChatMessage,
                            onClearError = viewModel::clearRoomChatError,
                            onDismiss = {
                                showCatanChat = false
                                viewModel.setRoomChatOpen(false)
                            },
                        )
                    }
                    if (matchState?.phase == CatanPhase.GAME_OVER && uiState.pendingEndGameAwards.isNotEmpty()) {
                        EndGameAchievementPopupDialog(
                            awards = uiState.pendingEndGameAwards,
                            onDismiss = viewModel::dismissEndGameAwards,
                        )
                    }
                }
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
                onAnswerIncoming = viewModel::answerIncomingDirectCall,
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
