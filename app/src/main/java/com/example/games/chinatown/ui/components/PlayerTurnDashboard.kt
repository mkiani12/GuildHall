package com.example.games.chinatown.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.BotChipTag
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.OnBurnishedGold
import com.example.core.theme.WarmSepiaSubtext
import com.example.core.theme.clanColor
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState

/**
 * Top-of-screen player dashboard showing every family's circular clan avatar,
 * total cash indicator, phase-ready badge, and an unmistakable animated gold
 * active-turn spotlight so players always know whose turn is underway.
 */
@Composable
fun PlayerTurnDashboard(
    gameState: GameState,
    viewingPlayer: PlayerState,
    onSwitchPassAndPlayPlayer: (String) -> Unit,
    canReplaceWithBot: Boolean = false,
    onReplacePlayerWithBot: (String) -> Unit = {},
    friendUids: Set<String> = emptySet(),
    pendingFriendUids: Set<String> = emptySet(),
    blockedUids: Set<String> = emptySet(),
    onSendFriendRequest: (uid: String, name: String, avatarId: Int) -> Unit = { _, _, _ -> },
    onViewPlayerProfile: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val phase = gameState.phaseEnum()
    val listState = rememberLazyListState()

    val activeTurnPlayerId = remember(
        gameState.mode,
        gameState.activeTurnPlayerIndex,
        gameState.players,
        viewingPlayer.id,
    ) {
        if (gameState.modeEnum() == GameMode.PASS_AND_PLAY) {
            viewingPlayer.id
        } else {
            gameState.players.getOrNull(gameState.activeTurnPlayerIndex)?.id ?: viewingPlayer.id
        }
    }

    val canDirectSwitchSeat = gameState.modeEnum() == GameMode.PASS_AND_PLAY && phase == GamePhase.TRADE
    var inspectedPlayerId by remember { mutableStateOf<String?>(null) }

    // Keep the active turn player centered/visible whenever the turn advances
    LaunchedEffect(activeTurnPlayerId, gameState.players.size) {
        val activeIdx = gameState.players.indexOfFirst { it.id == activeTurnPlayerId }
        if (activeIdx >= 0) {
            listState.animateScrollToItem(activeIdx)
        }
    }

    // Clear quick-inspect drawer when phase changes
    LaunchedEffect(phase) {
        inspectedPlayerId = null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("player_dashboard_row"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(
                items = gameState.players,
                key = { it.id },
            ) { player ->
                val isActiveTurn = player.id == activeTurnPlayerId
                val isLocalViewer = player.id == viewingPlayer.id
                val isPhaseDone = isPlayerDoneInPhase(player, phase)
                val projectedIncome = remember(gameState.boardLots, player.id) {
                    ChinatownEngine.projectedIncomeForPlayer(gameState, player.id)
                }

                PlayerDashboardSeatCard(
                    player = player,
                    isActiveTurn = isActiveTurn,
                    isLocalViewer = isLocalViewer,
                    isPhaseDone = isPhaseDone,
                    isInspected = inspectedPlayerId == player.id,
                    projectedIncome = projectedIncome,
                    onClick = {
                        haptics.cardTap()
                        if (canDirectSwitchSeat && !isActiveTurn) {
                            inspectedPlayerId = null
                            onSwitchPassAndPlayPlayer(player.id)
                        } else {
                            inspectedPlayerId = if (inspectedPlayerId == player.id) null else player.id
                        }
                    },
                )
            }
        }

        // Optional compact portfolio quick-inspect strip when a player avatar is tapped
        val inspectedPlayer = inspectedPlayerId?.let { id -> gameState.playerById(id) }
        AnimatedVisibility(
            visible = inspectedPlayer != null,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            inspectedPlayer?.let { player ->
                val lotCount = remember(gameState.boardLots, player.id) {
                    ChinatownEngine.ownedLotsForPlayer(gameState, player.id).size
                }
                val projected = remember(gameState.boardLots, player.id) {
                    ChinatownEngine.projectedIncomeForPlayer(gameState, player.id)
                }
                val canHandOffThisPlayer = canReplaceWithBot &&
                    !player.isBot &&
                    gameState.players.count { !it.isBot } > 1
                val isOnlineHumanRival = gameState.modeEnum() == GameMode.ONLINE &&
                    !player.isBot &&
                    player.id != viewingPlayer.id
                PlayerQuickInspectStrip(
                    player = player,
                    lotCount = lotCount,
                    projectedIncome = projected,
                    isActiveTurn = player.id == activeTurnPlayerId,
                    canHandOffToBot = canHandOffThisPlayer,
                    showOnlineSocialActions = isOnlineHumanRival,
                    isAlreadyFriend = player.id in friendUids,
                    isFriendRequestPending = player.id in pendingFriendUids,
                    isBlocked = player.id in blockedUids,
                    onSendFriendRequest = {
                        haptics.milestoneConfirm()
                        onSendFriendRequest(player.id, player.name, player.avatarId)
                    },
                    onViewProfile = {
                        haptics.cardTap()
                        onViewPlayerProfile(player.id)
                    },
                    onHandOffToBot = {
                        haptics.milestoneConfirm()
                        onReplacePlayerWithBot(player.id)
                        inspectedPlayerId = null
                    },
                    onDismiss = {
                        haptics.cardTap()
                        inspectedPlayerId = null
                    },
                )
            }
        }
    }
}

