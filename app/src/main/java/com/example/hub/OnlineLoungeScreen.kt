package com.example.hub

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cloud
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.firebase.GoogleAuthHelper
import com.example.core.multiplayer.firebase.OnlineRoomSummary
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
import com.example.games.chinatown.ui.screens.SeatRowCard
import com.example.games.chinatown.viewmodel.OnlineUiState
import com.example.games.chinatown.viewmodel.SessionUiState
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
    onSignedIn: () -> Unit,
    onBeforeSignOut: () -> Unit,
    onCreateRoom: (gameId: String) -> Unit,
    onJoinRoom: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onStartOnlineMatch: () -> Unit,
    onLeaveLobby: () -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authCheckDone by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    var authError by remember { mutableStateOf<String?>(null) }
    var joinCodeInput by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCreateGameId by remember(initialGameId) {
        mutableStateOf(
            initialGameId?.takeIf { it in GameCatalog.registeredGameIds } ?: GameCatalog.defaultGame().gameId
        )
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

    Scaffold(
        containerColor = RicePaperBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(strings.onlineLoungeTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("online_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                    }
                },
                actions = {
                    if (currentUser != null) {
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
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = LacquerRed)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = IvoryCardSurface),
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
                    CircularProgressIndicator(color = LacquerRed)
                }
            } else if (currentUser == null) {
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
                        color = IvoryCardSurface,
                        border = BorderStroke(1.5.dp, BurnishedGold),
                        modifier = Modifier.size(84.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = LacquerRed, modifier = Modifier.size(44.dp))
                        }
                    }
                    Text(strings.signInOnlineTitle, style = MaterialTheme.typography.headlineMedium)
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
                            color = BurnishedGoldContainer,
                            border = BorderStroke(1.dp, BurnishedGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = uiState.bannerMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MahoganyInk,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    // Active Waiting Room Lobby
                    val activeRoom = uiState.activeOnlineRoom
                    if (activeRoom != null && activeRoom.status == "LOBBY") {
                        OnlineWaitingRoomCard(
                            room = activeRoom,
                            currentUid = currentUser?.uid ?: "",
                            onStartOnlineMatch = onStartOnlineMatch,
                            onLeaveLobby = onLeaveLobby,
                        )
                    } else {
                        // Create or Join Room Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = IvoryCardSurface),
                            border = BorderStroke(1.dp, BurnishedGold),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = strings.selectGameForRoomLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.7.sp,
                                    ),
                                    color = LacquerRed,
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    GameCatalog.allGames.forEach { game ->
                                        val selected = game.gameId == selectedCreateGameId
                                        Surface(
                                            onClick = {
                                                haptics.cardTap()
                                                selectedCreateGameId = game.gameId
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) LacquerRed else ParchmentSurface,
                                            border = BorderStroke(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) BurnishedGold else HairlineSepia,
                                            ),
                                            modifier = Modifier.testTag("online_game_pick_${game.gameId}"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Image(
                                                    painter = painterResource(game.iconRes),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(RoundedCornerShape(5.dp)),
                                                )
                                                Text(
                                                    text = game.title(strings.isPersian),
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (selected) IvoryCardSurface else MahoganyInk,
                                                )
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        haptics.cardTap()
                                        onCreateRoom(selectedCreateGameId)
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
                        containerColor = IvoryCardSurface,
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
                                CircularProgressIndicator(color = LacquerRed)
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
                                            colors = CardDefaults.cardColors(containerColor = IvoryCardSurface),
                                            border = BorderStroke(1.dp, HairlineSepia),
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
                                                            color = LacquerRed,
                                                        )
                                                        GameTagPill(gameId = room.gameId)
                                                    }
                                                    Text(
                                                        text = "${room.status} · ${strings.yearBadge(room.year)} · ${strings.digits(room.roster.size)}/5 ${strings.playersUnit}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                Text(
                                                    text = strings.openCaps,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = ImperialJade,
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
                                CircularProgressIndicator(color = LacquerRed)
                            }
                            is OnlineUiState.Error -> Text(
                                text = historyState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            is OnlineUiState.Success -> {
                                if (historyState.data.isEmpty()) {
                                    Text(
                                        text = strings.noHistoryYet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    historyState.data.forEach { rec ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = IvoryCardSurface),
                                            border = BorderStroke(1.dp, HairlineSepia),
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
                                                    color = ImperialJade,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            OnlineUiState.Idle -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineWaitingRoomCard(
    room: OnlineRoomSummary,
    currentUid: String,
    onStartOnlineMatch: () -> Unit,
    onLeaveLobby: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val gameDesc = GameCatalog.gameById(room.gameId) ?: GameCatalog.defaultGame()
    val isHost = room.hostUid == currentUid

    Card(
        colors = CardDefaults.cardColors(containerColor = IvoryCardSurface),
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
                Column {
                    Text(
                        text = strings.roomInviteCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = room.roomCode,
                        style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 4.sp),
                        color = LacquerRed,
                    )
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

            if (isHost) {
                Button(
                    onClick = onStartOnlineMatch,
                    enabled = room.roster.size >= gameDesc.minPlayers,
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_online_match_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (room.roster.size >= gameDesc.minPlayers) {
                            "${strings.dealYear1Label} (${strings.digits(room.roster.size)} ${strings.playersUnit})"
                        } else {
                            "${strings.waitingMorePlayers} (${strings.digits(room.roster.size)}/${strings.digits(gameDesc.minPlayers)})"
                        }
                    )
                }
            } else {
                Text(
                    text = strings.waitingHostStart,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ImperialJade,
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
        color = ParchmentSurface,
        border = BorderStroke(1.dp, HairlineSepia),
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
                color = MahoganyInk,
            )
        }
    }
}
