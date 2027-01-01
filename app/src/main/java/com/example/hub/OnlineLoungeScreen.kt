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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.DisposableEffect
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
import com.example.core.multiplayer.model.OnlineUiState
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.games.chinatown.ui.screens.SeatRowCard
import com.example.games.chinatown.viewmodel.FriendsUiSnapshot
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskMatchOptions
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTroopLimitMode
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.components.RiskMatchOptionsPanel
import com.example.games.risk.ui.components.RiskOptionsTagMode
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.ui.PowerGridStrings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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
    riskSetupStyle: RiskSetupStyle = RiskSetupStyle.AUTO_DEAL,
    onSelectRiskSetupStyle: (RiskSetupStyle) -> Unit = {},
    riskRevisedStaticSetup: Boolean = false,
    onSelectRiskRevisedStaticSetup: (Boolean) -> Unit = {},
    riskTroopLimitMode: RiskTroopLimitMode = RiskTroopLimitMode.UNLIMITED,
    onSelectRiskTroopLimitMode: (RiskTroopLimitMode) -> Unit = {},
    riskBotDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    onSelectRiskBotDifficulty: (RiskBotDifficulty) -> Unit = {},
    onUpdateOnlineRiskOptions: (RiskMatchOptions) -> Unit = {},
    marsCorporateEra: Boolean = true,
    marsDraftEnabled: Boolean = true,
    marsPreludeEnabled: Boolean = false,
    marsBonusExpansionsEnabled: Boolean = false,
    shelemDeckVariant: com.example.games.shelem.model.ShelemDeckVariant = com.example.games.shelem.model.ShelemDeckVariant.CLASSIC,
    onSelectShelemDeckVariant: (com.example.games.shelem.model.ShelemDeckVariant) -> Unit = {},
    shelemTargetScore: Int = com.example.games.shelem.model.ShelemRules.DEFAULT_TARGET_SCORE,
    onSelectShelemTargetScore: (Int) -> Unit = {},
    shelemDoubleNegativeEnabled: Boolean = true,
    onSetShelemDoubleNegative: (Boolean) -> Unit = {},
    shelemFivePlayerPartnerEnabled: Boolean = true,
    onSetShelemFivePlayerPartner: (Boolean) -> Unit = {},
    shelemFreezeRuleEnabled: Boolean = false,
    onSetShelemFreezeRule: (Boolean) -> Unit = {},
    shelemScoreSpreadWinEnabled: Boolean = false,
    onSetShelemScoreSpreadWin: (Boolean) -> Unit = {},
    shelemContractOnlyScoringEnabled: Boolean = false,
    onSetShelemContractOnlyScoring: (Boolean) -> Unit = {},
    shelemTableTheme: com.example.games.shelem.ui.theme.ShelemTableTheme = com.example.games.shelem.ui.theme.ShelemTableTheme.PERSIAN_EMERALD,
    onSelectShelemTableTheme: (com.example.games.shelem.ui.theme.ShelemTableTheme) -> Unit = {},
    hokmTargetScore: Int = com.example.games.hokm.model.HokmRules.DEFAULT_TARGET_SCORE,
    onSelectHokmTargetScore: (Int) -> Unit = {},
    hokmAllowBaamPush: Boolean = true,
    onSetHokmAllowBaamPush: (Boolean) -> Unit = {},
    hokmAllowNoTrumpModes: Boolean = false,
    onSetHokmAllowNoTrumpModes: (Boolean) -> Unit = {},
    heartsTargetScore: Int = com.example.games.hearts.model.HeartsRules.DEFAULT_TARGET_SCORE,
    onSelectHeartsTargetScore: (Int) -> Unit = {},
    heartsJackOfDiamondsBonus: Boolean = false,
    onSetHeartsJackOfDiamondsBonus: (Boolean) -> Unit = {},
    haftKhabisMatchMode: com.example.games.haftkhabis.model.HaftKhabisMatchMode = com.example.games.haftkhabis.model.HaftKhabisMatchMode.SINGLE_ROUND,
    onSelectHaftKhabisMatchMode: (com.example.games.haftkhabis.model.HaftKhabisMatchMode) -> Unit = {},
    onUpdatePowerGridOnlineOptions: (Map<String, Any>) -> Unit = {},
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    DisposableEffect(Unit) {
        val auth = runCatching { Firebase.auth }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        runCatching { auth?.addAuthStateListener(listener) }
        onDispose {
            runCatching { auth?.removeAuthStateListener(listener) }
        }
    }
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
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.signOutLabel, tint = MaterialTheme.colorScheme.primary)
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
                        .padding(16.dp),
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
                            riskSetupStyle = riskSetupStyle,
                            onSelectRiskSetupStyle = onSelectRiskSetupStyle,
                            riskRevisedStaticSetup = riskRevisedStaticSetup,
                            onSelectRiskRevisedStaticSetup = onSelectRiskRevisedStaticSetup,
                            riskTroopLimitMode = riskTroopLimitMode,
                            onSelectRiskTroopLimitMode = onSelectRiskTroopLimitMode,
                            riskBotDifficulty = riskBotDifficulty,
                            onSelectRiskBotDifficulty = onSelectRiskBotDifficulty,
                            onUpdateOnlineRiskOptions = onUpdateOnlineRiskOptions,
                            shelemDeckVariant = shelemDeckVariant,
                            onSelectShelemDeckVariant = onSelectShelemDeckVariant,
                            shelemTargetScore = shelemTargetScore,
                            onSelectShelemTargetScore = onSelectShelemTargetScore,
                            shelemDoubleNegativeEnabled = shelemDoubleNegativeEnabled,
                            onSetShelemDoubleNegative = onSetShelemDoubleNegative,
                            shelemFivePlayerPartnerEnabled = shelemFivePlayerPartnerEnabled,
                            onSetShelemFivePlayerPartner = onSetShelemFivePlayerPartner,
                            shelemFreezeRuleEnabled = shelemFreezeRuleEnabled,
                            onSetShelemFreezeRule = onSetShelemFreezeRule,
                            shelemScoreSpreadWinEnabled = shelemScoreSpreadWinEnabled,
                            onSetShelemScoreSpreadWin = onSetShelemScoreSpreadWin,
                            shelemContractOnlyScoringEnabled = shelemContractOnlyScoringEnabled,
                            onSetShelemContractOnlyScoring = onSetShelemContractOnlyScoring,
                            shelemTableTheme = shelemTableTheme,
                            onSelectShelemTableTheme = onSelectShelemTableTheme,
                            hokmTargetScore = hokmTargetScore,
                            onSelectHokmTargetScore = onSelectHokmTargetScore,
                            hokmAllowBaamPush = hokmAllowBaamPush,
                            onSetHokmAllowBaamPush = onSetHokmAllowBaamPush,
                            hokmAllowNoTrumpModes = hokmAllowNoTrumpModes,
                            onSetHokmAllowNoTrumpModes = onSetHokmAllowNoTrumpModes,
                            heartsTargetScore = heartsTargetScore,
                            onSelectHeartsTargetScore = onSelectHeartsTargetScore,
                            heartsJackOfDiamondsBonus = heartsJackOfDiamondsBonus,
                            onSetHeartsJackOfDiamondsBonus = onSetHeartsJackOfDiamondsBonus,
                            haftKhabisMatchMode = haftKhabisMatchMode,
                            onSelectHaftKhabisMatchMode = onSelectHaftKhabisMatchMode,
                            onUpdatePowerGridOnlineOptions = onUpdatePowerGridOnlineOptions,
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
                                                com.example.core.ui.AsyncDrawableImage(
                                                    resId = gameDesc.iconRes,
                                                    contentDescription = gameDesc.title(strings.isPersian),
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(10.dp)),
                                                    targetWidthDp = 44.dp,
                                                    targetHeightDp = 44.dp,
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
                                                            text = "${String.format(strings.rankOfFormat, strings.digits(rec.rank), strings.digits(rec.playerCount))} · ${strings.winnerLabel}: ${rec.winnerName}",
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
                                                            text = strings.matchHistorySubtext(rec.gameId, rec.completedBusinesses),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = strings.matchHistoryScoreHeadline(rec.gameId, rec.completedBusinesses, rec.finalCash),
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
            initialRiskSetupStyle = riskSetupStyle,
            initialRiskRevisedStaticSetup = riskRevisedStaticSetup,
            initialRiskTroopLimitMode = riskTroopLimitMode,
            initialRiskBotDifficulty = riskBotDifficulty,
            initialMarsCorporateEra = marsCorporateEra,
            initialMarsDraftEnabled = marsDraftEnabled,
            initialMarsPreludeEnabled = marsPreludeEnabled,
            initialMarsBonusExpansionsEnabled = marsBonusExpansionsEnabled,
            isSubmitting = uiState.isOnlineBusy,
            onConfirm = { request ->
                showAdvanceCreateDialog = false
                if (request.gameId == GameCatalog.RISK_ID) {
                    onSelectRiskVictoryMode(request.riskVictoryMode)
                    onSelectRiskSetupStyle(request.riskSetupStyle)
                    onSelectRiskRevisedStaticSetup(request.riskRevisedStaticSetup)
                    onSelectRiskTroopLimitMode(request.riskTroopLimitMode)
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
    riskSetupStyle: RiskSetupStyle,
    onSelectRiskSetupStyle: (RiskSetupStyle) -> Unit,
    riskRevisedStaticSetup: Boolean,
    onSelectRiskRevisedStaticSetup: (Boolean) -> Unit,
    riskTroopLimitMode: RiskTroopLimitMode,
    onSelectRiskTroopLimitMode: (RiskTroopLimitMode) -> Unit,
    riskBotDifficulty: RiskBotDifficulty,
    onSelectRiskBotDifficulty: (RiskBotDifficulty) -> Unit,
    onUpdateOnlineRiskOptions: (RiskMatchOptions) -> Unit,
    shelemDeckVariant: com.example.games.shelem.model.ShelemDeckVariant,
    onSelectShelemDeckVariant: (com.example.games.shelem.model.ShelemDeckVariant) -> Unit,
    shelemTargetScore: Int,
    onSelectShelemTargetScore: (Int) -> Unit,
    shelemDoubleNegativeEnabled: Boolean,
    onSetShelemDoubleNegative: (Boolean) -> Unit,
    shelemFivePlayerPartnerEnabled: Boolean,
    onSetShelemFivePlayerPartner: (Boolean) -> Unit,
    shelemFreezeRuleEnabled: Boolean,
    onSetShelemFreezeRule: (Boolean) -> Unit,
    shelemScoreSpreadWinEnabled: Boolean,
    onSetShelemScoreSpreadWin: (Boolean) -> Unit,
    shelemContractOnlyScoringEnabled: Boolean,
    onSetShelemContractOnlyScoring: (Boolean) -> Unit,
    shelemTableTheme: com.example.games.shelem.ui.theme.ShelemTableTheme,
    onSelectShelemTableTheme: (com.example.games.shelem.ui.theme.ShelemTableTheme) -> Unit,
    hokmTargetScore: Int,
    onSelectHokmTargetScore: (Int) -> Unit,
    hokmAllowBaamPush: Boolean,
    onSetHokmAllowBaamPush: (Boolean) -> Unit,
    hokmAllowNoTrumpModes: Boolean,
    onSetHokmAllowNoTrumpModes: (Boolean) -> Unit,
    heartsTargetScore: Int,
    onSelectHeartsTargetScore: (Int) -> Unit,
    heartsJackOfDiamondsBonus: Boolean,
    onSetHeartsJackOfDiamondsBonus: (Boolean) -> Unit,
    haftKhabisMatchMode: com.example.games.haftkhabis.model.HaftKhabisMatchMode,
    onSelectHaftKhabisMatchMode: (com.example.games.haftkhabis.model.HaftKhabisMatchMode) -> Unit,
    onUpdatePowerGridOnlineOptions: (Map<String, Any>) -> Unit = {},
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

            if (room.gameId != GameCatalog.RISK_ID) {
                GamePreparationToggleCard(
                    enabled = room.isPreparationEnabled,
                    canEdit = isHost && !isOnlineBusy,
                    isPersian = strings.isPersian,
                    onToggle = onToggleOnlinePreparation,
                    switchTestTag = "online_prep_toggle_switch",
                )
            }

            if (room.gameId == GameCatalog.POWERGRID_ID) {
                val pgStrings = remember(strings.isPersian) { PowerGridStrings(strings.isPersian) }
                val selectedMap = (room.rawBoardState["mapId"] as? String)
                    ?.let { raw ->
                        PowerGridMap.entries.firstOrNull {
                            it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
                        }
                    }
                    ?: PowerGridMap.GERMANY
                val selectedModuleNames = (room.rawBoardState["modules"] as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toSet()
                    .orEmpty()
                val selectedModules = PowerGridModule.entries.filter { it.name in selectedModuleNames }.toSet()
                val selectedFabled = room.rawBoardState["fabledCardId"] as? String
                val editable = isHost && !isOnlineBusy
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_powergrid_options_panel"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) "تنظیمات شبکه برق" else "Power Grid Setup",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (strings.isPersian) {
                                "نقشه ${pgStrings.map(selectedMap)} · ۲ تا ۶ مهندس · تنظیمات هنگام شروع میزبان اعمال می‌شوند"
                            } else {
                                "${pgStrings.map(selectedMap)} board · 2–6 engineers · options apply when the host launches"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(PowerGridMap.GERMANY, PowerGridMap.USA).forEach { boardMap ->
                                FilterChip(
                                    selected = selectedMap == boardMap,
                                    enabled = editable,
                                    onClick = {
                                        onUpdatePowerGridOnlineOptions(
                                            buildMap<String, Any> {
                                                put("mapId", boardMap.id)
                                                put("modules", selectedModules.map { it.name })
                                                if (selectedFabled != null) put("fabledCardId", selectedFabled)
                                            },
                                        )
                                    },
                                    label = { Text(pgStrings.map(boardMap), fontSize = 10.sp, maxLines = 1) },
                                    modifier = Modifier.testTag("online_powergrid_map_${boardMap.id}"),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PowerGridModule.entries.forEach { module ->
                                val selected = module in selectedModules
                                FilterChip(
                                    selected = selected,
                                    enabled = editable,
                                    onClick = {
                                        val next = if (selected) selectedModules - module else selectedModules + module
                                        val nextFabled = when {
                                            PowerGridModule.FABLED !in next -> null
                                            selectedFabled != null -> selectedFabled
                                            else -> PowerGridPlantCatalog.fabledCards.firstOrNull()?.id
                                        }
                                        onUpdatePowerGridOnlineOptions(
                                            buildMap<String, Any> {
                                                put("mapId", selectedMap.id)
                                                put("modules", next.map { it.name })
                                                if (nextFabled != null) put("fabledCardId", nextFabled)
                                            },
                                        )
                                    },
                                    label = { Text(pgStrings.module(module), fontSize = 10.sp, maxLines = 1) },
                                    modifier = Modifier.testTag("online_powergrid_module_${module.id}"),
                                )
                            }
                        }
                        if (PowerGridModule.FABLED in selectedModules) {
                            val cards = PowerGridPlantCatalog.fabledCards
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                cards.forEach { card ->
                                    FilterChip(
                                        selected = card.id == selectedFabled,
                                        enabled = editable,
                                        onClick = {
                                            onUpdatePowerGridOnlineOptions(
                                                mapOf(
                                                    "mapId" to selectedMap.id,
                                                    "modules" to selectedModules.map { it.name },
                                                    "fabledCardId" to card.id,
                                                ),
                                            )
                                        },
                                        label = { Text(pgStrings.fabledCard(card), fontSize = 10.sp, maxLines = 1) },
                                        modifier = Modifier.testTag("online_powergrid_fabled_${card.id}"),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Real-Time Room Chat Panel inside Waiting Room
            InlineRoomChatPanel(
                roomCode = room.roomCode,
                currentUid = currentUid,
                chatState = roomChatState,
                onSendMessage = onSendRoomChat,
                onSetChatVisible = onSetRoomChatOpen,
                onClearError = onClearRoomChatError,
            )

            if (room.gameId == GameCatalog.RISK_ID) {
                val riskStrings = remember(strings.isPersian) { RiskStringBundle(strings.isPersian) }
                val effectiveRiskOptions = remember(
                    room.rawBoardState,
                    room.isPreparationEnabled,
                    riskVictoryMode,
                    riskSetupStyle,
                    riskRevisedStaticSetup,
                    riskTroopLimitMode,
                    riskBotDifficulty,
                ) {
                    if (room.hasExplicitRiskOptions()) {
                        room.riskMatchOptions().copy(preparationStageEnabled = room.isPreparationEnabled).normalized()
                    } else {
                        RiskMatchOptions(
                            victoryMode = riskVictoryMode,
                            setupStyle = riskSetupStyle,
                            revisedStaticSetup = riskRevisedStaticSetup,
                            troopLimitMode = riskTroopLimitMode,
                            botDifficulty = riskBotDifficulty,
                            preparationStageEnabled = room.isPreparationEnabled,
                        ).normalized()
                    }
                }
                RiskMatchOptionsPanel(
                    options = effectiveRiskOptions,
                    playerCount = room.roster.size.coerceAtLeast(2),
                    strings = riskStrings,
                    isHostEditable = isHost && !isOnlineBusy,
                    onOptionsChanged = { updated ->
                        if (updated.preparationStageEnabled != room.isPreparationEnabled) {
                            onToggleOnlinePreparation(updated.preparationStageEnabled)
                        } else {
                            onSelectRiskVictoryMode(updated.victoryMode)
                            onSelectRiskSetupStyle(updated.setupStyle)
                            onSelectRiskRevisedStaticSetup(updated.revisedStaticSetup)
                            onSelectRiskTroopLimitMode(updated.troopLimitMode)
                            onSelectRiskBotDifficulty(updated.botDifficulty)
                            onUpdateOnlineRiskOptions(updated)
                        }
                    },
                    showPreparationToggle = true,
                    prepSwitchTestTag = "online_prep_toggle_switch",
                    tagMode = RiskOptionsTagMode.ONLINE_LOUNGE,
                )
            }

            if (room.gameId == GameCatalog.SHELEM_ID && isHost) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_shelem_options_panel"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) "تنظیمات میز شلم" else "Shelem Table Rules",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            com.example.games.shelem.model.ShelemDeckVariant.entries.forEach { variant ->
                                val selected = shelemDeckVariant == variant
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectShelemDeckVariant(variant)
                                    },
                                    label = {
                                        Text(
                                            text = if (variant == com.example.games.shelem.model.ShelemDeckVariant.CLASSIC) {
                                                if (strings.isPersian) "کلاسیک" else "Classic"
                                            } else {
                                                if (strings.isPersian) "جوکردار" else "Jokers+"
                                            },
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            com.example.games.shelem.model.ShelemRules.DEFAULT.recommendedTargetScores.forEach { preset ->
                                FilterChip(
                                    selected = shelemTargetScore == preset,
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectShelemTargetScore(preset)
                                    },
                                    label = { Text(strings.digits(preset)) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (strings.isPersian) "منفی دوبرابر (یاسا)" else "Double-Negative (Yassa)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Switch(
                                checked = shelemDoubleNegativeEnabled,
                                onCheckedChange = onSetShelemDoubleNegative,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (strings.isPersian) "انتخاب شریک در ۵نفره" else "5-Player Partner Call",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Switch(
                                checked = shelemFivePlayerPartnerEnabled,
                                onCheckedChange = onSetShelemFivePlayerPartner,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (strings.isPersian) "قانون فریز (هدف − ۲۰۰)" else "Freezing Rule (Goal − 200)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Switch(
                                checked = shelemFreezeRuleEnabled,
                                onCheckedChange = onSetShelemFreezeRule,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (strings.isPersian) "پایان با اختلاف امتیاز (> هدف)" else "Score-Spread Early Win (> Goal)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Switch(
                                checked = shelemScoreSpreadWinEnabled,
                                onCheckedChange = onSetShelemScoreSpreadWin,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (strings.isPersian) "امتیاز فقط به اندازه تعهد" else "Contract-Only Scoring",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Switch(
                                checked = shelemContractOnlyScoringEnabled,
                                onCheckedChange = onSetShelemContractOnlyScoring,
                            )
                        }
                        Text(
                            text = if (strings.isPersian) "رنگ ماهوت میز (برای همه بازیکنان)" else "Table Felt Color (All Players)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            com.example.games.shelem.ui.theme.ShelemTableTheme.entries.forEach { theme ->
                                val chosen = theme == shelemTableTheme
                                Surface(
                                    onClick = { onSelectShelemTableTheme(theme) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = theme.feltMid,
                                    border = BorderStroke(
                                        width = if (chosen) 2.dp else 1.dp,
                                        color = if (chosen) BurnishedGold else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("online_shelem_felt_${theme.storageKey}"),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = theme.title(strings.isPersian),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (chosen) FontWeight.Black else FontWeight.SemiBold,
                                                fontSize = 10.sp,
                                            ),
                                            color = com.example.core.theme.ShelemPalette.CardIvoryTop,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (room.gameId == GameCatalog.HOKM_ID && isHost) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_hokm_options_panel"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) "تنظیمات میز حُکم (۴ نفره)" else "Hokm Table Rules (4P · 2v2)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            com.example.games.hokm.model.HokmRules.TARGET_SCORE_CHOICES.forEach { preset ->
                                FilterChip(
                                    selected = hokmTargetScore == preset,
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectHokmTargetScore(preset)
                                    },
                                    label = {
                                        Text(
                                            if (strings.isPersian) "هدف ${strings.digits(preset)}" else "Goal $preset",
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("online_hokm_goal_$preset"),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (strings.isPersian) "ادامه برای بام ۱۳–۰ در ۷–۰" else "7–0 Baam Push (13–0 Sweep)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Switch(
                                checked = hokmAllowBaamPush,
                                onCheckedChange = onSetHokmAllowBaamPush,
                                modifier = Modifier.testTag("online_hokm_baam_switch"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (strings.isPersian) "سرس و نرس (بدون حکم)" else "Saras & Naras (No-Trump)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Switch(
                                checked = hokmAllowNoTrumpModes,
                                onCheckedChange = onSetHokmAllowNoTrumpModes,
                                modifier = Modifier.testTag("online_hokm_notrump_switch"),
                            )
                        }
                    }
                }
            }

            if (room.gameId == GameCatalog.HEARTS_ID && isHost) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_hearts_options_panel"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) "تنظیمات میز هارتس (۲ تا ۵ نفر)" else "Hearts Table Rules (2–5P)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            com.example.games.hearts.model.HeartsRules.TARGET_SCORE_CHOICES.forEach { preset ->
                                FilterChip(
                                    selected = heartsTargetScore == preset,
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectHeartsTargetScore(preset)
                                    },
                                    label = {
                                        Text(
                                            if (strings.isPersian) "سقف ${strings.digits(preset)}" else "Goal $preset",
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("online_hearts_goal_$preset"),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (strings.isPersian) "سرباز خشت (J♦ = ۱۰− امتیاز)" else "Jack of Diamonds Bonus (J♦ = -10)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Switch(
                                checked = heartsJackOfDiamondsBonus,
                                onCheckedChange = onSetHeartsJackOfDiamondsBonus,
                                modifier = Modifier.testTag("online_hearts_jack_switch"),
                            )
                        }
                    }
                }
            }

            if (room.gameId == GameCatalog.HAFT_KHABIS_ID && isHost) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_haft_khabis_options_panel"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) "تنظیمات میز هفت خبیث (۲ تا ۵ نفر)" else "Haft Khabis Table Rules (2–5P)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            com.example.games.haftkhabis.model.HaftKhabisMatchMode.entries.forEach { mode ->
                                val label = when (mode) {
                                    com.example.games.haftkhabis.model.HaftKhabisMatchMode.SINGLE_ROUND ->
                                        if (strings.isPersian) "تک‌دست" else "Single"
                                    com.example.games.haftkhabis.model.HaftKhabisMatchMode.POINTS_100 ->
                                        if (strings.isPersian) "تا ۱۰۰" else "To 100"
                                    com.example.games.haftkhabis.model.HaftKhabisMatchMode.POINTS_200 ->
                                        if (strings.isPersian) "تا ۲۰۰" else "To 200"
                                }
                                FilterChip(
                                    selected = haftKhabisMatchMode == mode,
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectHaftKhabisMatchMode(mode)
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("online_haft_khabis_mode_${mode.name.lowercase()}"),
                                )
                            }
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
                        GameCatalog.DEAD_OF_WINTER_ID -> if (strings.isPersian) "آغاز بقای کلونی" else "Launch Colony Survival"
                        GameCatalog.SHELEM_ID -> if (strings.isPersian) "پخش دست اول شلم" else "Deal First Shelem Hand"
                        GameCatalog.HOKM_ID -> if (strings.isPersian) "قرعه تک و شروع حُکم" else "Draw Ace & Start Hokm"
                        GameCatalog.HEARTS_ID -> if (strings.isPersian) "پخش دست اول هارتس" else "Deal First Hearts Hand"
                        GameCatalog.HAFT_KHABIS_ID -> if (strings.isPersian) "پخش دست هفت خبیث" else "Deal Haft Khabis Hand"
                        GameCatalog.MONOPOLY_ID -> if (strings.isPersian) "آغاز مونوپولی آتلانتیک سیتی" else "Launch Atlantic City Board"
                        GameCatalog.CATAN_ID -> if (strings.isPersian) "آغاز فتح جزیره کاتان" else "Launch Catan Island"
                        GameCatalog.WINGSPAN_ID -> if (strings.isPersian) "آغاز سفر وینگ‌اسپن" else "Launch Wingspan Expedition"
                        GameCatalog.POWERGRID_ID -> if (strings.isPersian) "آغاز شبکه برق" else "Launch Power Grid"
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
            com.example.core.ui.AsyncDrawableImage(
                resId = game.iconRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(14.dp)
                    .clip(RoundedCornerShape(3.dp)),
                targetWidthDp = 14.dp,
                targetHeightDp = 14.dp,
            )
            Text(
                text = game.title(strings.isPersian),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
