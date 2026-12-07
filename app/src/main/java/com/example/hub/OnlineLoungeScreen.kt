package com.example.hub

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.example.core.preparation.GamePreparationOverlay
import com.example.core.preparation.GamePreparationToggleCard
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.credentials.CredentialManager
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.firebase.GoogleAuthHelper
import com.example.core.multiplayer.firebase.OnlineRoomInvitePlanner
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.registry.GameCatalog
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemRules
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.core.theme.RicePaperBackground
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.games.chinatown.ui.screens.SeatRowCard
import com.example.games.chinatown.viewmodel.FriendsUiSnapshot
import com.example.games.chinatown.viewmodel.OnlineUiState
import com.example.games.chinatown.viewmodel.RoomChatUiState
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskVictoryMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Global & game-tagged GuildHall Online Lounge.
 * Gated behind Google Sign-In via Jetpack CredentialManager.
 * Every created room and archived match carries a `gameId` badge from [GameCatalog].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineLoungeScreen(
    uiState: SessionUiState,
    initialGameId: String? = null,
    initialRoomCode: String? = null,
    onSignedIn: () -> Unit,
    onBeforeSignOut: suspend () -> Unit,
    onCreateRoom: (gameId: String) -> Unit,
    onCreateRoomWithRequest: ((RoomCreationRequest) -> Unit)? = null,
    onJoinRoom: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onStartOnlineMatch: () -> Unit,
    onEnterActiveMatch: (() -> Unit)? = null,
    onLeaveLobby: () -> Unit,
    onTerminateLobby: () -> Unit = onLeaveLobby,
    onToggleOnlineVoiceChat: (Boolean) -> Unit = {},
    onToggleOnlinePreparation: (Boolean) -> Unit = {},
    onRollOnlinePrepDie: (String) -> Unit = {},
    onPickOnlinePrepColor: (String, Int) -> Unit = { _, _ -> },
    onLaunchOnlinePreparedMatch: () -> Unit = {},
    onCancelOnlinePreparation: () -> Unit = {},
    onInviteFriendToActiveRoom: (friendUid: String, friendName: String) -> Unit = { _, _ -> },
    onSendRoomChat: (String) -> Unit = {},
    onSetRoomChatOpen: (Boolean) -> Unit = {},
    onClearRoomChatError: () -> Unit = {},
    riskVictoryMode: RiskVictoryMode = RiskVictoryMode.WORLD_DOMINATION,
    onSelectRiskVictoryMode: (RiskVictoryMode) -> Unit = {},
    riskBotDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    onSelectRiskBotDifficulty: (RiskBotDifficulty) -> Unit = {},
    marsCorporateEra: Boolean = true,
    marsDraftEnabled: Boolean = true,
    shelemDeckVariant: ShelemDeckVariant = ShelemDeckVariant.CLASSIC,
    onSelectShelemDeckVariant: (ShelemDeckVariant) -> Unit = {},
    shelemTargetScore: Int = ShelemRules.DEFAULT_TARGET_SCORE,
    onSelectShelemTargetScore: (Int) -> Unit = {},
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    val effectiveUid = currentUser?.uid ?: uiState.signedInUid?.takeIf { uiState.isGoogleSignedIn }
    var authCheckDone by remember { mutableStateOf(effectiveUid != null) }
    var authError by remember { mutableStateOf<String?>(null) }
    var joinCodeInput by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var autoOpenedCode by remember(initialRoomCode) { mutableStateOf<String?>(null) }
    var showAdvanceCreateDialog by remember { mutableStateOf(false) }
    var showHostLobbyExitDialog by remember { mutableStateOf(false) }
    var navigateBackAfterHostExit by remember { mutableStateOf(false) }

    val isHostingOpenLobby = uiState.activeOnlineRoom != null &&
        uiState.activeOnlineRoom.status == "LOBBY" &&
        uiState.activeOnlineRoom.hostUid == effectiveUid

    BackHandler(enabled = isHostingOpenLobby) {
        navigateBackAfterHostExit = true
        showHostLobbyExitDialog = true
    }

    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                authCheckDone = true
                onSignedIn()
            },
            onUnauthenticated = {
                currentUser = null
                authCheckDone = true
            },
        )
    }

    // Directly open the invited or resumed room lobby without requiring an extra tap
    LaunchedEffect(initialRoomCode, effectiveUid, authCheckDone) {
        if (
            OnlineRoomInvitePlanner.shouldAutoOpenInitialRoom(
                initialRoomCode = initialRoomCode,
                currentUid = effectiveUid,
                authCheckDone = authCheckDone,
                activeRoomCode = uiState.activeOnlineRoomCode,
                loadedRoomCode = uiState.activeOnlineRoom?.roomCode,
                alreadyTriggeredCode = autoOpenedCode,
            )
        ) {
            val code = initialRoomCode?.trim()?.uppercase() ?: return@LaunchedEffect
            autoOpenedCode = code
            onOpenRoom(code)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(strings.onlineLoungeTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isHostingOpenLobby) {
                                navigateBackAfterHostExit = true
                                showHostLobbyExitDialog = true
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("online_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                    }
                },
                actions = {
                    if (effectiveUid != null) {
                        IconButton(
                            onClick = {
                                GoogleAuthHelper.signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onBeforeSignOut = onBeforeSignOut,
                                    onSignOutComplete = { currentUser = null },
                                )
                            },
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (!authCheckDone) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (effectiveUid == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Spacer(Modifier.height(24.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, BurnishedGold),
                        modifier = Modifier.size(84.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                        }
                    }
                    Text(strings.signInOnlineTitle, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        text = strings.onlineLoungeSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    if (authError != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = authError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            authError = null
                            GoogleAuthHelper.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                                    onSignedIn()
                                },
                                onAuthError = { msg -> authError = msg },
                                onAuthCancelled = { /* user dismissed dialog cleanly */ },
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        Icon(Icons.Default.Cloud, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(strings.signInWithGoogle, style = MaterialTheme.typography.titleSmall)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "${strings.signedInAs} ${currentUser?.displayName ?: currentUser?.email ?: uiState.localDisplayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (uiState.bannerMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(1.dp, BurnishedGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = uiState.bannerMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    // Active Waiting Room Lobby
                    val activeRoom = uiState.activeOnlineRoom
                    val targetInviteCode = initialRoomCode?.trim()?.uppercase()?.takeIf { it.length == 6 }
                    if (activeRoom != null && activeRoom.status == "LOBBY") {
                        OnlineWaitingRoomCard(
                            room = activeRoom,
                            currentUid = effectiveUid,
                            isOnlineBusy = uiState.isOnlineBusy,
                            friendsState = uiState.friendsState,
                            roomChatState = uiState.roomChatState,
                            onlineVoiceChatEnabled = uiState.onlineVoiceChatEnabled,
                            onToggleOnlineVoiceChat = onToggleOnlineVoiceChat,
                            onToggleOnlinePreparation = onToggleOnlinePreparation,
                            riskVictoryMode = riskVictoryMode,
                            onSelectRiskVictoryMode = onSelectRiskVictoryMode,
                            riskBotDifficulty = riskBotDifficulty,
                            onSelectRiskBotDifficulty = onSelectRiskBotDifficulty,
                            shelemDeckVariant = shelemDeckVariant,
                            onSelectShelemDeckVariant = onSelectShelemDeckVariant,
                            shelemTargetScore = shelemTargetScore,
                            onSelectShelemTargetScore = onSelectShelemTargetScore,
                            onInviteFriend = onInviteFriendToActiveRoom,
                            onSendRoomChat = onSendRoomChat,
                            onSetRoomChatOpen = onSetRoomChatOpen,
                            onClearRoomChatError = onClearRoomChatError,
                            onStartOnlineMatch = onStartOnlineMatch,
                            onLeaveLobby = {
                                if (isHostingOpenLobby) {
                                    navigateBackAfterHostExit = false
                                    showHostLobbyExitDialog = true
                                } else {
                                    onLeaveLobby()
                                }
                            },
                        )
                    } else if (activeRoom != null && activeRoom.status == "IN_PROGRESS") {
                        val activeGameDesc = GameCatalog.gameById(activeRoom.gameId) ?: GameCatalog.defaultGame()
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, BurnishedGold),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("online_entering_match_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = LacquerRed,
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 3.dp,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = String.format(
                                                strings.enteringMatchTitleFormat,
                                                activeGameDesc.title(strings.isPersian),
                                            ),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = String.format(strings.enteringMatchSubtitleFormat, activeRoom.roomCode),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (onEnterActiveMatch != null) {
                                    Button(
                                        onClick = {
                                            haptics.cardTap()
                                            onEnterActiveMatch()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("enter_active_match_button"),
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.enterMatchNowButton, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else if (
                        targetInviteCode != null &&
                        activeRoom?.roomCode != targetInviteCode &&
                        (uiState.isOnlineBusy || uiState.activeOnlineRoomCode == targetInviteCode)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, BurnishedGold),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("online_entering_lobby_card"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = LacquerRed,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 3.dp,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (strings.isPersian) "در حال ورود به لابی $targetInviteCode..." else "Entering Room $targetInviteCode...",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (strings.isPersian) "همگام‌سازی بازیکنان و صدای اتاق" else "Syncing room roster and live lobby state",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        // Create or Join Room Card (game type is selected in Advance Dialog BEFORE room creation)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BurnishedGold),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = strings.onlineLoungeSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                Button(
                                    onClick = {
                                        haptics.cardTap()
                                        showAdvanceCreateDialog = true
                                    },
                                    enabled = !uiState.isOnlineBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("create_online_room_button"),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.createPrivateRoom)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = joinCodeInput,
                                        onValueChange = { joinCodeInput = it.uppercase().take(6) },
                                        label = { Text(strings.sixCharRoomCode) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("join_room_code_input"),
                                    )
                                    Button(
                                        onClick = {
                                            haptics.cardTap()
                                            onJoinRoom(joinCodeInput)
                                        },
                                        enabled = joinCodeInput.length == 6 && !uiState.isOnlineBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(54.dp)
                                            .testTag("join_room_button"),
                                    ) {
                                        Text(strings.joinButton)
                                    }
                                }
                            }
                        }
                    }

                    // Tabs: My Rooms / Career Ledger
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(strings.tabMyRooms) },
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text(strings.tabCareerLedger) },
                        )
                    }

                    if (selectedTab == 0) {
                        when (val roomsState = uiState.onlineRoomsState) {
                            is OnlineUiState.Loading -> Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                            is OnlineUiState.Error -> Text(
                                text = roomsState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            is OnlineUiState.Success -> {
                                if (roomsState.data.isEmpty()) {
                                    Text(
                                        text = strings.noActiveRooms,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    roomsState.data.forEach { room ->
                                        val gameDesc = GameCatalog.gameById(room.gameId) ?: GameCatalog.defaultGame()
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenRoom(room.roomCode) },
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Image(
                                                    painter = painterResource(gameDesc.iconRes),
                                                    contentDescription = gameDesc.title(strings.isPersian),
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(10.dp)),
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Text(
                                                            text = room.roomCode,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        )
                                                        GameTagPill(gameId = room.gameId)
                                                    }
                                                    Text(
                                                        text = "${room.status} · ${strings.yearBadge(room.year)} · ${strings.digits(room.roster.size)}/${strings.digits(gameDesc.maxPlayers)} ${strings.playersUnit}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                Text(
                                                    text = strings.openCaps,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            OnlineUiState.Idle -> Unit
                        }
                    } else {
                        when (val historyState = uiState.matchHistoryState) {
                            is OnlineUiState.Loading -> Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                            is OnlineUiState.Error -> {
                                if (uiState.localMatchHistory.isNotEmpty()) {
                                    Text(
                                        text = strings.offlineSavedBadge,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    uiState.localMatchHistory.forEach { rec ->
                                        LocalMatchHistoryRow(record = rec)
                                    }
                                } else {
                                    Text(
                                        text = historyState.message,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            is OnlineUiState.Success -> {
                                if (historyState.data.isEmpty() && uiState.localMatchHistory.isEmpty()) {
                                    Text(
                                        text = strings.noHistoryYet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else if (historyState.data.isEmpty()) {
                                    uiState.localMatchHistory.forEach { rec ->
                                        LocalMatchHistoryRow(record = rec)
                                    }
                                } else {
                                    historyState.data.forEach { rec ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            shape = RoundedCornerShape(14.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Text(
                                                            text = "#${strings.digits(rec.rank)} of ${strings.digits(rec.playerCount)} · ${strings.winnerLabel}: ${rec.winnerName}",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                        )
                                                    }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        GameTagPill(gameId = rec.gameId)
                                                        Text(
                                                            text = "${strings.digits(rec.completedBusinesses)} ${strings.completedShopsUnit}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = strings.formatUsd(rec.finalCash),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            OnlineUiState.Idle -> {
                                if (uiState.localMatchHistory.isNotEmpty()) {
                                    uiState.localMatchHistory.forEach { rec ->
                                        LocalMatchHistoryRow(record = rec)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdvanceCreateDialog) {
        val dialogFriends = remember(uiState.friendsState, effectiveUid) {
            extractInvitableFriends(
                friendsState = uiState.friendsState,
                myUid = effectiveUid.orEmpty(),
            )
        }
        AdvanceCreateRoomDialog(
            friends = dialogFriends,
            initialGameId = initialGameId,
            initialRiskVictoryMode = riskVictoryMode,
            initialRiskBotDifficulty = riskBotDifficulty,
            initialMarsCorporateEra = marsCorporateEra,
            initialMarsDraftEnabled = marsDraftEnabled,
            isSubmitting = uiState.isOnlineBusy,
            onConfirm = { request ->
                showAdvanceCreateDialog = false
                if (request.gameId == GameCatalog.RISK_ID) {
                    onSelectRiskVictoryMode(request.riskVictoryMode)
                    onSelectRiskBotDifficulty(request.riskBotDifficulty)
                }
                if (onCreateRoomWithRequest != null) {
                    onCreateRoomWithRequest(request)
                } else {
                    onCreateRoom(request.gameId)
                }
            },
            onDismiss = { showAdvanceCreateDialog = false },
        )
    }

    if (showHostLobbyExitDialog) {
        HostLeaveOrTerminateDialog(
            isPersian = strings.isPersian,
            isOnline = true,
            isLobby = true,
            onTerminateGame = {
                showHostLobbyExitDialog = false
                onTerminateLobby()
                if (navigateBackAfterHostExit) {
                    navigateBackAfterHostExit = false
                    onBack()
                }
            },
            onLeaveKeepOpen = {
                showHostLobbyExitDialog = false
                onLeaveLobby()
                if (navigateBackAfterHostExit) {
                    navigateBackAfterHostExit = false
                    onBack()
                }
            },
            onStay = {
                showHostLobbyExitDialog = false
                navigateBackAfterHostExit = false
            },
        )
    }

    val activeOnlineRoom = uiState.activeOnlineRoom
    val activeOnlinePrep = if (activeOnlineRoom?.status == "LOBBY") {
        activeOnlineRoom.decodedPreparationState()
    } else null
    if (activeOnlineRoom != null && activeOnlinePrep != null) {
        GamePreparationOverlay(
            state = activeOnlinePrep,
            localSeatId = effectiveUid,
            isPassAndPlay = false,
            isHostOrLocal = activeOnlineRoom.hostUid == effectiveUid,
            isPersian = strings.isPersian,
            isBusy = uiState.isOnlineBusy,
            onRollDie = onRollOnlinePrepDie,
            onRollAllRemaining = null,
            onPickColor = onPickOnlinePrepColor,
            onLaunchMatch = onLaunchOnlinePreparedMatch,
            onCancel = onCancelOnlinePreparation,
        )
    }
}

@Composable
private fun OnlineWaitingRoomCard(
    room: OnlineRoomSummary,
    currentUid: String,
    isOnlineBusy: Boolean = false,
    friendsState: FriendsUiSnapshot,
    roomChatState: RoomChatUiState,
    onlineVoiceChatEnabled: Boolean,
    onToggleOnlineVoiceChat: (Boolean) -> Unit,
    onToggleOnlinePreparation: (Boolean) -> Unit = {},
    riskVictoryMode: RiskVictoryMode,
    onSelectRiskVictoryMode: (RiskVictoryMode) -> Unit,
    riskBotDifficulty: RiskBotDifficulty,
    onSelectRiskBotDifficulty: (RiskBotDifficulty) -> Unit,
    shelemDeckVariant: ShelemDeckVariant = ShelemDeckVariant.CLASSIC,
    onSelectShelemDeckVariant: (ShelemDeckVariant) -> Unit = {},
    shelemTargetScore: Int = ShelemRules.DEFAULT_TARGET_SCORE,
    onSelectShelemTargetScore: (Int) -> Unit = {},
    onInviteFriend: (friendUid: String, friendName: String) -> Unit,
    onSendRoomChat: (String) -> Unit,
    onSetRoomChatOpen: (Boolean) -> Unit,
    onClearRoomChatError: () -> Unit,
    onStartOnlineMatch: () -> Unit,
    onLeaveLobby: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val gameDesc = GameCatalog.gameById(room.gameId) ?: GameCatalog.defaultGame()
    val isHost = room.hostUid == currentUid

    val invitableFriends = remember(friendsState, room.memberUids, currentUid) {
        extractInvitableFriends(
            friendsState = friendsState,
            myUid = currentUid,
            excludeUids = room.memberUids.toSet(),
        )
    }
    val alreadyInvitedUids = remember(friendsState.roomInvites, room.roomCode, currentUid) {
        friendsState.roomInvites
            .filter {
                it.status == "PENDING" &&
                    it.senderUid == currentUid &&
                    it.roomCode.trim().uppercase() == room.roomCode.trim().uppercase()
            }
            .map { it.recipientUid }
            .toSet()
    }

    val clipboardManager = LocalClipboardManager.current
    var codeCopied by remember(room.roomCode) { mutableStateOf(false) }
    LaunchedEffect(codeCopied) {
        if (codeCopied) {
            delay(2_000L)
            codeCopied = false
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, BurnishedGold),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.roomInviteCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = room.roomCode,
                            style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 4.sp),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                clipboardManager.setText(AnnotatedString(room.roomCode))
                                codeCopied = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (codeCopied) ImperialJade.copy(alpha = 0.16f) else MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(
                                1.dp,
                                if (codeCopied) ImperialJade else BurnishedGold.copy(alpha = 0.8f),
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("online_copy_room_code_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (codeCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = if (strings.isPersian) "کپی کد اتاق" else "Copy room code",
                                    tint = if (codeCopied) ImperialJade else MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = when {
                                        codeCopied && strings.isPersian -> "کپی شد"
                                        codeCopied -> "Copied"
                                        strings.isPersian -> "کپی"
                                        else -> "Copy"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (codeCopied) ImperialJade else MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }
                }
                GameTagPill(gameId = room.gameId)
            }

            Text(
                text = strings.shareCodeHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            room.roster.forEach { seat ->
                SeatRowCard(seat = seat)
            }

            // Direct Friend Invite Strip inside Waiting Room
            if (invitableFriends.isNotEmpty() && room.roster.size < gameDesc.maxPlayers) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.inviteFriendsFromLobbyHeader,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            invitableFriends.forEach { friend ->
                                val isAlreadyInvited = friend.uid in alreadyInvitedUids
                                val chipEnabled = !isOnlineBusy && !isAlreadyInvited
                                Surface(
                                    onClick = {
                                        if (!chipEnabled) return@Surface
                                        haptics.cardTap()
                                        onInviteFriend(friend.uid, friend.displayName)
                                    },
                                    enabled = chipEnabled,
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isAlreadyInvited -> ImperialJade.copy(alpha = 0.7f)
                                            friend.isOnline -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                                            else -> MaterialTheme.colorScheme.outline
                                        },
                                    ),
                                    modifier = Modifier.testTag("lobby_invite_friend_${friend.uid}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box {
                                            PixelAvatarMedallion(
                                                avatarId = friend.avatarId,
                                                ringColor = if (friend.isOnline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                                size = 30.dp,
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(if (friend.isOnline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline)
                                                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                            )
                                        }
                                        Text(
                                            text = if (isAlreadyInvited) {
                                                "${friend.displayName} (${strings.invitedBadgeLabel})"
                                            } else {
                                                friend.displayName
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (chipEnabled) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                        Icon(
                                            imageVector = if (isAlreadyInvited) Icons.Default.Check else Icons.AutoMirrored.Filled.Send,
                                            contentDescription = strings.inviteToRoomButton,
                                            tint = if (isAlreadyInvited) ImperialJade else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Online Walkie-Talkie Voice Chat Toggle inside Waiting Room
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (onlineVoiceChatEnabled) ImperialJade.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (onlineVoiceChatEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = null,
                        tint = if (onlineVoiceChatEnabled) ImperialJade else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isPersian) "بی‌سیم صوتی آنلاین" else "Online Walkie-Talkie Voice",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (strings.isPersian) {
                                "گفتگوی صوتی و تماس خصوصی با بازیکنان اتاق"
                            } else {
                                "Push-to-talk & private calls across online lobby & match"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = onlineVoiceChatEnabled,
                        onCheckedChange = {
                            haptics.cardTap()
                            onToggleOnlineVoiceChat(it)
                        },
                        modifier = Modifier.testTag("online_voice_chat_toggle"),
                    )
                }
            }

            GamePreparationToggleCard(
                enabled = room.isPreparationEnabled,
                canEdit = isHost && !isOnlineBusy,
                isPersian = strings.isPersian,
                onToggle = onToggleOnlinePreparation,
                switchTestTag = "online_prep_toggle_switch",
            )

            // Real-Time Room Chat Panel inside Waiting Room
            InlineRoomChatPanel(
                roomCode = room.roomCode,
                currentUid = currentUid,
                chatState = roomChatState,
                onSendMessage = onSendRoomChat,
                onSetChatVisible = onSetRoomChatOpen,
                onClearError = onClearRoomChatError,
            )

            if (isHost && room.gameId == GameCatalog.RISK_ID) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) "حالت بازی ریسک" else "Risk Game Mode",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            RiskVictoryMode.entries.forEach { mode ->
                                val selected = mode == riskVictoryMode
                                val label = when (mode) {
                                    RiskVictoryMode.WORLD_DOMINATION -> if (strings.isPersian) "فتح جهان" else "Classic"
                                    RiskVictoryMode.SECRET_MISSIONS -> if (strings.isPersian) "مأموریت" else "Missions"
                                    RiskVictoryMode.REVISED_COMMAND_ROOM -> if (strings.isPersian) "ویرایش ۲۰۰۸" else "Revised 2008"
                                }
                                val accent = when (mode) {
                                    RiskVictoryMode.WORLD_DOMINATION -> LacquerRed
                                    RiskVictoryMode.SECRET_MISSIONS -> ImperialJade
                                    RiskVictoryMode.REVISED_COMMAND_ROOM -> BurnishedGold
                                }
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectRiskVictoryMode(mode)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) accent else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) BurnishedGold else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("risk_online_victory_mode_${mode.name}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = if (strings.isPersian) "هوش ربات جایگزین (در صورت خروج)" else "Replacement Bot Difficulty",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RiskBotDifficulty.entries.forEach { diff ->
                                val selected = diff == riskBotDifficulty
                                val accent = when (diff) {
                                    RiskBotDifficulty.EASY -> ImperialJade
                                    RiskBotDifficulty.MEDIUM -> BurnishedGold
                                    RiskBotDifficulty.HARD -> LacquerRed
                                }
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectRiskBotDifficulty(diff)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) accent else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) BurnishedGold else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("risk_online_bot_difficulty_${diff.name}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    ) {
                                        Text(
                                            text = diff.title(strings.isPersian),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isHost && room.gameId == GameCatalog.SHELEM_ID) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) "قواعد میز شلم" else "Shelem Table Rules",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                ShelemDeckVariant.CLASSIC to if (strings.isPersian) "کلاسیک" else "Classic",
                                ShelemDeckVariant.JOKERS to if (strings.isPersian) "با جوکر" else "Jokers",
                            ).forEach { (variant, label) ->
                                val selected = variant == shelemDeckVariant
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectShelemDeckVariant(variant)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) BurnishedGold else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) BurnishedGold else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = if (strings.isPersian) "امتیاز هدف" else "Target score",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(330, 660, 1165).forEach { score ->
                                val selected = score == shelemTargetScore
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectShelemTargetScore(score)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) BurnishedGold else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) BurnishedGold else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    ) {
                                        Text(
                                            text = if (strings.isPersian) strings.digits(score) else score.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                        if (shelemDeckVariant == ShelemDeckVariant.JOKERS) {
                            Text(
                                text = if (strings.isPersian) {
                                    "جوکر سیاه ۱۵، جوکر قرمز ۲۰ و بارکد ۲۵ در میز پنج‌نفره."
                                } else {
                                    "Black joker 15, red joker 20; the five-player Barcode is 25."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (isHost) {
                Button(
                    onClick = onStartOnlineMatch,
                    enabled = room.roster.size >= gameDesc.minPlayers && !isOnlineBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_online_match_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    val startLabel = when (room.gameId) {
                        GameCatalog.RISK_ID -> if (strings.isPersian) "آغاز نبرد جهانی" else "Launch Global Conquest"
                        GameCatalog.MARS_ID -> if (strings.isPersian) "آغاز زمینی‌سازی مریخ" else "Launch Terraforming Mars"
                        GameCatalog.SHELEM_ID -> if (strings.isPersian) "پخش دست اول شلم" else "Deal the First Shelem Hand"
                        else -> strings.dealYear1Label
                    }
                    Text(
                        text = if (room.roster.size >= gameDesc.minPlayers) {
                            "$startLabel (${strings.digits(room.roster.size)} ${strings.playersUnit})"
                        } else {
                            "${strings.waitingMorePlayers} (${strings.digits(room.roster.size)}/${strings.digits(gameDesc.minPlayers)})"
                        }
                    )
                }
            } else {
                Text(
                    text = strings.waitingHostStart,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            OutlinedButton(
                onClick = onLeaveLobby,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (isHost) strings.closeLobby else strings.leaveLobby)
            }
        }
    }
}

@Composable
private fun GameTagPill(gameId: String) {
    val strings = LocalAppStrings.current
    val game = GameCatalog.gameById(gameId) ?: GameCatalog.defaultGame()
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Image(
                painter = painterResource(game.iconRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(14.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
            Text(
                text = game.title(strings.isPersian),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
