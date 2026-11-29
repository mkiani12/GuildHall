package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.audio.LocalSoundManager
import com.example.core.i18n.AppLanguage
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.registry.GameCatalog
import com.example.core.registry.GuildPlayMode
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.ui.screens.InteractiveTutorialScreen
import com.example.games.chinatown.ui.screens.MatchWorkspaceScreen
import com.example.games.chinatown.ui.screens.NearbyLocalLobbyScreen
import com.example.games.chinatown.ui.screens.PassAndPlayLobbyScreen
import com.example.games.chinatown.viewmodel.GameSessionViewModel
import com.example.hub.GameLauncherScreen
import com.example.hub.GuildHallHomeScreen
import com.example.hub.OnlineLoungeScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.Locale

object GuildHallRoutes {
    const val HOME_HUB = "guildhall_home"
    const val GAME_LAUNCHER_PATTERN = "game_launcher/{gameId}"
    const val ONLINE_LOUNGE_PATTERN = "online_lounge?gameId={gameId}"
    const val CHINATOWN_TUTORIAL = "chinatown_tutorial"
    const val CHINATOWN_PASS_AND_PLAY = "chinatown_pass_and_play"
    const val CHINATOWN_NEARBY = "chinatown_nearby"
    const val CHINATOWN_MATCH = "chinatown_match"

    fun gameLauncher(gameId: String): String = "game_launcher/$gameId"
    fun onlineLounge(gameId: String? = null): String =
        if (gameId.isNullOrBlank()) "online_lounge" else "online_lounge?gameId=$gameId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            GuildHallApp()
        }
    }
}