@Composable
private fun PlayerDashboardSeatCard(
    player: PlayerState,
    isActiveTurn: Boolean,
    isLocalViewer: Boolean,
    isPhaseDone: Boolean,
    isInspected: Boolean,
    projectedIncome: Int,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val baseClanColor = clanColor(player.colorIndex)

    val borderColor by animateColorAsState(
        targetValue = when {
            isActiveTurn -> BurnishedGoldBright
            isInspected -> BurnishedGold
            else -> Color(0xFF4A352D)
        },
        animationSpec = tween(220),
        label = "seatBorderColor",
    )

    val borderWidth by animateDpAsState(
        targetValue = if (isActiveTurn) 1.75.dp else 1.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "seatBorderWidth",
    )

    val cardBrush = remember(isActiveTurn, baseClanColor) {
        if (isActiveTurn) {
            Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF421A17),
                    Color(0xFF2D1916),
                )
            )
        } else {
            Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF281D1A),
                    Color(0xFF221816),
                )
            )
        }
    }

    val accessibilityLabel = buildString {
        append(player.name)
        append(", ")
        append(strings.formatUsd(player.cash))
        if (isActiveTurn) {
            append(", ")
            append(strings.activeTurnBadge)
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (isActiveTurn) 5.dp else 0.dp,
        modifier = Modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(cardBrush)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilityLabel
            }
            .testTag("player_dash_card_${player.id}"),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (isActiveTurn) 10.dp else 8.dp,
                vertical = 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Circular Pixel-Art Avatar with Active Turn Halo, Bot Tag & Done Check
            CircularPlayerAvatar(
                avatarId = player.avatarId,
                clanColor = baseClanColor,
                size = if (isActiveTurn) 38.dp else 34.dp,
                isActiveTurn = isActiveTurn,
                isBot = player.isBot,
                isPhaseDone = isPhaseDone,
            )

            // Name + Active/You tag + Total Cash Indicator
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (isActiveTurn) 12.5.sp else 11.5.sp,
                            fontWeight = if (isActiveTurn) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = if (isActiveTurn) IvoryCardSurface else WarmSepiaSubtext,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (isActiveTurn) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BurnishedGoldBright,
                            modifier = Modifier.testTag("player_dash_active_badge"),
                        ) {
                            Text(
                                text = strings.activeTurnBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.4.sp,
                                ),
                                color = OnBurnishedGold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                maxLines = 1,
                            )
                        }
                    } else if (isLocalViewer) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = LacquerRed.copy(alpha = 0.85f),
                        ) {
                            Text(
                                text = strings.yourSeatBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = IvoryCardSurface,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Total Cash Indicator Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = if (isActiveTurn) BurnishedGoldBright else BurnishedGold,
                            modifier = Modifier.size(12.dp),
                        )
                        AnimatedContent(
                            targetState = player.cash,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "playerCashCounter",
                        ) { cashValue ->
                            Text(
                                text = strings.formatUsd(cashValue),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = if (isActiveTurn) 12.sp else 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (isActiveTurn) BurnishedGoldBright else Color(0xFFE5C478),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    if (isActiveTurn && projectedIncome > 0) {
                        Text(
                            text = "+${strings.formatShortUsd(projectedIncome)}${strings.perYearSuffix}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color(0xFF7BE0B8),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularPlayerAvatar(
    avatarId: Int,
    clanColor: Color,
    size: Dp,
    isActiveTurn: Boolean,
    isBot: Boolean,
    isPhaseDone: Boolean,
) {
    val pulseTransition = rememberInfiniteTransition(label = "activeAvatarPulse")
    val haloAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "haloAlpha",
    )

    val outerSize = size + 6.dp

    Box(
        modifier = Modifier.size(outerSize),
        contentAlignment = Alignment.Center,
    ) {
        if (isActiveTurn) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val coinRadius = (size.toPx() / 2f)
                drawCircle(
                    color = BurnishedGoldBright.copy(alpha = haloAlpha * 0.38f),
                    radius = coinRadius + 3.dp.toPx(),
                    center = center,
                )
                drawCircle(
                    color = BurnishedGoldBright.copy(alpha = haloAlpha),
                    radius = coinRadius + 1.8.dp.toPx(),
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        PixelAvatarMedallion(
            avatarId = avatarId,
            ringColor = clanColor,
            size = size,
            isActive = isActiveTurn,
            isBot = isBot,
            isPhaseDone = isPhaseDone,
        )

        if (isActiveTurn) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(BurnishedGoldBright),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = OnBurnishedGold,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }
}

@Composable
private fun PlayerQuickInspectStrip(
    player: PlayerState,
    lotCount: Int,
    projectedIncome: Int,
    isActiveTurn: Boolean,
    canHandOffToBot: Boolean,
    showOnlineSocialActions: Boolean = false,
    isAlreadyFriend: Boolean = false,
    isFriendRequestPending: Boolean = false,
    isBlocked: Boolean = false,
    onSendFriendRequest: () -> Unit = {},
    onViewProfile: () -> Unit = {},
    onHandOffToBot: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF2B1E1B),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_quick_inspect_strip"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (showOnlineSocialActions) {
                            Modifier.clickable(onClick = onViewProfile)
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = clanColor(player.colorIndex),
                    size = 34.dp,
                    isBot = player.isBot,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${player.name} · ${strings.clanName(player.colorIndex)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = IvoryCardSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (player.isBot) {
                            BotChipTag()
                        } else if (isActiveTurn) {
                            Text(
                                text = "• ${strings.activeTurnBadge}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BurnishedGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickStatItem(
                            icon = Icons.Default.TrendingUp,
                            text = "+${strings.formatUsd(projectedIncome)}${strings.perYearSuffix}",
                            tint = Color(0xFF7BE0B8),
                        )
                        QuickStatItem(
                            icon = Icons.Default.GridView,
                            text = "${strings.digits(lotCount)} ${strings.plotsUnit}",
                            tint = WarmSepiaSubtext,
                        )
                        QuickStatItem(
                            icon = Icons.Default.Storefront,
                            text = "${strings.digits(player.shopHand.size)} ${strings.shopTilesUnit}",
                            tint = BurnishedGoldBright,
                        )
                    }
                }
            }
            if (showOnlineSocialActions && !isBlocked) {
                if (!isAlreadyFriend && !isFriendRequestPending) {
                    Surface(
                        onClick = onSendFriendRequest,
                        shape = RoundedCornerShape(8.dp),
                        color = ImperialJade,
                        border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.8f)),
                        modifier = Modifier.testTag("chinatown_roster_add_friend_${player.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = if (strings.isPersian) "افزودن دوست" else "Add Friend",
                                tint = IvoryCardSurface,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (strings.isPersian) "دوست" else "Add",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = IvoryCardSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                } else if (isFriendRequestPending) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BurnishedGold.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = if (strings.isPersian) "ارسال شد" else "Pending",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = BurnishedGoldBright,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onViewProfile,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("chinatown_roster_profile_${player.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = if (strings.isPersian) "مشاهده پروفایل" else "View Profile",
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (canHandOffToBot) {
                Surface(
                    onClick = onHandOffToBot,
                    shape = RoundedCornerShape(8.dp),
                    color = LacquerRed,
                    border = BorderStroke(1.dp, BurnishedGoldBright),
                    modifier = Modifier.testTag("replace_bot_${player.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = strings.replaceWithBotButton,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = strings.replaceWithBotButton,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = IvoryCardSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = strings.closeLabel,
                    tint = WarmSepiaSubtext,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickStatItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = tint,
            maxLines = 1,
        )
    }
}

private fun isPlayerDoneInPhase(player: PlayerState, phase: GamePhase): Boolean = when (phase) {
    GamePhase.DEAL_LOTS -> player.lotSelectionDone
    GamePhase.DRAW_SHOPS -> player.shopsDrawnThisYear
    GamePhase.TRADE -> player.doneTrading
    GamePhase.BUILD -> player.doneBuilding
    GamePhase.INCOME, GamePhase.GAME_OVER -> false
}

private fun extractMonogram(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
        else -> parts[0].take(2).uppercase()
    }
}
