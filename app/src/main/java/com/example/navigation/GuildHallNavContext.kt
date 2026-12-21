package com.example.navigation

import androidx.compose.runtime.State
import androidx.navigation.NavHostController
import com.example.GuildHallRoutes
import com.example.games.chinatown.viewmodel.GameSessionViewModel
import com.example.games.chinatown.viewmodel.SessionUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Shared navigation and platform-session context passed to per-game NavGraph modules.
 *
 * All reactive values are held as Compose [State] references so destination lambdas
 * always read live snapshots without capturing stale closures inside `NavHost`.
 */
class GuildHallNavContext(
    val navController: NavHostController,
    val viewModel: GameSessionViewModel,
    val uiState: State<SessionUiState>,
    val isPersian: State<Boolean>,
    val friendUids: State<Set<String>>,
    val pendingFriendUids: State<Set<String>>,
    val resumeSavedLocalMatchAndOpen: (String) -> Unit,
) {
    fun navigateSingleTop(route: String) {
        navController.navigate(route) { launchSingleTop = true }
    }

    fun popBack() {
        navController.popBackStack()
    }

    fun popToHub() {
        navController.popBackStack(GuildHallRoutes.HOME_HUB, inclusive = false)
    }

    fun currentFirebaseUid(): String =
        runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()

    fun currentFirebaseUidOrNull(): String? =
        runCatching { Firebase.auth.currentUser?.uid }.getOrNull()

    /**
     * Canonical leave-table flow for all games: invokes the game's cleanup callback,
     * clears any online recovery pointer, detaches an in-progress online room to the
     * background (or leaves a waiting lobby), and returns cleanly to the GuildHall Hub.
     */
    fun exitGameToHub(gameId: String, onLeaveGame: () -> Unit) {
        onLeaveGame()
        viewModel.clearOnlineRecoveryPointer()
        val room = uiState.value.activeOnlineRoom
        if (room?.gameId == gameId) {
            if (room.status == "IN_PROGRESS") {
                viewModel.detachActiveOnlineRoomToBackground()
            } else {
                viewModel.leaveActiveOnlineLobby(terminateIfHost = false)
            }
        }
        popToHub()
    }

    /**
     * Canonical host termination flow: cleans up the game session, terminates the
     * active online room for all participants, and returns to the GuildHall Hub.
     */
    fun terminateHostGameToHub(onLeaveGame: () -> Unit) {
        onLeaveGame()
        viewModel.terminateActiveOnlineRoomAsHost()
        popToHub()
    }

    /**
     * Canonical leave-but-keep-room-open flow for online matches: cleans up the local
     * workspace, detaches the online room to the background so the host/player can
     * return later, and pops back to the GuildHall Hub.
     */
    fun leaveGameKeepOpenToHub(onLeaveGame: () -> Unit) {
        onLeaveGame()
        viewModel.detachActiveOnlineRoomToBackground()
        popToHub()
    }
}
