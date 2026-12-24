package com.example.games.wingspan.ui.screens

import com.example.core.theme.WingspanArtPalette

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.core.ui.GuildTopHudIconButton
import com.example.core.ui.GuildTopHudMenuButton
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.core.registry.GuildPlayMode
import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.debug.WingspanDebug
import com.example.games.wingspan.debug.WingspanDebugCategory
import com.example.games.wingspan.engine.WingspanActionKind
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanRules
import com.example.games.wingspan.ui.WingspanStrings
import com.example.games.wingspan.ui.components.WingspanBirdCard
import com.example.games.wingspan.ui.components.WingspanBirdDetailDialog
import com.example.games.wingspan.ui.components.WingspanCardBack
import com.example.games.wingspan.ui.components.WingspanCenterBoard
import com.example.games.wingspan.ui.components.WingspanDebugPanelDialog
import com.example.games.wingspan.ui.components.WingspanDrawCardsDialog
import com.example.games.wingspan.ui.components.WingspanEndGameDialog
import com.example.games.wingspan.ui.components.WingspanGainFoodDialog
import com.example.games.wingspan.ui.components.WingspanHabitatBadge
import com.example.games.wingspan.ui.components.WingspanLayEggsDialog
import com.example.games.wingspan.ui.components.WingspanLogDialog
import com.example.games.wingspan.ui.components.WingspanPlayerHeader
import com.example.games.wingspan.ui.components.WingspanPrimaryButton
import com.example.games.wingspan.ui.components.WingspanPlayerMat
import com.example.games.wingspan.ui.components.WingspanRivalStrip
import com.example.games.wingspan.ui.components.WingspanRivalsDialog
import com.example.games.wingspan.ui.components.WingspanRulesDialog
import com.example.games.wingspan.ui.theme.WingspanTokens
import com.example.games.wingspan.viewmodel.WingspanSessionViewModel
import com.example.games.wingspan.viewmodel.WingspanUiState
import kotlinx.coroutines.delay

private enum class WingspanActionDialog {
    GAIN_FOOD,
    LAY_EGGS,
    DRAW_CARDS,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WingspanMatchScreen(
    uiState: WingspanUiState,
    viewModel: WingspanSessionViewModel,
    onBack: () -> Unit,
    onExitToHub: () -> Unit,
    soundEnabled: Boolean = true,
    onToggleSound: (() -> Unit)? = null,
    showRoomChat: Boolean = false,
    unreadChatCount: Int = 0,
    onOpenOnlineChat: (() -> Unit)? = null,
    isCurrentUserHost: Boolean = true,
    onTerminateHostMatch: (() -> Unit)? = null,
    onLeaveKeepOpen: (() -> Unit)? = null,
) {
    val appStrings = LocalAppStrings.current
    val isPersian = appStrings.isPersian
    val strings = remember(isPersian) { WingspanStrings(isPersian) }
    val haptics = rememberBoardHaptics()
    GameImmersiveFullscreenEffect()
    val state = uiState.matchState

    if (state == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(WingspanTokens.uiBackground),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.t("No active expedition.", "سفر فعالی وجود ندارد."),
                    color = WingspanTokens.uiTextPrimary,
                    fontFamily = WingspanTokens.displayFont(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                WingspanPrimaryButton(
                    text = strings.back,
                    onClick = onBack,
                )
            }
        }
        return
    }

