package com.example.hub

import com.example.core.theme.HubPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.PhoneEnabled
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.firebase.FirestoreFriendsRepository
import com.example.core.multiplayer.firebase.FriendshipRecord
import com.example.core.multiplayer.firebase.GoogleAuthHelper
import com.example.core.multiplayer.firebase.OnlineRoomInvitePlanner
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.firebase.PlayerProfileRecord
import com.example.core.multiplayer.firebase.RoomInviteRecord
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.registry.GameCatalog
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTroopLimitMode
import com.example.games.risk.model.RiskVictoryMode
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.core.ui.LiveBeaconDot
import com.example.core.multiplayer.model.OnlineUiState
import com.example.games.chinatown.viewmodel.FriendsUiSnapshot
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

/**
 * Friends Hub tab inside GuildHall's Main Hub.
 * Gated behind Google Sign-In (Jetpack Credential Manager) and backed by Cloud Firestore:
 * - Displays user's unique 6-character Guild Code with live online status.
 * - Add friends by Guild Code, accept/decline incoming friend requests, cancel sent requests.
 * - Live online/offline presence indicators sorted online-first.
 * - Direct game room invitations (into active lobby or create a new private room + invite in one tap).
 */
@Composable
fun FriendsHubTabContent(
    displayName: String,
    avatarId: Int,
    friendsState: FriendsUiSnapshot,
    activeOnlineRoom: OnlineRoomSummary?,
    isOnlineBusy: Boolean = false,
    riskVictoryMode: RiskVictoryMode = RiskVictoryMode.WORLD_DOMINATION,
    riskSetupStyle: RiskSetupStyle = RiskSetupStyle.AUTO_DEAL,
    riskRevisedStaticSetup: Boolean = false,
    riskTroopLimitMode: RiskTroopLimitMode = RiskTroopLimitMode.UNLIMITED,
    riskBotDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    marsCorporateEra: Boolean = true,
    marsDraftEnabled: Boolean = true,
    marsPreludeEnabled: Boolean = false,
    marsBonusExpansionsEnabled: Boolean = false,
    unfinishedOnlineRooms: List<OnlineRoomSummary> = emptyList(),
    roomChatUnreadCount: Int = 0,
    onSignedIn: (String) -> Unit,
    onSignOutCleanup: suspend () -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onAcceptFriendRequest: (String) -> Unit,
    onRemoveOrDeclineFriendship: (String) -> Unit,
    onInviteFriendToActiveRoom: (friendUid: String, friendName: String) -> Unit,
    onCreateRoomAndInviteFriend: (friendUid: String, friendName: String, gameId: String) -> Unit = { _, _, _ -> },
    onCreateRoomWithRequest: (RoomCreationRequest) -> Unit = { req ->
        req.inviteeUidsAndNames.firstOrNull()?.let { (uid, name) ->
            onCreateRoomAndInviteFriend(uid, name, req.gameId)
        }
    },
    onAcceptRoomInvite: (RoomInviteRecord) -> Unit,
    onDeclineRoomInvite: (String) -> Unit,
    onOpenActiveRoom: (gameId: String) -> Unit = {},
    onResumeUnfinishedRoom: (OnlineRoomSummary) -> Unit = {},
    onOpenPlayerProfile: (String) -> Unit = {},
    callBannedUids: Set<String> = emptySet(),
    isDialingDirectCall: Boolean = false,
    onCallFriend: (friendUid: String, friendName: String, friendAvatarId: Int) -> Unit = { _, _, _ -> },
    onToggleCallBanFriend: (friendUid: String, friendName: String, friendAvatarId: Int) -> Unit = { _, _, _ -> },
    onOpenCallPrivacy: () -> Unit = {},
    onClearStatusMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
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
    var authCheckDone by remember { mutableStateOf(currentUser != null) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var friendCodeInput by remember { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }
    var showAdvanceCreateDialog by remember { mutableStateOf(false) }
    var advanceDialogPreselectedUids by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingCallBanTarget by remember { mutableStateOf<Triple<String, String, Int>?>(null) } // uid, name, avatar
    var pendingRemoveFriendTarget by remember { mutableStateOf<Pair<String, String>?>(null) } // friendshipId, name

    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                val user = runCatching { Firebase.auth.currentUser }.getOrNull()
                currentUser = user
                authCheckDone = true
                if (user != null) onSignedIn(user.uid)
            },
            onUnauthenticated = {
                currentUser = null
                authCheckDone = true
            },
        )
    }

    val acceptedFriendsSummary = remember(friendsState.friendshipsState, friendsState.friendProfiles, currentUser?.uid) {
        val myUid = currentUser?.uid ?: return@remember 0 to 0
        val accepted = (friendsState.friendshipsState as? OnlineUiState.Success)
            ?.data
            ?.filter { it.status == "ACCEPTED" }
            .orEmpty()
        val online = accepted.count { f ->
            friendsState.friendProfiles[f.otherUid(myUid)]?.isEffectivelyOnline() == true
        }
        online to accepted.size
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("friends_hub_tab"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Mahogany & Brass Friends Hub Header (status-bar safe)
            FriendsHubHeroHeader(
                onlineFriendsCount = acceptedFriendsSummary.first,
                totalFriendsCount = acceptedFriendsSummary.second,
                isSignedIn = currentUser != null,
                onOpenCallPrivacy = {
                    haptics.cardTap()
                    onOpenCallPrivacy()
                },
                onSignOut = {
                    GoogleAuthHelper.signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onBeforeSignOut = onSignOutCleanup,
                        onSignOutComplete = { currentUser = null },
                    )
                },
            )

            // 2. Auth Gate OR Authenticated Friends Experience
            if (!authCheckDone) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = LacquerRed)
                }
            } else if (currentUser == null) {
                FriendsAuthGateCard(
                    isLoading = isAuthLoading,
                    authError = authError,
                    onSignInClick = {
                        haptics.cardTap()
                        isAuthLoading = true
                        authError = null
                        GoogleAuthHelper.onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                val user = runCatching { Firebase.auth.currentUser }.getOrNull()
                                currentUser = user
                                isAuthLoading = false
                                if (user != null) onSignedIn(user.uid)
                            },
                            onAuthError = { msg ->
                                authError = msg
                                isAuthLoading = false
                            },
                            onAuthCancelled = {
                                isAuthLoading = false
                            },
                        )
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            } else {
                val myUid = currentUser!!.uid
                val myFriendCode = friendsState.myProfile?.friendCode
                    ?.takeIf { it.length == 6 }
                    ?: FirestoreFriendsRepository.deriveFriendCode(myUid)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Feedback banner (friend request sent / invite sent / error)
                    if (!friendsState.statusMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(1.dp, BurnishedGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = friendsState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = onClearStatusMessage,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = strings.closeLabel,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Active Online Room & Chat quick return banner
                    if (activeOnlineRoom != null && activeOnlineRoom.status != "FINISHED") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MahoganyInk),
                            border = BorderStroke(1.5.dp, BurnishedGoldBright),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("friends_active_room_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = String.format(
                                            strings.activeRoomBannerFormat,
                                            activeOnlineRoom.roomCode,
                                            strings.digits(activeOnlineRoom.roster.size),
                                        ),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryCardSurface,
                                    )
                                    if (roomChatUnreadCount > 0) {
                                        Text(
                                            text = "${strings.digits(roomChatUnreadCount)} ${strings.roomChatTitle}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = BurnishedGoldBright,
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        haptics.cardTap()
                                        onOpenActiveRoom(activeOnlineRoom.gameId)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("friends_open_room_chat_btn"),
                                ) {
                                    Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.openRoomAndChatButton,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }

                    // Unfinished Online Matches quick-resume card (with 1:30 empty countdown)
                    if (unfinishedOnlineRooms.isNotEmpty()) {
                        HomeResumeUnfinishedMatchesBanner(
                            rooms = unfinishedOnlineRooms,
                            onResumeRoom = { room ->
                                haptics.cardTap()
                                onResumeUnfinishedRoom(room)
                            },
                            modifier = Modifier.testTag("friends_unfinished_rooms_section"),
                        )
                    }

                    // A. Your Guild Code & Online Presence Card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, BurnishedGold),
                        shape = RoundedCornerShape(18.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box {
                                PixelAvatarMedallion(
                                    avatarId = avatarId,
                                    ringColor = MaterialTheme.colorScheme.secondary,
                                    size = 52.dp,
                                    isActive = true,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondary)
                                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = strings.yourGuildCodeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = myFriendCode,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        letterSpacing = 2.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("my_guild_friend_code"),
                                )
                                Text(
                                    text = if (copiedFeedback) strings.codeCopiedNotice else "${displayName.ifBlank { strings.guildPlayerFallback }} · ${strings.statusOnlineLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    clipboardManager.setText(AnnotatedString(myFriendCode))
                                    copiedFeedback = true
                                },
                                border = BorderStroke(1.2.dp, BurnishedGold),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("copy_friend_code_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = strings.copyCodeButton,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = strings.copyCodeButton,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    // B. Add Friend by 6-Character Guild Code
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = strings.addFriendHeader,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = friendCodeInput,
                                    onValueChange = { raw ->
                                        friendCodeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                                    },
                                    label = { Text(strings.friendCodePlaceholder) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_friend_code_input"),
                                )
                                Button(
                                    onClick = {
                                        haptics.cardTap()
                                        onSendFriendRequest(friendCodeInput)
                                        friendCodeInput = ""
                                    },
                                    enabled = friendCodeInput.length == 6 && !friendsState.isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("send_friend_request_btn"),
                                ) {
                                    Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.addFriendButton)
                                }
                            }
                        }
                    }

                    // Quick Advance Action: Create Room (pick game type first) & Invite Friends
                    if (activeOnlineRoom == null || activeOnlineRoom.status != "LOBBY") {
                        Button(
                            onClick = {
                                haptics.cardTap()
                                advanceDialogPreselectedUids = emptySet()
                                showAdvanceCreateDialog = true
                            },
                            enabled = !(friendsState.isBusy || isOnlineBusy),
                            colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("friends_create_room_and_invite_btn"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.createRoomAndInviteFriendsButton,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }

                    // C. Incoming Game Room Invites
                    val incomingInvites = friendsState.roomInvites.filter {
                        it.recipientUid == myUid && it.status == "PENDING"
                    }
                    if (incomingInvites.isNotEmpty()) {
                        Text(
                            text = strings.incomingInvitesHeader,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = LacquerRed,
                        )
                        incomingInvites.forEach { invite ->
                            RoomInviteCard(
                                invite = invite,
                                isBusy = friendsState.isBusy || isOnlineBusy,
                                onJoin = {
                                    haptics.tradeAccepted()
                                    onAcceptRoomInvite(invite)
                                },
                                onDecline = {
                                    haptics.cardTap()
                                    onDeclineRoomInvite(invite.id)
                                },
                            )
                        }
                    }

                    // D. Friendships & Requests State
                    when (val fState = friendsState.friendshipsState) {
                        is OnlineUiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = LacquerRed)
                            }
                        }
                        is OnlineUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = fState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                        is OnlineUiState.Success -> {
                            val incomingRequests = fState.data.filter {
                                it.status == "PENDING" && it.recipientUid == myUid
                            }
                            val outgoingRequests = fState.data.filter {
                                it.status == "PENDING" && it.requesterUid == myUid
                            }
                            val acceptedFriends = fState.data
                                .filter { it.status == "ACCEPTED" }
                                .sortedByDescending { friendship ->
                                    val profile = friendsState.friendProfiles[friendship.otherUid(myUid)]
                                    if (profile?.isEffectivelyOnline() == true) 1 else 0
                                }

                            if (incomingRequests.isNotEmpty()) {
                                Text(
                                    text = strings.friendRequestsHeader,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                incomingRequests.forEach { req ->
                                    IncomingFriendRequestCard(
                                        request = req,
                                        onAccept = {
                                            haptics.milestoneConfirm()
                                            onAcceptFriendRequest(req.id)
                                        },
                                        onDecline = {
                                            haptics.cardTap()
                                            onRemoveOrDeclineFriendship(req.id)
                                        },
                                    )
                                }
                            }

                            if (outgoingRequests.isNotEmpty()) {
                                Text(
                                    text = strings.sentRequestsHeader,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                outgoingRequests.forEach { req ->
                                    OutgoingFriendRequestCard(
                                        request = req,
                                        onCancel = {
                                            haptics.cardTap()
                                            onRemoveOrDeclineFriendship(req.id)
                                        },
                                    )
                                }
                            }

                            // Accepted Friends List
                            Text(
                                text = "${strings.friendsListHeader} (${strings.digits(acceptedFriends.size)})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )

                            if (acceptedFriends.isEmpty()) {
                                FriendsEmptyStateCard()
                            } else {
                                acceptedFriends.forEach { friendship ->
                                    val friendUid = friendship.otherUid(myUid)
                                    val liveProfile = friendsState.friendProfiles[friendUid]
                                    val friendName = liveProfile?.displayName?.ifBlank { null }
                                        ?: friendship.otherName(myUid).ifBlank { strings.guildPlayerFallback }
                                    val friendAvatar = liveProfile?.avatarId ?: friendship.otherAvatarId(myUid)
                                    val isOnline = liveProfile?.isEffectivelyOnline() == true
                                    val statusSubtitle = if (isOnline) {
                                        val act = liveProfile.statusText.takeIf { it.isNotBlank() }
                                        if (act != null) "${strings.statusOnlineLabel} · $act" else strings.statusOnlineLabel
                                    } else {
                                        strings.statusOfflineLabel
                                    }

                                    val activeLobby = activeOnlineRoom?.takeIf { it.status == "LOBBY" }
                                    val isAlreadyInActiveRoom = activeLobby != null && friendUid in activeLobby.memberUids
                                    val isAlreadyInvitedToActiveRoom = activeLobby != null &&
                                        OnlineRoomInvitePlanner.hasPendingOutgoingInvite(
                                            roomInvites = friendsState.roomInvites,
                                            senderUid = myUid,
                                            recipientUid = friendUid,
                                            roomCode = activeLobby.roomCode,
                                        )
                                    val isActiveRoomFull = activeLobby != null &&
                                        activeLobby.roster.size >= (GameCatalog.gameById(activeLobby.gameId)?.maxPlayers ?: 5)

                                    FriendRowCard(
                                        friendUid = friendUid,
                                        friendName = friendName,
                                        friendAvatarId = friendAvatar,
                                        isOnline = isOnline,
                                        isCallBanned = friendUid in callBannedUids,
                                        isDialing = isDialingDirectCall,
                                        isInviteBusy = friendsState.isBusy || isOnlineBusy,
                                        isAlreadyInActiveRoom = isAlreadyInActiveRoom,
                                        isAlreadyInvitedToActiveRoom = isAlreadyInvitedToActiveRoom,
                                        isActiveRoomFull = isActiveRoomFull,
                                        statusSubtitle = statusSubtitle,
                                        activeLobbyCode = activeLobby?.roomCode,
                                        onProfileClick = {
                                            haptics.cardTap()
                                            onOpenPlayerProfile(friendUid)
                                        },
                                        onCallClick = {
                                            haptics.cardTap()
                                            onCallFriend(friendUid, friendName, friendAvatar)
                                        },
                                        onToggleCallBanClick = {
                                            haptics.cardTap()
                                            if (friendUid in callBannedUids) {
                                                // Restoring call access is non-destructive -> apply immediately
                                                onToggleCallBanFriend(friendUid, friendName, friendAvatar)
                                            } else {
                                                pendingCallBanTarget = Triple(friendUid, friendName, friendAvatar)
                                            }
                                        },
                                        onInviteClick = {
                                            haptics.cardTap()
                                            if (activeLobby != null) {
                                                onInviteFriendToActiveRoom(friendUid, friendName)
                                            } else {
                                                advanceDialogPreselectedUids = setOf(friendUid)
                                                showAdvanceCreateDialog = true
                                            }
                                        },
                                        onRemoveClick = {
                                            haptics.cardTap()
                                            pendingRemoveFriendTarget = friendship.id to friendName
                                        },
                                    )
                                }
                            }
                        }
                        OnlineUiState.Idle -> Unit
                    }

                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }

    // Advance Game-Type Room Creation & Multi-Friend Invite Modal
    if (showAdvanceCreateDialog) {
        val dialogFriends = remember(friendsState, currentUser?.uid) {
            extractInvitableFriends(
                friendsState = friendsState,
                myUid = currentUser?.uid.orEmpty(),
            )
        }
        AdvanceCreateRoomDialog(
            friends = dialogFriends,
            initialGameId = null,
            preselectedFriendUids = advanceDialogPreselectedUids,
            initialRiskVictoryMode = riskVictoryMode,
            initialRiskSetupStyle = riskSetupStyle,
            initialRiskRevisedStaticSetup = riskRevisedStaticSetup,
            initialRiskTroopLimitMode = riskTroopLimitMode,
            initialRiskBotDifficulty = riskBotDifficulty,
            initialMarsCorporateEra = marsCorporateEra,
            initialMarsDraftEnabled = marsDraftEnabled,
            initialMarsPreludeEnabled = marsPreludeEnabled,
            initialMarsBonusExpansionsEnabled = marsBonusExpansionsEnabled,
            isSubmitting = friendsState.isBusy || isOnlineBusy,
            onConfirm = { request ->
                showAdvanceCreateDialog = false
                advanceDialogPreselectedUids = emptySet()
                onCreateRoomWithRequest(request)
            },
            onDismiss = {
                showAdvanceCreateDialog = false
                advanceDialogPreselectedUids = emptySet()
            },
        )
    }

    // Confirm Ban Calls Dialog (destructive action guard)
    pendingCallBanTarget?.let { (uid, name, avatar) ->
        AlertDialog(
            onDismissRequest = { pendingCallBanTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("confirm_call_ban_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Default.PhoneDisabled,
                    contentDescription = null,
                    tint = LacquerRed,
                )
            },
            title = {
                Text(
                    text = if (strings.isPersian) "مسدود کردن تماس‌های $name؟" else "Ban Calls from $name?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(
                    text = if (strings.isPersian) {
                        "$name همچنان در فهرست دوستان شما باقی می‌ماند و می‌توانید با هم بازی کنید، اما تماس‌های صوتی او به‌طور خودکار رد می‌شوند."
                    } else {
                        "$name will remain on your friends list and can still join your games, but they will not be able to call you until you allow calls again."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.cardTap()
                        pendingCallBanTarget = null
                        onToggleCallBanFriend(uid, name, avatar)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed, contentColor = IvoryCardSurface),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_call_ban_btn"),
                ) {
                    Text(
                        text = if (strings.isPersian) "مسدود کردن تماس" else "Ban Calls",
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCallBanTarget = null }) {
                    Text(strings.cancelLabel)
                }
            },
        )
    }

    // Confirm Remove Friend Dialog (destructive action guard)
    pendingRemoveFriendTarget?.let { (friendshipId, name) ->
        AlertDialog(
            onDismissRequest = { pendingRemoveFriendTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("confirm_remove_friend_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Default.PersonRemove,
                    contentDescription = null,
                    tint = LacquerRed,
                )
            },
            title = {
                Text(
                    text = if (strings.isPersian) "حذف $name از دوستان؟" else "Remove $name from Friends?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(
                    text = if (strings.isPersian) {
                        "$name از فهرست دوستان شما حذف می‌شود و برای دعوت یا تماس مستقیم باید دوباره درخواست دوستی بفرستید."
                    } else {
                        "$name will be removed from your friends list. You will need to send a new friend request to reconnect or place direct calls."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.cardTap()
                        pendingRemoveFriendTarget = null
                        onRemoveOrDeclineFriendship(friendshipId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed, contentColor = IvoryCardSurface),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_remove_friend_btn"),
                ) {
                    Text(
                        text = if (strings.isPersian) "حذف دوست" else "Remove Friend",
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveFriendTarget = null }) {
                    Text(strings.cancelLabel)
                }
            },
        )
    }
}

@Composable
private fun FriendsHubHeroHeader(
    onlineFriendsCount: Int,
    totalFriendsCount: Int,
    isSignedIn: Boolean,
    onOpenCallPrivacy: () -> Unit,
    onSignOut: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        HubPalette.Mahogany_FF1D1412,
                        HubPalette.Mahogany_FF331815,
                        HubPalette.Mahogany_FF471C17,
                    )
                )
            )
            .statusBarsPadding(),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawLine(
                color = BurnishedGoldBright.copy(alpha = 0.25f),
                start = Offset(0f, size.height - 2.dp.toPx()),
                end = Offset(size.width, size.height - 2.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LacquerRed,
                    border = BorderStroke(1.5.dp, BurnishedGoldBright),
                    modifier = Modifier.size(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = strings.friendsHubTitle,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(25.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = strings.friendsHubTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = strings.friendsHubSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryCardSurface.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (isSignedIn) {
                    IconButton(
                        onClick = onOpenCallPrivacy,
                        modifier = Modifier.testTag("friends_call_privacy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = if (strings.isPersian) "حریم خصوصی تماس‌ها" else "Call Privacy",
                            tint = BurnishedGoldBright,
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("friends_sign_out_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = strings.signOutLabel,
                            tint = BurnishedGoldBright,
                        )
                    }
                }
            }

            // Dedicated live status pill row below title (zero horizontal crowding / wrapping)
            if (isSignedIn) {
                val hasOnline = onlineFriendsCount > 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (hasOnline) ImperialJade.copy(alpha = 0.92f) else HubPalette.Mahogany_FF281613,
                        border = BorderStroke(
                            1.dp,
                            if (hasOnline) HubPalette.Emerald_FF8BF3CE else BurnishedGold.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier.testTag("friends_online_status_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (hasOnline) {
                                LiveBeaconDot(color = HubPalette.Emerald_FFA7F3D0, size = 7.dp)
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(IvoryCardSurface.copy(alpha = 0.45f)),
                                )
                            }
                            Text(
                                text = String.format(strings.onlineCountFormat, strings.digits(onlineFriendsCount)),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (hasOnline) IvoryCardSurface else IvoryCardSurface.copy(alpha = 0.82f),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HubPalette.Mahogany_FF281613.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = if (strings.isPersian) {
                                "${strings.digits(totalFriendsCount)} دوست"
                            } else {
                                "$totalFriendsCount ${if (totalFriendsCount == 1) "Friend" else "Friends"}"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = BurnishedGoldBright,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendsAuthGateCard(
    isLoading: Boolean,
    authError: String?,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, BurnishedGold),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                border = BorderStroke(1.2.dp, BurnishedGold),
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
            Text(
                text = strings.signInFriendsTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = strings.signInFriendsBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (authError != null) {
                Text(
                    text = authError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            Button(
                onClick = onSignInClick,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("friends_google_signin_btn"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = IvoryCardSurface,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(strings.signInWithGoogle, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun RoomInviteCard(
    invite: RoomInviteRecord,
    isBusy: Boolean,
    onJoin: () -> Unit,
    onDecline: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val game = remember(invite.gameId) { GameCatalog.gameById(invite.gameId) ?: GameCatalog.defaultGame() }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        border = BorderStroke(1.6.dp, BurnishedGold),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_invite_card_${invite.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = invite.senderAvatarId,
                    ringColor = MaterialTheme.colorScheme.primary,
                    size = 44.dp,
                    isActive = true,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = invite.senderName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        text = String.format(
                            strings.invitedYouToRoomFormat,
                            game.title(strings.isPersian),
                            invite.roomCode,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.2.dp, BurnishedGold, RoundedCornerShape(10.dp)),
                ) {
                    com.example.core.ui.AsyncDrawableImage(
                        resId = game.iconRes,
                        contentDescription = game.title(strings.isPersian),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        targetWidthDp = 38.dp,
                        targetHeightDp = 38.dp,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onJoin,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("accept_room_invite_btn_${invite.id}"),
                ) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.joinRoomButton)
                }
                OutlinedButton(
                    onClick = onDecline,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, LacquerRed.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("decline_room_invite_btn_${invite.id}"),
                ) {
                    Text(strings.declineButton, color = LacquerRed)
                }
            }
        }
    }
}

@Composable
private fun IncomingFriendRequestCard(
    request: FriendshipRecord,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("incoming_friend_req_${request.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PixelAvatarMedallion(
                avatarId = request.requesterAvatarId,
                ringColor = BurnishedGold,
                size = 42.dp,
            )
            Text(
                text = request.requesterName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("accept_friend_btn_${request.id}"),
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.acceptFriendButton)
            }
            IconButton(
                onClick = onDecline,
                modifier = Modifier.testTag("decline_friend_btn_${request.id}"),
            ) {
                Icon(Icons.Default.Close, contentDescription = strings.declineButton, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun OutgoingFriendRequestCard(
    request: FriendshipRecord,
    onCancel: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PixelAvatarMedallion(
                avatarId = request.recipientAvatarId,
                ringColor = MaterialTheme.colorScheme.outline,
                size = 38.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = request.recipientName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = strings.pendingBadgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onCancel) {
                Text(strings.cancelRequestButton, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun FriendRowCard(
    friendUid: String,
    friendName: String,
    friendAvatarId: Int,
    isOnline: Boolean,
    isCallBanned: Boolean,
    isDialing: Boolean,
    isInviteBusy: Boolean,
    isAlreadyInActiveRoom: Boolean,
    isAlreadyInvitedToActiveRoom: Boolean,
    isActiveRoomFull: Boolean,
    statusSubtitle: String,
    activeLobbyCode: String?,
    onProfileClick: () -> Unit,
    onCallClick: () -> Unit,
    onToggleCallBanClick: () -> Unit,
    onInviteClick: () -> Unit,
    onRemoveClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val fa = strings.isPersian
    val presenceDotColor = if (isOnline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.2.dp,
            when {
                isCallBanned -> LacquerRed.copy(alpha = 0.55f)
                isOnline -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outline
            },
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("friend_row_$friendUid"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onProfileClick)
                        .padding(vertical = 2.dp)
                        .testTag("friend_open_profile_$friendUid"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box {
                        PixelAvatarMedallion(
                            avatarId = friendAvatarId,
                            ringColor = presenceDotColor,
                            size = 48.dp,
                            isActive = isOnline,
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(presenceDotColor)
                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = friendName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isCallBanned) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = LacquerRed.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, LacquerRed.copy(alpha = 0.5f)),
                                ) {
                                    Text(
                                        text = if (fa) "تماس مسدود" else "Call-Banned",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = LacquerRed,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(presenceDotColor),
                            )
                            Text(
                                text = statusSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isOnline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRemoveClick,
                    modifier = Modifier.testTag("remove_friend_btn_$friendUid"),
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonRemove,
                        contentDescription = strings.removeFriendLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Action Row: Voice Call + Room Invite + Call-Ban (without blocking)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onCallClick,
                    enabled = isOnline && !isDialing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ImperialJade,
                        contentColor = IvoryCardSurface,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("call_friend_btn_$friendUid"),
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (fa) "تماس" else "Call",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }

                val inviteEnabled = !isInviteBusy &&
                    !isAlreadyInActiveRoom &&
                    !isAlreadyInvitedToActiveRoom &&
                    !isActiveRoomFull
                val inviteLabel = when {
                    isAlreadyInActiveRoom -> strings.inRoomBadgeLabel
                    isAlreadyInvitedToActiveRoom -> strings.invitedBadgeLabel
                    activeLobbyCode != null -> String.format(strings.inviteToActiveRoomButton, activeLobbyCode)
                    else -> strings.inviteToRoomButton
                }
                Button(
                    onClick = onInviteClick,
                    enabled = inviteEnabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeLobbyCode != null) ImperialJade else LacquerRed,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp)
                        .testTag("invite_friend_btn_$friendUid"),
                ) {
                    Icon(
                        imageVector = if (isAlreadyInActiveRoom || isAlreadyInvitedToActiveRoom) {
                            Icons.Default.Check
                        } else {
                            Icons.AutoMirrored.Filled.Send
                        },
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = inviteLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onToggleCallBanClick,
                    border = BorderStroke(
                        1.1.dp,
                        if (isCallBanned) ImperialJade else LacquerRed.copy(alpha = 0.65f),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("toggle_call_ban_btn_$friendUid"),
                ) {
                    Icon(
                        imageVector = if (isCallBanned) Icons.Default.PhoneEnabled else Icons.Default.PhoneDisabled,
                        contentDescription = if (isCallBanned) {
                            if (fa) "اجازه تماس" else "Allow calls"
                        } else {
                            if (fa) "مسدود کردن تماس بدون بلاک" else "Ban from calling"
                        },
                        tint = if (isCallBanned) ImperialJade else LacquerRed,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FriendsEmptyStateCard() {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.MailOutline,
                contentDescription = null,
                tint = BurnishedGold,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = strings.noFriendsYetTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = strings.noFriendsYetBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