@Composable
fun GuildHallApp(
    viewModel: GameSessionViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val nearbyState by viewModel.nearbyState.collectAsStateWithLifecycle()

    val configuration = LocalConfiguration.current
    val systemLang = configuration.locales[0]?.language ?: Locale.getDefault().language
    val isPersian = when (uiState.appLanguage) {
        AppLanguage.PERSIAN -> true
        AppLanguage.ENGLISH -> false
        AppLanguage.SYSTEM -> systemLang.equals("fa", ignoreCase = true)
    }

    // Automatically transition into the active Match Workspace whenever a Nearby or Online host starts the game
    LaunchedEffect(uiState.gameState?.sessionId) {
        if (uiState.gameState != null &&
            navController.currentDestination?.route != GuildHallRoutes.CHINATOWN_MATCH
        ) {
            navController.navigate(GuildHallRoutes.CHINATOWN_MATCH) {
                launchSingleTop = true
            }
        }
    }

    val canReplaceWithBot = when (uiState.gameState?.modeEnum()) {
        GameMode.PASS_AND_PLAY -> true
        GameMode.NEARBY_LOCAL -> nearbyState.role == NearbyRole.HOST
        GameMode.ONLINE -> {
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            uid != null && uiState.activeOnlineRoom?.hostUid == uid
        }
        null -> false
    }

    CompositionLocalProvider(LocalSoundManager provides viewModel.soundManager) {
        GuildHallTheme(isPersian = isPersian) {
            NavHost(
                navController = navController,
                startDestination = GuildHallRoutes.HOME_HUB,
            ) {
                composable(GuildHallRoutes.HOME_HUB) {
                    GuildHallHomeScreen(
                        displayName = uiState.localDisplayName,
                        avatarId = uiState.localAvatarId,
                        appLanguage = uiState.appLanguage,
                        soundEnabled = uiState.soundEnabled,
                        achievementState = uiState.achievementState,
                        dailyMissionsState = uiState.dailyMissionsState,
                        onToggleSound = viewModel::toggleSoundEnabled,
                        onSelectLanguage = viewModel::setAppLanguage,
                        onSaveProfile = viewModel::updateProfile,
                        onClaimMission = viewModel::claimDailyMission,
                        onClaimDailyChest = viewModel::claimDailyChestBonus,
                        onShuffleMissions = viewModel::rerollDailyMissions,
                        onRefreshMissions = viewModel::refreshDailyMissionsIfNewDay,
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
                    )
                }

                composable(
                    route = GuildHallRoutes.GAME_LAUNCHER_PATTERN,
                    arguments = listOf(navArgument("gameId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    val gameId = backStackEntry.arguments?.getString("gameId")
                    val game = GameCatalog.gameById(gameId) ?: GameCatalog.defaultGame()
                    GameLauncherScreen(
                        game = game,
                        displayName = uiState.localDisplayName,
                        avatarId = uiState.localAvatarId,
                        achievementState = uiState.achievementState,
                        onSaveProfile = viewModel::updateProfile,
                        onSelectPlayMode = { mode ->
                            when (game.gameId) {
                                GameCatalog.CHINATOWN_ID -> when (mode) {
                                    GuildPlayMode.NEARBY_LOCAL -> navController.navigate(GuildHallRoutes.CHINATOWN_NEARBY)
                                    GuildPlayMode.PASS_AND_PLAY -> navController.navigate(GuildHallRoutes.CHINATOWN_PASS_AND_PLAY)
                                    GuildPlayMode.ONLINE -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                                }
                                else -> navController.navigate(GuildHallRoutes.onlineLounge(game.gameId))
                            }
                        },
                        onOpenTutorial = {
                            if (game.gameId == GameCatalog.CHINATOWN_ID) {
                                navController.navigate(GuildHallRoutes.CHINATOWN_TUTORIAL) {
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
                        }
                    ),
                ) { backStackEntry ->
                    val initialGameId = backStackEntry.arguments?.getString("gameId")
                    OnlineLoungeScreen(
                        uiState = uiState,
                        initialGameId = initialGameId,
                        onSignedIn = {
                            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                            if (uid != null) viewModel.startOnlineObserversForSignedInUser(uid)
                        },
                        onBeforeSignOut = viewModel::stopOnlineObservers,
                        onCreateRoom = { chosenGameId -> viewModel.createOnlineRoom(gameId = chosenGameId) },
                        onJoinRoom = { code -> viewModel.joinOnlineRoom(code) },
                        onOpenRoom = viewModel::openOnlineRoom,
                        onStartOnlineMatch = viewModel::startOnlineMatchAsHost,
                        onLeaveLobby = viewModel::leaveActiveOnlineLobby,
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
                            viewModel.startPassAndPlayMatch()
                            navController.navigate(GuildHallRoutes.CHINATOWN_MATCH) {
                                launchSingleTop = true
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(GuildHallRoutes.CHINATOWN_NEARBY) {
                    NearbyLocalLobbyScreen(
                        displayName = uiState.localDisplayName,
                        nearbyState = nearbyState,
                        roster = uiState.nearbyRoster,
                        onStartHosting = viewModel::startNearbyHost,
                        onStartScanning = viewModel::startNearbyScan,
                        onConnectToTable = viewModel::connectToNearbyTable,
                        onStartMatchAsHost = viewModel::startNearbyMatchAsHost,
                        onStopAndBack = {
                            viewModel.stopNearbySession()
                            navController.popBackStack()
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
                        onAdvanceIncome = viewModel::advanceFromIncome,
                        onRevealPrivacyCurtain = viewModel::revealPrivacyCurtain,
                        onSwitchPassAndPlayPlayer = { pid -> viewModel.switchPassAndPlayViewingPlayer(pid) },
                        onReplacePlayerWithBot = viewModel::replacePlayerWithBot,
                        onDismissEndGameAwards = viewModel::dismissEndGameAwards,
                        onReplayEndGameAwards = viewModel::replayEndGameAwards,
                        onClearBanner = viewModel::clearBanner,
                        onRematchPassAndPlay = viewModel::startPassAndPlayMatch,
                        onExitToHub = {
                            viewModel.exitMatchToHub()
                            navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
                        },
                    )
                }
            }
        }
    }
}