    var inspectedCardId by remember { mutableStateOf<String?>(null) }
    var actionDialog by remember { mutableStateOf<WingspanActionDialog?>(null) }
    var showRules by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var showRivals by remember { mutableStateOf(false) }
    var showEnd by remember { mutableStateOf(false) }
    var roundBanner by remember { mutableStateOf<Int?>(null) }
    var showDebugPanel by remember { mutableStateOf(false) }
    var debugInitialTab by remember { mutableStateOf("STATE") }
    var shownRound by remember { mutableStateOf(state.round) }
    var inspectedTrayCardId by remember { mutableStateOf<String?>(null) }
    var inspectedBoardCardId by remember { mutableStateOf<String?>(null) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showMatchMenu by remember { mutableStateOf(false) }
    val debugTabRequest by WingspanDebug.panelTabRequest.collectAsState()
    LaunchedEffect(debugTabRequest) {
        val requested = debugTabRequest
        if (!requested.isNullOrBlank() && WingspanDebug.isDebugBuild) {
            debugInitialTab = requested
            showDebugPanel = true
            WingspanDebug.clearPanelRequest()
        }
    }

    val rankedScores = remember(state.actionCounter, state.phase, state.round) {
        WingspanEngine.scoreMatch(state)
    }
    val scoresById = remember(rankedScores) { rankedScores.associateBy { it.playerId } }
    val player = state.currentPlayer
    val isGameOver = state.phase == GamePhase.GAME_OVER
    val localTurnAuthorized = uiState.playMode == GuildPlayMode.PASS_AND_PLAY ||
        player.id == uiState.localPlayerId
    val humanTurn = !isGameOver && !player.isBot && !uiState.isBotThinking &&
        !uiState.debugAutoplayActive && localTurnAuthorized
    val legalKinds = remember(state.actionCounter, state.round, state.phase) {
        WingspanEngine.legalActionKinds(state)
    }
    val enabledHabitats = remember(legalKinds) {
        buildSet {
            add(Habitat.FOREST)
            add(Habitat.WETLAND)
            if (WingspanActionKind.LAY_EGGS in legalKinds) add(Habitat.GRASSLAND)
        }
    }
    val rivals = state.players.filter { it.id != player.id }
    val ownPublicTotal = scoresById[player.id]?.total ?: 0
    val rivalPublicTotals = rivals.map { rival ->
        val score = scoresById[rival.id]
        val total = if (isGameOver) {
            score?.total ?: 0
        } else {
            ((score?.total ?: 0) - (score?.bonusPoints ?: 0)).coerceAtLeast(0)
        }
        rival.id to total
    }
    val topRival = rivalPublicTotals.maxByOrNull { it.second }
    val leadStatus = if (rivals.isEmpty()) {
        null
    } else if (ownPublicTotal > (topRival?.second ?: 0)) {
        strings.t("Leading", "پیشتاز")
    } else if (ownPublicTotal == (topRival?.second ?: 0)) {
        strings.t("Tied", "هم‌صدر")
    } else {
        val leaderName = topRival?.first?.let { state.playerById(it)?.name } ?: ""
        val gap = (topRival?.second ?: 0) - ownPublicTotal
        "$leaderName +${strings.digits(gap)}"
    }

    LaunchedEffect(state.phase) {
        if (state.phase == GamePhase.GAME_OVER) {
            WingspanDebug.logUi(
                "End game dialog opened",
                WingspanDebug.stateSummary(state),
            )
            showEnd = true
            actionDialog = null
            inspectedCardId = null
            inspectedTrayCardId = null
            inspectedBoardCardId = null
        }
    }
    LaunchedEffect(state.round) {
        val previousRound = shownRound
        if (state.round > previousRound) {
            shownRound = state.round
            WingspanDebug.logUi(
                "Round transition plaque shown",
                "round=${state.round} goal=${state.currentRoundGoal.type}/${state.currentRoundGoal.mode}",
            )
            roundBanner = state.round
            delay(1600L)
            if (roundBanner == state.round) roundBanner = null
        } else if (state.round < previousRound) {
            shownRound = state.round
        }
    }
    LaunchedEffect(uiState.lastMessage, uiState.lastError) {
        if (uiState.lastError != null) {
            delay(4200L)
            viewModel.clearFeedback()
        } else if (uiState.lastMessage != null) {
            delay(2800L)
            viewModel.clearFeedback()
        }
    }
    LaunchedEffect(inspectedCardId, player.hand) {
        if (inspectedCardId != null && inspectedCardId !in player.hand) {
            inspectedCardId = null
        }
    }
    LaunchedEffect(inspectedTrayCardId, state.tray) {
        if (inspectedTrayCardId != null && inspectedTrayCardId !in state.tray) {
            inspectedTrayCardId = null
        }
    }

    val requestLeave: () -> Unit = {
        WingspanDebug.logUi("Leave requested", WingspanDebug.stateSummary(state))
        if (isGameOver) {
            viewModel.leaveMatch()
            onExitToHub()
        } else {
            showMatchMenu = false
            showLeaveConfirm = true
        }
    }
    BackHandler { requestLeave() }

    Box(modifier = Modifier.fillMaxSize().background(WingspanTokens.uiBackground).testTag("wingspan_match_screen")) {
        AsyncDrawableImage(
            resId = R.drawable.img_wingspan_board,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholderColor = WingspanTokens.ForestDeep,
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer(alpha = if (WingspanTokens.uiBackground == WingspanTokens.Night) 0.18f else 0.22f),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            WingspanTokens.uiBackground.copy(alpha = 0.72f),
                            WingspanTokens.uiBackground.copy(alpha = 0.88f),
                            WingspanTokens.uiBackground.copy(alpha = 0.97f),
                        )
                    )
                ),
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // ---------------- Top HUD (Back + telemetry + canonical Match Menu) ----------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                WingspanTokens.uiBackground.copy(alpha = 0.97f),
                                WingspanTokens.uiBackground.copy(alpha = 0.78f),
                                Color.Transparent,
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GuildTopHudIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.back,
                    onClick = requestLeave,
                    testTag = "wingspan_back_btn",
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WINGSPAN",
                        color = WingspanTokens.accentGold(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 1.8.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = strings.roundsLeftText(state.round),
                        color = WingspanTokens.uiTextPrimary,
                        fontFamily = WingspanTokens.displayFont(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (WingspanDebug.isDebugBuild) {
                    GuildTopHudIconButton(
                        icon = Icons.Default.BugReport,
                        contentDescription = "Open Wingspan debug panel",
                        onClick = {
                            WingspanDebug.logUi("Debug panel opened via title bug", WingspanDebug.stateSummary(state))
                            debugInitialTab = "STATE"
                            showDebugPanel = true
                        },
                        testTag = "wingspan_debug_fab",
                        iconTint = WingspanTokens.GoldBright,
                    )
                }
                GuildTopHudMenuButton(
                    onClick = {
                        WingspanDebug.logUi("Match menu opened")
                        showMatchMenu = true
                    },
                )
            }

            // ---------------- Sticky turn + live table activity card ----------------
            Column(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 11.dp)
                    .padding(top = 2.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TurnBanner(
                    state = state,
                    player = player,
                    strings = strings,
                    isBotThinking = uiState.isBotThinking,
                    isGameOver = isGameOver,
                    debugAutoPlay = uiState.debugAutoplayActive,
                    turnsLeft = (state.turnsPerPlayerThisRound - player.turnsTakenThisRound).coerceAtLeast(0),
                    canActLocally = localTurnAuthorized,
                    playerScoreTotal = ownPublicTotal,
                    leadStatus = leadStatus,
                    onLogClick = {
                        WingspanDebug.logUi("Open expedition log from table feed")
                        showLog = true
                    },
                )
                uiState.lastError?.let { error ->
                    FeedbackBar(
                        text = error,
                        isError = true,
                        onDismiss = viewModel::clearFeedback,
                    )
                }
            }

            // ---------------- Scrollable workspace ----------------
            Column(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .weight(1f)
                    .testTag("wingspan_match_scroll")
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 11.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                // Rivals scoreboard — 2-up grid so 2–4 rivals stay fully visible without clipped text
                if (rivals.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wingspan_rivals_strip"),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        rivals.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                pair.forEach { rival ->
                                    val rivalScore = scoresById[rival.id]?.let { score ->
                                        if (isGameOver) {
                                            score
                                        } else {
                                            score.copy(
                                                total = (score.total - score.bonusPoints).coerceAtLeast(0),
                                                bonusPoints = 0,
                                            )
                                        }
                                    }
                                    WingspanRivalStrip(
                                        player = rival,
                                        score = rivalScore,
                                        isCurrent = state.currentPlayer.id == rival.id,
                                        isThinking = uiState.isBotThinking && rival.isBot && state.currentPlayer.id == rival.id,
                                        strings = strings,
                                        onClick = { showRivals = true },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        Text(
                            text = strings.t(
                                "Tap a rival to inspect their habitat table.",
                                "برای دیدن میز رقیب روی او بزنید.",
                            ),
                            color = WingspanTokens.uiTextMuted,
                            fontSize = 8.5.sp,
                            lineHeight = 11.sp,
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .testTag("wingspan_rivals_hint"),
                        )
                    }
                }

                if (isGameOver && !showEnd) {
                    val endBannerBg = if (WingspanTokens.isDark) {
                        WingspanTokens.uiSurfaceAlt
                    } else {
                        WingspanTokens.GoldPale.copy(alpha = 0.55f)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(endBannerBg)
                            .border(1.2.dp, WingspanTokens.GoldBright.copy(alpha = 0.9f), RoundedCornerShape(15.dp))
                            .testTag("wingspan_show_final_scores")
                            .clickable {
                                WingspanDebug.logUi("Reopen final standings")
                                showEnd = true
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.t("Expedition complete", "سفر به پایان رسید"),
                            color = WingspanTokens.uiTextPrimary,
                            fontFamily = WingspanTokens.displayFont(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = strings.t("View final standings", "مشاهده رده‌بندی نهایی"),
                            color = if (WingspanTokens.isDark) WingspanTokens.GoldBright else WingspanTokens.Forest,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.End,
                        )
                    }
                }

                // Center board
                WingspanCenterBoard(
                    state = state,
                    strings = strings,
                    modifier = Modifier.fillMaxWidth(),
                    onTrayCardClick = if (isGameOver) null else ({ cardId ->
                        WingspanDebug.logUi("Inspect tray card", cardId)
                        inspectedTrayCardId = cardId
                    }),
                )

                // Current player header
                WingspanPlayerHeader(
                    player = player,
                    state = state,
                    strings = strings,
                    score = scoresById[player.id],
                    isCurrent = true,
                    modifier = Modifier.testTag("wingspan_player_header"),
                )

                // Player mat
                WingspanPlayerMat(
                    player = player,
                    state = state,
                    strings = strings,
                    modifier = Modifier.testTag("wingspan_player_mat"),
                    onPlacedBirdClick = { cardId ->
                        WingspanDebug.logUi("Inspect placed bird", cardId)
                        inspectedBoardCardId = cardId
                    },
                )

                // Prominent action bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val forestCount = player.rowCount(Habitat.FOREST)
                    val grasslandCount = player.rowCount(Habitat.GRASSLAND)
                    val wetlandCount = player.rowCount(Habitat.WETLAND)
                    MatchActionButton(
                        habitat = Habitat.FOREST,
                        title = strings.habitatAction(Habitat.FOREST),
                        detail = actionDetail(Habitat.FOREST, WingspanRules.actionStrength(forestCount), strings),
                        enabled = humanTurn,
                        onClick = {
                            haptics.cardTap()
                            WingspanDebug.logUi("Action bar tapped", "GAIN_FOOD")
                            actionDialog = WingspanActionDialog.GAIN_FOOD
                        },
                        testTag = "wingspan_gain_food_action",
                        modifier = Modifier.weight(1f),
                    )
                    MatchActionButton(
                        habitat = Habitat.GRASSLAND,
                        title = strings.habitatAction(Habitat.GRASSLAND),
                        detail = actionDetail(Habitat.GRASSLAND, WingspanRules.actionStrength(grasslandCount), strings),
                        enabled = humanTurn && WingspanActionKind.LAY_EGGS in legalKinds,
                        onClick = {
                            haptics.cardTap()
                            WingspanDebug.logUi("Action bar tapped", "LAY_EGGS")
                            actionDialog = WingspanActionDialog.LAY_EGGS
                        },
                        testTag = "wingspan_lay_eggs_action",
                        modifier = Modifier.weight(1f),
                    )
                    MatchActionButton(
                        habitat = Habitat.WETLAND,
                        title = strings.habitatAction(Habitat.WETLAND),
                        detail = actionDetail(Habitat.WETLAND, WingspanRules.actionStrength(wetlandCount), strings),
                        enabled = humanTurn,
                        onClick = {
                            haptics.cardTap()
                            WingspanDebug.logUi("Action bar tapped", "DRAW_CARDS")
                            actionDialog = WingspanActionDialog.DRAW_CARDS
                        },
                        testTag = "wingspan_draw_cards_action",
                        modifier = Modifier.weight(1f),
                    )
                }

                // Hand (bot & opponent hands stay face-down; the local human's hand is shown on their turn)
                val viewerCanSeeHand = !player.isBot && localTurnAuthorized
                val handHidden = !viewerCanSeeHand
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val rawHandHeader = if (handHidden) {
                        "${player.name} · ${strings.handHidden}"
                    } else {
                        strings.handLabel
                    }
                    Text(
                        text = if (isPersian) rawHandHeader else rawHandHeader.uppercase(),
                        color = WingspanTokens.accentGold(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (isPersian) 0.sp else 1.4.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = strings.cardsCountText(player.hand.size),
                        color = WingspanTokens.uiTextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(WingspanTokens.uiBorder.copy(alpha = 0.6f))
                    )
                    if (humanTurn) {
                        Text(
                            text = strings.playHint,
                            color = WingspanTokens.uiTextMuted,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (handHidden) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wingspan_hand_hidden"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            repeat(player.hand.size.coerceAtMost(5)) { index ->
                                WingspanCardBack(
                                    strings = strings,
                                    modifier = Modifier
                                        .width(88.dp)
                                        .height(124.dp)
                                        .testTag("wingspan_hand_card_back_$index"),
                                )
                            }
                        }
                        Text(
                            text = strings.handHiddenNote,
                            color = WingspanTokens.uiTextMuted,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                        )
                    }
                } else if (player.hand.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(WingspanTokens.uiSurface.copy(alpha = 0.6f))
                            .border(1.dp, WingspanTokens.uiBorder, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.t(
                                "Your hand is empty — take the Wetland action to draw birds.",
                                "دست شما خالی است — برای کشیدن پرنده کنش تالاب را انجام دهید."
                            ),
                            color = WingspanTokens.uiTextMuted,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        player.hand.forEachIndexed { handIndex, cardId ->
                            val card = WingspanCatalog.birdsById[cardId] ?: return@forEachIndexed
                            val playable = card.habitats.any { habitat ->
                                habitat in enabledHabitats &&
                                    player.rowCount(habitat) < WingspanRules.MAX_BIRDS_PER_HABITAT &&
                                    player.totalEggs() >= WingspanRules.eggCostForSlot(player.rowCount(habitat)) &&
                                    WingspanEngine.canAffordFood(player, card.foodCost, state.nectarEnabled)
                            }
                            WingspanBirdCard(
                                card = card,
                                strings = strings,
                                showPower = true,
                                onClick = if (humanTurn) ({
                                    haptics.cardTap()
                                    inspectedCardId = card.id
                                    WingspanDebug.logUi("Inspect hand card", "${card.id} (${card.nameEn})")
                                }) else null,
                                modifier = Modifier
                                    .width(132.dp)
                                    .height(196.dp)
                                    .testTag("wingspan_hand_card_$handIndex")
                                    .graphicsLayer { alpha = if (humanTurn && playable) 1f else if (humanTurn) 0.82f else 0.9f },
                            )
                        }
                    }
                }
                Spacer(Modifier.navigationBarsPadding().height(14.dp))
            }
        }

        // ---------------- Round change plaque ----------------
        val bannerRound = roundBanner
        val bannerResult = if (bannerRound != null) {
            state.roundGoalResults.lastOrNull { it.round == bannerRound - 1 }
        } else null
        if (bannerRound != null && !isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("wingspan_round_banner")
                    .background(WingspanArtPalette.C_55101B17)
                    .clickable { roundBanner = null },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(WingspanTokens.ForestDeep, WingspanTokens.Forest, WingspanTokens.TealDeep)
                            )
                        )
                        .border(2.dp, WingspanTokens.GoldBright, RoundedCornerShape(24.dp))
                        .padding(horizontal = 34.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "WINGSPAN",
                        color = WingspanTokens.GoldBright,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 2.4.sp,
                    )
                    Text(
                        text = strings.roundsLeftText(bannerRound),
                        color = WingspanArtPalette.C_FFFFF8E8,
                        fontFamily = WingspanTokens.displayFont(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                    )
                    Text(
                        text = strings.roundGoal(state.currentRoundGoal.type),
                        color = WingspanTokens.GoldPale,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (bannerResult != null) {
                        Text(
                            text = strings.roundGoalResultText(bannerRound - 1, strings.roundGoal(bannerResult.goal.type)),
                            color = WingspanArtPalette.C_FFE6D9C0,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 5.dp),
                        )
                        FlowRow(
                            modifier = Modifier.testTag("wingspan_round_banner_results"),
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            bannerResult.pointsByPlayer.entries.forEach { (pid, pts) ->
                                val pname = state.playerById(pid)?.name ?: pid
                                Text(
                                    text = "$pname +${strings.vpShort(pts)}",
                                    color = if (pts > 0) WingspanTokens.GoldBright else WingspanArtPalette.C_FFD9CEB9,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(WingspanArtPalette.C_33FFFFFF)
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------------- Dialogs ----------------
    inspectedCardId?.let { id ->
        val card = WingspanCatalog.birdsById[id]
        if (card != null && humanTurn) {
            WingspanBirdDetailDialog(
                card = card,
                state = state,
                player = player,
                strings = strings,
                onPlay = { habitat ->
                    haptics.milestoneConfirm()
                    WingspanDebug.logUi("Detail dialog play", "${card.id} -> $habitat")
                    viewModel.performAction(WingspanAction.PlayBird(card.id, habitat))
                    inspectedCardId = null
                },
                onDismiss = { inspectedCardId = null },
            )
        }
    }

    if (actionDialog != null && humanTurn) {
        when (actionDialog) {
            WingspanActionDialog.GAIN_FOOD -> WingspanGainFoodDialog(
                state = state,
                player = player,
                strings = strings,
                onConfirm = { action ->
                    viewModel.performAction(action)
                    actionDialog = null
                },
                onAuto = {
                    viewModel.performAction(WingspanAction.GainFood())
                    actionDialog = null
                },
                onDismiss = { actionDialog = null },
            )
            WingspanActionDialog.LAY_EGGS -> WingspanLayEggsDialog(
                state = state,
                player = player,
                strings = strings,
                onConfirm = { action ->
                    viewModel.performAction(action)
                    actionDialog = null
                },
                onDismiss = { actionDialog = null },
            )
            WingspanActionDialog.DRAW_CARDS -> WingspanDrawCardsDialog(
                state = state,
                player = player,
                strings = strings,
                onConfirm = { action ->
                    viewModel.performAction(action)
                    actionDialog = null
                },
                onDismiss = { actionDialog = null },
            )
            null -> Unit
        }
    }

    if (showRules) {
        WingspanRulesDialog(isPersian = isPersian, onDismiss = { showRules = false })
    }
    if (showLog) {
        WingspanLogDialog(state = state, strings = strings, onDismiss = { showLog = false })
    }
    if (showRivals) {
        WingspanRivalsDialog(
            state = state,
            scores = scoresById,
            strings = strings,
            onDismiss = { showRivals = false },
        )
    }
    if (showEnd && isGameOver) {
        WingspanEndGameDialog(
            state = state,
            scores = rankedScores,
            strings = strings,
            onPlayAgain = {
                showEnd = false
                viewModel.startMatch()
            },
            onExitToHub = {
                showEnd = false
                viewModel.leaveMatch()
                onExitToHub()
            },
            onDismiss = { showEnd = false },
        )
    }
    inspectedTrayCardId?.let { id ->
        val card = WingspanCatalog.birdsById[id]
        if (card != null && !isGameOver) {
            WingspanBirdDetailDialog(
                card = card,
                state = state,
                player = player,
                strings = strings,
                onPlay = {},
                onDismiss = { inspectedTrayCardId = null },
                allowPlay = false,
            )
        }
    }
    inspectedBoardCardId?.let { id ->
        val card = WingspanCatalog.birdsById[id]
        if (card != null) {
            WingspanBirdDetailDialog(
                card = card,
                state = state,
                player = player,
                strings = strings,
                onPlay = {},
                onDismiss = { inspectedBoardCardId = null },
                allowPlay = false,
            )
        }
    }
    if (showMatchMenu) {
        val modeLabel = when (uiState.playMode) {
            GuildPlayMode.PASS_AND_PLAY -> strings.t("Pass & Play", "نوبتی روی دستگاه")
            GuildPlayMode.NEARBY_LOCAL -> strings.t("Nearby P2P", "شبکه محلی")
            GuildPlayMode.ONLINE -> strings.t("Online Cloud", "آنلاین ابری")
        }
        GuildInGameMenuSheet(
            gameTitle = strings.appTitle,
            statusLabel = "${strings.roundsLeftText(state.round)} · ${strings.turnsLeftText((state.turnsPerPlayerThisRound - player.turnsTakenThisRound).coerceAtLeast(0))}",
            modeLabel = modeLabel,
            soundEnabled = soundEnabled,
            onToggleSound = { onToggleSound?.invoke() },
            onOpenRules = {
                showMatchMenu = false
                showRules = true
            },
            onLeaveTable = {
                showMatchMenu = false
                showLeaveConfirm = true
            },
            onDismiss = { showMatchMenu = false },
            showRoomChat = showRoomChat && onOpenOnlineChat != null,
            unreadChatCount = unreadChatCount,
            onOpenRoomChat = onOpenOnlineChat?.let { openChat ->
                {
                    showMatchMenu = false
                    openChat()
                }
            },
            gameActions = listOf(
                GuildMenuActionItem(
                    id = "wingspan_log",
                    title = strings.matchLog,
                    subtitle = strings.t("Chronicle of this expedition's turns and powers", "رویدادنامه نوبت‌ها و قدرت‌های این سفر"),
                    icon = Icons.Default.History,
                    onClick = {
                        WingspanDebug.logUi("Open expedition log")
                        showMatchMenu = false
                        showLog = true
                    },
                ),
                GuildMenuActionItem(
                    id = "wingspan_rivals",
                    title = strings.rivalTables,
                    subtitle = strings.t("Compare every player's board and hidden bonus", "مقایسه تخته بازیکنان و کارت امتیاز"),
                    icon = Icons.Default.Groups,
                    onClick = {
                        WingspanDebug.logUi("Open rivals sheet")
                        showMatchMenu = false
                        showRivals = true
                    },
                ),
            ),
        )
    }
    if (showLeaveConfirm) {
        val hostCanTerminate = (uiState.isOnline || uiState.isNearby) && isCurrentUserHost && onTerminateHostMatch != null
        if (hostCanTerminate) {
            HostLeaveOrTerminateDialog(
                isPersian = isPersian,
                isOnline = uiState.isOnline,
                onTerminateGame = {
                    showLeaveConfirm = false
                    onTerminateHostMatch?.invoke() ?: run {
                        viewModel.leaveMatch()
                        onExitToHub()
                    }
                },
                onLeaveKeepOpen = if (uiState.isOnline && onLeaveKeepOpen != null) {
                    {
                        showLeaveConfirm = false
                        onLeaveKeepOpen()
                    }
                } else {
                    null
                },
                onStay = { showLeaveConfirm = false },
            )
        } else {
            LeaveTableConfirmDialog(
                title = strings.t("Leave the expedition?", "سفر را رها می‌کنید؟"),
                body = strings.t(
                    "Progress in this match will be lost. Your table settings stay saved for the next expedition.",
                    "پیشرفت این بازی از بین می‌رود. تنظیمات میز برای سفر بعدی حفظ می‌شود.",
                ),
                leaveLabel = strings.leaveTable,
                stayLabel = strings.cancel,
                onLeave = {
                    showLeaveConfirm = false
                    viewModel.leaveMatch()
                    onExitToHub()
                },
                onStay = { showLeaveConfirm = false },
            )
        }
    }
    uiState.handoffPlayerName?.let { nextHumanName ->
        GuildEdgeToEdgeDialog(
            onDismissRequest = {},
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            scrimColor = WingspanTokens.uiBackground,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 380.dp)
                    .testTag("wingspan_handoff_dialog"),
                shape = RoundedCornerShape(24.dp),
                color = WingspanTokens.uiSurface,
                border = BorderStroke(1.4.dp, WingspanTokens.uiGoldBorder),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.t("PASS THE DEVICE", "دستگاه را بدهید به"),
                        color = WingspanTokens.accentGold(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 1.4.sp,
                    )
                    Text(
                        text = nextHumanName,
                        color = WingspanTokens.uiTextPrimary,
                        fontFamily = WingspanTokens.displayFont(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = strings.t(
                            "Cards stay hidden until you are ready.",
                            "کارت‌ها تا وقتی آماده شوید پنهان می‌مانند."
                        ),
                        color = WingspanTokens.uiTextMuted,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                    )
                    WingspanPrimaryButton(
                        text = strings.t("I'm Ready", "آماده‌ام"),
                        onClick = viewModel::dismissHandoff,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wingspan_handoff_ready_btn"),
                    )
                }
            }
        }
    }

    if (showDebugPanel && WingspanDebug.isDebugBuild) {
        WingspanDebugPanelDialog(
            uiState = uiState,
            viewModel = viewModel,
            initialTab = debugInitialTab,
            onClose = { showDebugPanel = false },
        )
    }
}

@Composable
private fun TurnBanner(
    state: com.example.games.wingspan.model.WingspanMatchState,
    player: com.example.games.wingspan.model.WingspanPlayer,
    strings: WingspanStrings,
    isBotThinking: Boolean,
    isGameOver: Boolean,
    debugAutoPlay: Boolean,
    turnsLeft: Int,
    canActLocally: Boolean = true,
    playerScoreTotal: Int? = null,
    leadStatus: String? = null,
    onLogClick: () -> Unit = {},
) {
    val shape = RoundedCornerShape(15.dp)
    val playerColor = Color(player.colorHex)
    val accentGold = WingspanTokens.accentGold()
    val positive = WingspanTokens.positiveText()
    val teal = WingspanTokens.tealText()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (isGameOver) WingspanTokens.GoldPale.copy(alpha = 0.45f)
                else WingspanTokens.uiSurface.copy(alpha = 0.92f)
            )
            .border(1.1.dp, if (player.isBot) teal.copy(alpha = 0.65f) else WingspanTokens.GoldBright.copy(alpha = 0.8f), shape)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(playerColor)
                    .border(1.dp, WingspanTokens.GoldBright.copy(alpha = 0.8f), CircleShape),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        isGameOver -> strings.expeditionComplete
                        debugAutoPlay -> "${player.name} · ${strings.t("Auto-playing", "پخش خودکار")}"
                        isBotThinking || player.isBot -> "${player.name} · ${strings.botThinking}"
                        else -> strings.playerTurnText(player.name)
                    },
                    color = WingspanTokens.uiTextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subline = buildList {
                    add(strings.turnsLeftText(turnsLeft))
                    add(strings.birdsCountText(player.totalBirds()))
                    if (playerScoreTotal != null) add(strings.vpShort(playerScoreTotal))
                    if (!leadStatus.isNullOrBlank()) add(leadStatus)
                }.joinToString(" · ")
                Text(
                    text = subline,
                    color = WingspanTokens.uiTextMuted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                isGameOver -> Text(
                    text = strings.t("FINAL", "پایان"),
                    color = accentGold,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentGold.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                isBotThinking -> CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = accentGold,
                )
                else -> {
                    val isOtherHuman = !debugAutoPlay && !player.isBot && !canActLocally
                    val badgeColor = when {
                        debugAutoPlay || player.isBot -> teal
                        isOtherHuman -> WingspanTokens.uiTextMuted
                        else -> positive
                    }
                    Text(
                        text = when {
                            debugAutoPlay -> strings.t("AUTO", "خودکار")
                            player.isBot -> strings.t("BOT", "ربات")
                            isOtherHuman -> strings.t("WAITING", "در انتظار")
                            else -> strings.t("YOUR TURN", "نوبت شما")
                        },
                        color = badgeColor,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(badgeColor.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        val lastEntry = state.log.lastOrNull()
        if (lastEntry != null) {
            val prevEntry = state.log.getOrNull(state.log.lastIndex - 1)
            val actionPrefix = if (
                lastEntry.tone == com.example.games.wingspan.model.LogTone.POWER &&
                prevEntry != null &&
                prevEntry.actorName == lastEntry.actorName &&
                prevEntry.round == lastEntry.round &&
                prevEntry.tone != com.example.games.wingspan.model.LogTone.POWER
            ) {
                prevEntry
            } else {
                null
            }
            val toneColor = when (lastEntry.tone) {
                com.example.games.wingspan.model.LogTone.POWER -> WingspanTokens.dangerText()
                com.example.games.wingspan.model.LogTone.ROUND -> teal
                com.example.games.wingspan.model.LogTone.ACTION -> positive
                com.example.games.wingspan.model.LogTone.SCORING -> accentGold
                else -> WingspanTokens.uiTextMuted
            }
            fun localized(entry: com.example.games.wingspan.model.WingspanLogEntry): String =
                if (strings.isPersian && entry.messageFa.isNotBlank()) entry.messageFa else entry.messageEn
            val message = listOfNotNull(actionPrefix, lastEntry).joinToString(" · ") { localized(it) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(toneColor.copy(alpha = 0.08f))
                    .testTag("wingspan_last_action")
                    .clickable(onClick = onLogClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(toneColor),
                )
                Text(
                    text = "${lastEntry.actorName} · $message",
                    color = WingspanTokens.uiTextPrimary,
                    fontSize = 10.sp,
                    lineHeight = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = strings.t("LOG", "دفتر"),
                    color = accentGold,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                )
            }
        }
    }
}

@Composable
private fun FeedbackBar(
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit,
) {
    val accent = if (isError) WingspanTokens.dangerText() else WingspanTokens.positiveText()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(13.dp))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MatchActionButton(
    habitat: Habitat,
    title: String,
    detail: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val actionStart = WingspanTokens.habitatActionStart(habitat)
    val actionEnd = WingspanTokens.habitatActionEnd(habitat)
    val shape = RoundedCornerShape(15.dp)
    Column(
        modifier = modifier
            .heightIn(min = 72.dp)
            .testTag(testTag)
            .clip(shape)
            .background(
                if (enabled) Brush.verticalGradient(listOf(actionStart, actionEnd))
                else Brush.verticalGradient(listOf(WingspanArtPalette.C_FF8C8578, WingspanArtPalette.C_FF6E685E))
            )
            .border(
                1.dp,
                if (enabled) WingspanArtPalette.C_FFFFF2D2.copy(alpha = 0.7f) else WingspanArtPalette.C_33FFFFFF,
                shape,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        WingspanHabitatBadge(habitat = habitat, size = 24.dp)
        Text(
            text = title,
            color = WingspanArtPalette.C_FFFFF9EC,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = detail,
            color = WingspanArtPalette.C_FFFFF4DF.copy(alpha = 0.85f),
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private fun actionDetail(habitat: Habitat, count: Int, strings: WingspanStrings): String = when (habitat) {
    Habitat.FOREST -> if (count == 1) strings.t("Take 1 die", "۱ تاس") else strings.t("Take $count dice", "${strings.digits(count)} تاس")
    Habitat.GRASSLAND -> if (count == 1) strings.t("Lay 1 egg", "۱ تخم") else strings.t("Lay $count eggs", "${strings.digits(count)} تخم")
    Habitat.WETLAND -> if (count == 1) strings.t("Draw 1 card", "۱ کارت") else strings.t("Draw $count cards", "${strings.digits(count)} کارت")
}
