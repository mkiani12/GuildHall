package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.core.multiplayer.firebase.OnlineRoomInvitePlanner
import com.example.core.multiplayer.firebase.OnlineRoomOperationGate
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.firebase.PostInviteJoinDestination
import com.example.core.multiplayer.firebase.RoomInviteRecord
import com.example.core.registry.GameCatalog
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.viewmodel.FriendsUiSnapshot
import com.example.games.chinatown.viewmodel.OnlineUiState
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskVictoryMode
import com.example.hub.AdvanceCreateRoomDialog
import com.example.hub.HomeIncomingRoomInvitesBanner
import com.example.hub.InvitableFriendOption
import com.example.hub.OnlineLoungeScreen
import com.example.hub.RoomCreationRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Regression & UX suite for online room creation, room invite deduplication, direct invite joining,
 * and the Advance Game-Type Dialog requirement before creating rooms or sending invites.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnlineRoomInviteFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `observer restart planner avoids wiping active room on remount for same user`() {
        assertFalse(
            OnlineRoomInvitePlanner.shouldRestartOnlineObservers(
                observedUid = "uid_host",
                targetUid = "uid_host",
                isAlreadySignedIn = true,
                isRoomsJobActive = true,
                forceRestart = false,
            )
        )
        assertTrue(
            OnlineRoomInvitePlanner.shouldRestartOnlineObservers(
                observedUid = "uid_host",
                targetUid = "uid_other",
                isAlreadySignedIn = true,
                isRoomsJobActive = true,
                forceRestart = false,
            )
        )
        assertTrue(
            OnlineRoomInvitePlanner.shouldRestartOnlineObservers(
                observedUid = "uid_host",
                targetUid = "uid_host",
                isAlreadySignedIn = true,
                isRoomsJobActive = false,
                forceRestart = false,
            )
        )
        assertTrue(
            OnlineRoomInvitePlanner.shouldRestartOnlineObservers(
                observedUid = "uid_host",
                targetUid = "uid_host",
                isAlreadySignedIn = true,
                isRoomsJobActive = true,
                forceRestart = true,
            )
        )
    }

    @Test
    fun `operation gate blocks concurrent duplicate room creation, joins, match starts, and invites`() {
        val gate = OnlineRoomOperationGate()

        assertTrue(gate.tryBeginRoomCreate())
        assertFalse(gate.tryBeginRoomCreate())
        gate.endRoomCreate()
        assertTrue(gate.tryBeginRoomCreate())
        gate.endRoomCreate()

        assertTrue(gate.tryBeginRoomJoin())
        assertFalse(gate.tryBeginRoomJoin())
        gate.endRoomJoin()
        assertTrue(gate.tryBeginRoomJoin())
        gate.endRoomJoin()

        assertTrue(gate.tryBeginMatchStart())
        assertFalse(gate.tryBeginMatchStart())
        gate.endMatchStart()

        assertTrue(gate.tryBeginInvite("abc123", "friend_1"))
        assertFalse(gate.tryBeginInvite("ABC123", "friend_1"))
        assertTrue(gate.tryBeginInvite("ABC123", "friend_2"))
        gate.endInvite("abc123", "friend_1")
        assertTrue(gate.tryBeginInvite("ABC123", "friend_1"))
    }

    @Test
    fun `sanitizeInviteRecipients strips duplicates, host, existing members, and enforces game seat limit`() {
        val candidates = listOf(
            "host_1" to "Host",
            "f2" to "AlreadyInRoom",
            "f1" to "Friend One",
            "f1" to "Duplicate Friend One",
            "f3" to "Friend Three",
            "f4" to "Friend Four",
            "f5" to "Friend Five",
            "f6" to "Friend Six",
            "f7" to "Friend Seven",
        )

        val chinatownList = OnlineRoomInvitePlanner.sanitizeInviteRecipients(
            gameId = GameCatalog.CHINATOWN_ID,
            hostUid = "host_1",
            recipients = candidates,
            existingMemberUids = listOf("f2"),
        )
        // Chinatown max 5 players -> host + up to 4 invitees
        assertEquals(listOf("f1", "f3", "f4", "f5"), chinatownList.map { it.first })

        val riskList = OnlineRoomInvitePlanner.sanitizeInviteRecipients(
            gameId = GameCatalog.RISK_ID,
            hostUid = "host_1",
            recipients = candidates,
            existingMemberUids = emptyList(),
        )
        // Risk max 6 players -> host + up to 5 invitees
        assertEquals(listOf("f2", "f1", "f3", "f4", "f5"), riskList.map { it.first })
    }

    @Test
    fun `pending invite detection, post-join destination, and failed invite auto-dismiss classify cleanly`() {
        val invites = listOf(
            RoomInviteRecord(
                id = "i1",
                senderUid = "host_1",
                recipientUid = "f1",
                roomCode = "ABC123",
                status = "PENDING",
            ),
            RoomInviteRecord(
                id = "i2",
                senderUid = "host_1",
                recipientUid = "f2",
                roomCode = "ABC123",
                status = "ACCEPTED",
            ),
        )
        assertTrue(OnlineRoomInvitePlanner.hasPendingOutgoingInvite(invites, "host_1", "f1", "abc123"))
        assertFalse(OnlineRoomInvitePlanner.hasPendingOutgoingInvite(invites, "host_1", "f2", "ABC123"))
        assertFalse(OnlineRoomInvitePlanner.hasPendingOutgoingInvite(invites, "host_1", "f1", "OTHER9"))

        assertEquals(
            PostInviteJoinDestination.OPEN_LOBBY,
            OnlineRoomInvitePlanner.resolvePostInviteJoinDestination(OnlineRoomSummary(status = "LOBBY"))
        )
        assertEquals(
            PostInviteJoinDestination.ENTER_MATCH,
            OnlineRoomInvitePlanner.resolvePostInviteJoinDestination(OnlineRoomSummary(status = "IN_PROGRESS"))
        )
        assertEquals(
            PostInviteJoinDestination.ROOM_UNAVAILABLE,
            OnlineRoomInvitePlanner.resolvePostInviteJoinDestination(OnlineRoomSummary(status = "FINISHED"))
        )

        assertTrue(OnlineRoomInvitePlanner.shouldAutoDismissFailedInvite(IllegalArgumentException("Room ABC123 was not found.")))
        assertTrue(OnlineRoomInvitePlanner.shouldAutoDismissFailedInvite(IllegalStateException("Room ABC123 has already started.")))
        assertTrue(OnlineRoomInvitePlanner.shouldAutoDismissFailedInvite(IllegalStateException("Room ABC123 has already finished.")))
        assertFalse(OnlineRoomInvitePlanner.shouldAutoDismissFailedInvite(IllegalStateException("Room ABC123 is full (5/5 players).")))

        assertTrue(
            OnlineRoomInvitePlanner.shouldAutoOpenInitialRoom(
                initialRoomCode = "abc123",
                currentUid = "u1",
                authCheckDone = true,
                activeRoomCode = null,
                loadedRoomCode = null,
                alreadyTriggeredCode = null,
            )
        )
        assertFalse(
            OnlineRoomInvitePlanner.shouldAutoOpenInitialRoom(
                initialRoomCode = "ABC123",
                currentUid = "u1",
                authCheckDone = true,
                activeRoomCode = "ABC123",
                loadedRoomCode = "ABC123",
                alreadyTriggeredCode = null,
            )
        )
    }

    @Test
    fun `AdvanceCreateRoomDialog requires explicit game type before enabling confirm and clamps invites per game`() {
        val sampleFriends = (1..5).map { idx ->
            InvitableFriendOption(
                uid = "f$idx",
                displayName = "Commander $idx",
                avatarId = idx,
                isOnline = idx <= 3,
            )
        }
        val emitted = mutableListOf<RoomCreationRequest>()
        var dismissed = false

        composeRule.setContent {
            GuildHallTheme {
                AdvanceCreateRoomDialog(
                    friends = sampleFriends,
                    initialGameId = null,
                    preselectedFriendUids = setOf("f1"),
                    onConfirm = { emitted.add(it) },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("advance_create_room_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("advance_select_game_hint").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_create_and_invite_btn").assertIsNotEnabled()
        assertEquals(0, emitted.size)

        // Pick Risk (supports 5 invitees), select all 5 friends, switch Victory Mode -> Revised 2008
        composeRule.onNodeWithTag("advance_game_option_${GameCatalog.RISK_ID}").performClick()
        composeRule.onNodeWithTag("advance_risk_options_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("advance_risk_mode_${RiskVictoryMode.REVISED_COMMAND_ROOM.name}").performScrollTo().performClick()
        composeRule.onNodeWithTag("advance_risk_bot_${RiskBotDifficulty.HARD.name}").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirm_create_and_invite_btn").assertIsEnabled()

        for (uid in listOf("f2", "f3", "f4", "f5")) {
            composeRule.onNodeWithTag("advance_invite_friend_$uid").performScrollTo().performClick()
        }

        // Switching to Chinatown (max 5 players = host + 4 invitees) automatically clamps 5 invitees down to 4
        composeRule.onNodeWithTag("advance_game_option_${GameCatalog.CHINATOWN_ID}").performScrollTo().performClick()
        composeRule.onNodeWithTag("advance_chinatown_info_card").performScrollTo().assertIsDisplayed()

        // Confirm twice quickly -> single-submit lock guarantees at most 1 room creation request
        composeRule.onNodeWithTag("confirm_create_and_invite_btn").performClick()
        assertEquals(1, emitted.size)
        assertEquals(GameCatalog.CHINATOWN_ID, emitted.single().gameId)
        assertEquals(4, emitted.single().inviteeUidsAndNames.size)
        assertFalse(dismissed)

        composeRule.onNodeWithTag("confirm_create_and_invite_btn").assertIsNotEnabled()
    }

    @Test
    fun `AdvanceCreateRoomDialog cancel emits zero requests and renders Persian RTL Dark Theme cleanly`() {
        val emitted = mutableListOf<RoomCreationRequest>()
        var dismissed = false

        composeRule.setContent {
            GuildHallTheme(isPersian = true, darkTheme = true) {
                AdvanceCreateRoomDialog(
                    friends = listOf(InvitableFriendOption("f1", "آرش", 2, isOnline = true)),
                    initialGameId = GameCatalog.MARS_ID,
                    onConfirm = { emitted.add(it) },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("advance_mars_options_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("advance_room_cancel_btn").performClick()
        assertTrue(dismissed)
        assertEquals(0, emitted.size)
    }

    @Test
    fun `OnlineLoungeScreen opens Advance Dialog before creating a room and shows Lobby or Entering Match cleanly`() {
        var createdGameId: String? = null
        var openedRoomCode: String? = null
        var uiState by mutableStateOf(
            SessionUiState(
                isGoogleSignedIn = true,
                signedInUid = "host_1",
                localDisplayName = "Commander",
                friendsState = FriendsUiSnapshot(
                    friendshipsState = OnlineUiState.Success(emptyList()),
                ),
            )
        )

        composeRule.setContent {
            GuildHallTheme {
                OnlineLoungeScreen(
                    uiState = uiState,
                    onSignedIn = {},
                    onBeforeSignOut = {},
                    onCreateRoom = { createdGameId = it },
                    onJoinRoom = {},
                    onOpenRoom = { openedRoomCode = it },
                    onStartOnlineMatch = {},
                    onLeaveLobby = {},
                    onBack = {},
                )
            }
        }

        composeRule.waitForIdle()
        // Tapping Create Private Room must open the Advance Dialog WITHOUT immediately creating a room
        composeRule.onNodeWithTag("create_online_room_button").performClick()
        assertNull(createdGameId)
        composeRule.onNodeWithTag("advance_create_room_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_create_and_invite_btn").assertIsNotEnabled()

        // Pick Mars -> Confirm -> ONLY NOW does room creation callback run
        composeRule.onNodeWithTag("advance_game_option_${GameCatalog.MARS_ID}")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("confirm_create_and_invite_btn").assertIsEnabled().performClick()
        assertEquals(GameCatalog.MARS_ID, createdGameId)

        // When activeOnlineRoom is LOBBY, Waiting Room Card shows immediately instead of Create Room Card
        uiState = uiState.copy(
            activeOnlineRoomCode = "MARS99",
            activeOnlineRoom = OnlineRoomSummary(
                id = "MARS99",
                gameId = GameCatalog.MARS_ID,
                roomCode = "MARS99",
                hostUid = "host_1",
                memberUids = listOf("host_1", "friend_2"),
                activeMemberUids = listOf("host_1", "friend_2"),
                status = "LOBBY",
                roster = listOf(
                    LobbySeat("host_1", "Commander", 0, ready = true, host = true),
                    LobbySeat("friend_2", "Friend Two", 1, ready = true, host = false),
                ),
            ),
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("MARS99").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("start_online_match_button").performScrollTo().assertIsDisplayed()

        // When activeOnlineRoom transitions to IN_PROGRESS, Entering Match Card displays (never Create Private Room)
        uiState = uiState.copy(
            activeOnlineRoom = uiState.activeOnlineRoom!!.copy(status = "IN_PROGRESS"),
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("online_entering_match_card").assertIsDisplayed()
        composeRule.onNodeWithTag("create_online_room_button").assertDoesNotExist()
        assertNull(openedRoomCode)
    }

    @Test
    fun `HomeIncomingRoomInvitesBanner triggers 1-tap join or decline and honors busy guard`() {
        val acceptedInvites = mutableListOf<String>()
        val declinedInvites = mutableListOf<String>()
        var isBusy by mutableStateOf(false)
        val invite = RoomInviteRecord(
            id = "inv_42",
            senderUid = "host_1",
            senderName = "Admiral",
            recipientUid = "me_1",
            participantUids = listOf("host_1", "me_1"),
            roomCode = "RISK42",
            gameId = GameCatalog.RISK_ID,
            status = "PENDING",
        )

        composeRule.setContent {
            GuildHallTheme {
                HomeIncomingRoomInvitesBanner(
                    invites = listOf(invite),
                    isBusy = isBusy,
                    onAcceptInvite = { acceptedInvites.add(it.id) },
                    onDeclineInvite = { declinedInvites.add(it) },
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_incoming_invites_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("home_accept_invite_inv_42").assertIsEnabled().performClick()
        assertEquals(listOf("inv_42"), acceptedInvites)

        isBusy = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_accept_invite_inv_42").assertIsNotEnabled()
        composeRule.onNodeWithTag("home_decline_invite_inv_42").assertIsNotEnabled()

        isBusy = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_decline_invite_inv_42").assertIsEnabled().performClick()
        assertEquals(listOf("inv_42"), declinedInvites)
    }
}
