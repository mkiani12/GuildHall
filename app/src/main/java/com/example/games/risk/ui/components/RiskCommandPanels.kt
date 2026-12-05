package com.example.games.risk.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LacquerRedDark
import com.example.core.theme.MahoganyInk
import com.example.core.ui.LiveBeaconDot
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskAllianceProposal
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskCardType
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskDiplomacyEvent
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskPlayerState
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.riskFactionColor
import com.example.games.risk.ui.riskFactionName
import com.example.games.risk.viewmodel.RiskUiState
import kotlin.math.roundToInt

/**
 * Compact gilded war-room top HUD bar.
 * In [compactLandscape] mode (used on the horizontal Risk war table), merges commander identity,
 * quick-action pills (Cards, Mission, Continents, Chronicle Log), and utility buttons into one
 * slim, zero-overlap row so maximum vertical height is dedicated to the world map.
 */
@Composable
fun RiskTopWarHud(
    state: RiskGameState,
    strings: RiskStringBundle,
    viewingPlayer: RiskPlayerState?,
    soundEnabled: Boolean,
    isOnlineMatch: Boolean,
    unreadChatCount: Int,
    onToggleSound: () -> Unit,
    onOpenCards: () -> Unit,
    onOpenMission: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenBattleLog: () -> Unit,
    onOpenRoomChat: () -> Unit,
    onExitMatch: () -> Unit,
    compactLandscape: Boolean = false,
    isBattleLogExpanded: Boolean = false,
    onOpenCommanders: () -> Unit = {},
    onOpenObjectives: () -> Unit = {},
    showOtherPlayersDiceRolls: Boolean = true,
    onToggleOtherPlayersDiceRolls: () -> Unit = {},
) {
    val active = state.activePlayer()
    val factionColor = active?.let { riskFactionColor(it.colorIndex) } ?: BurnishedGold
    val myCardsCount = viewingPlayer?.cards?.size ?: active?.cards?.size ?: 0
    val mustTradeCards = !state.isRevisedMode() && myCardsCount >= RiskEngine.MAX_HAND_BEFORE_FORCED_TRADE
    val reconnectingCount = state.players.count { !it.isEliminated && !it.isBot && it.disconnectedAtEpochMs != null }
    val incomingProposalsCount = if (viewingPlayer != null && !viewingPlayer.isBot) {
        state.allianceProposals.count { it.toPlayerId == viewingPlayer.id }
    } else 0
    val claimableObjCount = if (state.isRevisedMode() && viewingPlayer != null && active?.id == viewingPlayer.id && !viewingPlayer.isBot) {
        RiskEngine.claimableObjectivesFor(state, viewingPlayer.id).size
    } else 0
    val myObjectivesCount = viewingPlayer?.claimedObjectiveIds?.size ?: 0

    Surface(
        color = MahoganyInk,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (compactLandscape) {
            // Single sleek horizontal row for immersive full-screen landscape war table
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .displayCutoutPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = onExitMatch,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("risk_exit_match_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Exit",
                        tint = IvoryCardSurface,
                    )
                }

                if (active != null) {
                    PixelAvatarMedallion(
                        avatarId = active.avatarId,
                        ringColor = factionColor,
                        size = 32.dp,
                    )
                    Column(
                        modifier = Modifier.widthIn(min = 110.dp, max = 210.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = active.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = factionColor,
                            ) {
                                Text(
                                    text = riskFactionName(active.colorIndex, strings.isPersian),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(
                            text = "${strings.turnLabel} ${strings.digits(state.turnNumber)} · ${strings.phaseLabel(state.phaseEnum())} · ${strings.digits(RiskEngine.territoryCountFor(state, active.id))} ${strings.territoriesLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = BurnishedGoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Horizontally scrollable quick-action pills occupying remaining horizontal space
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudPillChip(
                        icon = Icons.Default.Style,
                        label = "${strings.cardsLabel} (${strings.digits(myCardsCount)})",
                        highlighted = mustTradeCards,
                        accent = if (mustTradeCards) LacquerRed else BurnishedGold,
                        onClick = onOpenCards,
                        testTag = "risk_hud_cards_btn",
                    )
                    if (state.isRevisedMode()) {
                        HudPillChip(
                            icon = Icons.Default.EmojiEvents,
                            label = if (claimableObjCount > 0) {
                                "${strings.objectivesLabel} (${strings.digits(myObjectivesCount)}/3 · +${strings.digits(claimableObjCount)}!)"
                            } else {
                                "${strings.objectivesLabel} (${strings.digits(myObjectivesCount)}/3)"
                            },
                            highlighted = claimableObjCount > 0,
                            accent = if (claimableObjCount > 0) ImperialJade else BurnishedGoldBright,
                            onClick = onOpenObjectives,
                            testTag = "risk_hud_objectives_btn",
                        )
                    } else if (state.victoryModeEnum() == RiskVictoryMode.SECRET_MISSIONS) {
                        HudPillChip(
                            icon = Icons.Default.MilitaryTech,
                            label = strings.missionLabel,
                            highlighted = false,
                            accent = BurnishedGoldBright,
                            onClick = onOpenMission,
                            testTag = "risk_hud_mission_btn",
                        )
                    }
                    HudPillChip(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        label = strings.continentsLabel,
                        highlighted = false,
                        accent = ImperialJade,
                        onClick = onOpenRules,
                        testTag = "risk_hud_rules_btn",
                    )
                    HudPillChip(
                        icon = Icons.Default.Groups,
                        label = when {
                            reconnectingCount > 0 -> "${strings.commandersRosterBtn} (${strings.digits(reconnectingCount)}!)"
                            incomingProposalsCount > 0 -> "${strings.commandersRosterBtn} (${strings.digits(state.players.count { !it.isEliminated })} · +${strings.digits(incomingProposalsCount)})"
                            else -> "${strings.commandersRosterBtn} (${strings.digits(state.players.count { !it.isEliminated })})"
                        },
                        highlighted = reconnectingCount > 0 || incomingProposalsCount > 0,
                        accent = when {
                            reconnectingCount > 0 -> BurnishedGoldBright
                            incomingProposalsCount > 0 -> ImperialJade
                            else -> Color(0xFFD2B48C)
                        },
                        activeContainerColor = if (incomingProposalsCount > 0 && reconnectingCount == 0) ImperialJade else LacquerRed,
                        onClick = onOpenCommanders,
                        testTag = "risk_hud_commanders_btn",
                    )
                    HudPillChip(
                        icon = Icons.Default.History,
                        label = "${strings.battleLogLabel} (${strings.digits(state.battleLog.size)})",
                        highlighted = isBattleLogExpanded,
                        accent = if (isBattleLogExpanded) BurnishedGoldBright else Color(0xFFB5A38F),
                        onClick = onOpenBattleLog,
                        testTag = "risk_hud_log_btn",
                    )
                }

                if (isOnlineMatch) {
                    OnlineChatHudButton(
                        unreadChatCount = unreadChatCount,
                        strings = strings,
                        onOpenRoomChat = onOpenRoomChat,
                    )
                }

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("risk_sound_toggle_btn"),
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Sound",
                        tint = IvoryCardSurface.copy(alpha = 0.88f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else {
            // Two-row portrait fallback layout
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .displayCutoutPadding()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onExitMatch,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("risk_exit_match_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit",
                            tint = IvoryCardSurface,
                        )
                    }

                    if (active != null) {
                        PixelAvatarMedallion(
                            avatarId = active.avatarId,
                            ringColor = factionColor,
                            size = 34.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = active.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = factionColor,
                                ) {
                                    Text(
                                        text = riskFactionName(active.colorIndex, strings.isPersian),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = IvoryCardSurface,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            Text(
                                text = "${strings.turnLabel} ${strings.digits(state.turnNumber)} · ${strings.phaseLabel(state.phaseEnum())} · ${strings.digits(RiskEngine.territoryCountFor(state, active.id))} ${strings.territoriesLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BurnishedGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }

                    if (isOnlineMatch) {
                        OnlineChatHudButton(
                            unreadChatCount = unreadChatCount,
                            strings = strings,
                            onOpenRoomChat = onOpenRoomChat,
                        )
                    }

                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("risk_sound_toggle_btn"),
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Sound",
                            tint = IvoryCardSurface.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudPillChip(
                        icon = Icons.Default.Style,
                        label = "${strings.cardsLabel} (${strings.digits(myCardsCount)})",
                        highlighted = mustTradeCards,
                        accent = if (mustTradeCards) LacquerRed else BurnishedGold,
                        onClick = onOpenCards,
                        testTag = "risk_hud_cards_btn",
                    )
                    if (state.isRevisedMode()) {
                        HudPillChip(
                            icon = Icons.Default.EmojiEvents,
                            label = "${strings.objectivesLabel} (${strings.digits(myObjectivesCount)}/3)",
                            highlighted = claimableObjCount > 0,
                            accent = if (claimableObjCount > 0) ImperialJade else BurnishedGoldBright,
                            onClick = onOpenObjectives,
                            testTag = "risk_hud_objectives_btn",
                        )
                    } else if (state.victoryModeEnum() == RiskVictoryMode.SECRET_MISSIONS) {
                        HudPillChip(
                            icon = Icons.Default.MilitaryTech,
                            label = strings.missionLabel,
                            highlighted = false,
                            accent = BurnishedGoldBright,
                            onClick = onOpenMission,
                            testTag = "risk_hud_mission_btn",
                        )
                    }
                    HudPillChip(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        label = strings.continentsLabel,
                        highlighted = false,
                        accent = ImperialJade,
                        onClick = onOpenRules,
                        testTag = "risk_hud_rules_btn",
                    )
                    HudPillChip(
                        icon = Icons.Default.Groups,
                        label = if (incomingProposalsCount > 0) {
                            "${strings.commandersRosterBtn} (+${strings.digits(incomingProposalsCount)})"
                        } else {
                            strings.commandersRosterBtn
                        },
                        highlighted = reconnectingCount > 0 || incomingProposalsCount > 0,
                        accent = when {
                            reconnectingCount > 0 -> BurnishedGoldBright
                            incomingProposalsCount > 0 -> ImperialJade
                            else -> Color(0xFFD2B48C)
                        },
                        activeContainerColor = if (incomingProposalsCount > 0 && reconnectingCount == 0) ImperialJade else LacquerRed,
                        onClick = onOpenCommanders,
                        testTag = "risk_hud_commanders_btn",
                    )
                    HudPillChip(
                        icon = Icons.Default.History,
                        label = strings.battleLogLabel,
                        highlighted = isBattleLogExpanded,
                        accent = Color(0xFF9E8D7B),
                        onClick = onOpenBattleLog,
                        testTag = "risk_hud_log_btn",
                    )
                }
            }
        }
    }
}

@Composable
private fun OnlineChatHudButton(
    unreadChatCount: Int,
    strings: RiskStringBundle,
    onOpenRoomChat: () -> Unit,
) {
    Box {
        IconButton(
            onClick = onOpenRoomChat,
            modifier = Modifier
                .size(48.dp)
                .testTag("risk_open_room_chat_btn"),
        ) {
            Icon(
                imageVector = Icons.Default.Forum,
                contentDescription = "Room Chat",
                tint = BurnishedGoldBright,
                modifier = Modifier.size(20.dp),
            )
        }
        if (unreadChatCount > 0) {
            Surface(
                shape = CircleShape,
                color = LacquerRed,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(16.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.digits(unreadChatCount.coerceAtMost(9)),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun HudPillChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    activeContainerColor: Color = LacquerRed,
    iconContentDescription: String? = null,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (highlighted) activeContainerColor else Color(0xFF2D211D),
        border = BorderStroke(1.dp, if (highlighted) BurnishedGoldBright else accent.copy(alpha = 0.65f)),
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = iconContentDescription,
                tint = if (highlighted) IvoryCardSurface else accent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (highlighted) IvoryCardSurface else IvoryCardSurface.copy(alpha = 0.85f),
                maxLines = 1,
            )
        }
    }
}

/**
 * Collapsible Right-Hand Tactical Command Dock for horizontal landscape Risk matches.
 * Keeps all Reinforce, Attack/Dice, Occupy, and Fortify controls vertically scrollable, cleanly
 * spaced, and dismissible at any moment via its header collapse button.
 */
@Composable
fun RiskSideCommandDock(
    uiState: RiskUiState,
    state: RiskGameState,
    strings: RiskStringBundle,
    canLocalAct: Boolean,
    onCollapseDock: () -> Unit,
    onSetDeployBatch: (Int) -> Unit,
    onUndoLastReinforce: () -> Unit,
    onUndoAllReinforce: () -> Unit,
    onConfirmReinforce: () -> Unit,
    onOpenCards: () -> Unit,
    onSelectAttackDice: (Int) -> Unit,
    onRollAttack: () -> Unit,
    onAutoBlitz: (Int) -> Unit,
    onAutoBlitzWithRounds: (stopAtArmies: Int, maxRounds: Int?) -> Unit = { stopAt, _ -> onAutoBlitz(stopAt) },
    onConfirmOccupy: (Int) -> Unit,
    onEndAttack: () -> Unit,
    onConfirmFortify: (Int) -> Unit,
    onSkipFortify: () -> Unit,
    onClearSelection: () -> Unit,
    onOpenObjectives: () -> Unit = {},
    onSkipStartingManeuver: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val phase = state.phaseEnum()
    val active = state.activePlayer()
    val factionColor = active?.let { riskFactionColor(it.colorIndex) } ?: BurnishedGold

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
        modifier = modifier
            .widthIn(min = 278.dp, max = 318.dp)
            .fillMaxHeight()
            .testTag("risk_bottom_command_dock"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            // Sleek Dock Header with Phase Pill & Collapse Chevron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(factionColor),
                    )
                    Text(
                        text = strings.phaseLabel(phase),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onCollapseDock,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("risk_dock_collapse_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = if (strings.isPersian) "جمع کردن پنل" else "Collapse Panel",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(color = BurnishedGold.copy(alpha = 0.4f))

            // Streamlined 3-Step Phase Stepper & Dynamic Contextual Micro-Hint
            RiskPhaseStepperAndMicroHint(
                uiState = uiState,
                state = state,
                strings = strings,
                canLocalAct = canLocalAct,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                RiskCommandPhaseBody(
                    uiState = uiState,
                    state = state,
                    strings = strings,
                    canLocalAct = canLocalAct,
                    onSetDeployBatch = onSetDeployBatch,
                    onUndoLastReinforce = onUndoLastReinforce,
                    onUndoAllReinforce = onUndoAllReinforce,
                    onConfirmReinforce = onConfirmReinforce,
                    onOpenCards = onOpenCards,
                    onSelectAttackDice = onSelectAttackDice,
                    onRollAttack = onRollAttack,
                    onAutoBlitz = onAutoBlitz,
                    onAutoBlitzWithRounds = onAutoBlitzWithRounds,
                    onConfirmOccupy = onConfirmOccupy,
                    onEndAttack = onEndAttack,
                    onConfirmFortify = onConfirmFortify,
                    onSkipFortify = onSkipFortify,
                    onClearSelection = onClearSelection,
                    onOpenObjectives = onOpenObjectives,
                    onSkipStartingManeuver = onSkipStartingManeuver,
                )
            }
        }
    }
}

/**
 * Contextual Bottom War-Room Command Dock (preserved for portrait/compact reuse & test compatibility).
 */
@Composable
fun RiskBottomCommandDock(
    uiState: RiskUiState,
    state: RiskGameState,
    strings: RiskStringBundle,
    canLocalAct: Boolean,
    onSetDeployBatch: (Int) -> Unit,
    onUndoLastReinforce: () -> Unit,
    onUndoAllReinforce: () -> Unit,
    onConfirmReinforce: () -> Unit,
    onOpenCards: () -> Unit,
    onSelectAttackDice: (Int) -> Unit,
    onRollAttack: () -> Unit,
    onAutoBlitz: (Int) -> Unit,
    onAutoBlitzWithRounds: (stopAtArmies: Int, maxRounds: Int?) -> Unit = { stopAt, _ -> onAutoBlitz(stopAt) },
    onConfirmOccupy: (Int) -> Unit,
    onEndAttack: () -> Unit,
    onConfirmFortify: (Int) -> Unit,
    onSkipFortify: () -> Unit,
    onClearSelection: () -> Unit,
    onOpenObjectives: () -> Unit = {},
    onSkipStartingManeuver: () -> Unit = {},
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("risk_bottom_command_dock"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RiskPhaseStepperAndMicroHint(
                uiState = uiState,
                state = state,
                strings = strings,
                canLocalAct = canLocalAct,
            )
            RiskCommandPhaseBody(
                uiState = uiState,
                state = state,
                strings = strings,
                canLocalAct = canLocalAct,
                onSetDeployBatch = onSetDeployBatch,
                onUndoLastReinforce = onUndoLastReinforce,
                onUndoAllReinforce = onUndoAllReinforce,
                onConfirmReinforce = onConfirmReinforce,
                onOpenCards = onOpenCards,
                onSelectAttackDice = onSelectAttackDice,
                onRollAttack = onRollAttack,
                onAutoBlitz = onAutoBlitz,
                onAutoBlitzWithRounds = onAutoBlitzWithRounds,
                onConfirmOccupy = onConfirmOccupy,
                onEndAttack = onEndAttack,
                onConfirmFortify = onConfirmFortify,
                onSkipFortify = onSkipFortify,
                onClearSelection = onClearSelection,
                onOpenObjectives = onOpenObjectives,
                onSkipStartingManeuver = onSkipStartingManeuver,
            )
        }
    }
}

@Composable
private fun RiskPhaseStepperAndMicroHint(
    uiState: RiskUiState,
    state: RiskGameState,
    strings: RiskStringBundle,
    canLocalAct: Boolean,
    modifier: Modifier = Modifier,
) {
    val phase = state.phaseEnum()
    val active = state.activePlayer()
    val mustTrade = !state.isRevisedMode() &&
        phase == RiskPhase.REINFORCE &&
        (active?.cards?.size ?: 0) >= RiskEngine.MAX_HAND_BEFORE_FORCED_TRADE
    val activeStepIndex = when (phase) {
        RiskPhase.REINFORCE, RiskPhase.STARTING_MANEUVER -> 0
        RiskPhase.ATTACK, RiskPhase.OCCUPY, RiskPhase.PLACE_AIRFIELD -> 1
        RiskPhase.FORTIFY -> 2
        else -> -1
    }
    val hintText = strings.contextualMicroHint(
        phase = phase,
        canLocalAct = canLocalAct,
        mustTradeCards = mustTrade,
        hasOrigin = uiState.selectedOriginId != null,
        hasTarget = uiState.selectedTargetId != null,
        pendingArmies = active?.reinforcementsRemaining ?: 0,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (activeStepIndex >= 0) {
            val stepLabels = listOf(
                strings.stepperReinforceLabel,
                strings.stepperAttackLabel,
                strings.stepperFortifyLabel,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("risk_phase_stepper"),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                stepLabels.forEachIndexed { idx, label ->
                    val isCurrent = idx == activeStepIndex
                    val isDone = idx < activeStepIndex
                    val chipBrush = when {
                        isCurrent -> Brush.horizontalGradient(listOf(LacquerRed, LacquerRedDark))
                        isDone -> Brush.horizontalGradient(
                            listOf(ImperialJade.copy(alpha = 0.24f), ImperialJade.copy(alpha = 0.14f))
                        )
                        else -> Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.surfaceVariant,
                            )
                        )
                    }
                    val chipFg = when {
                        isCurrent -> IvoryCardSurface
                        isDone -> ImperialJade
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            width = if (isCurrent) 1.3.dp else 0.8.dp,
                            color = when {
                                isCurrent -> BurnishedGoldBright
                                isDone -> ImperialJade.copy(alpha = 0.65f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            },
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier
                                .background(chipBrush)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        ) {
                            if (isCurrent) {
                                LiveBeaconDot(color = BurnishedGoldBright, size = 5.dp)
                            } else if (isDone) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = ImperialJade,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                                ),
                                color = chipFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    if (idx < stepLabels.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(2.dp)
                                .background(
                                    if (idx < activeStepIndex) {
                                        ImperialJade.copy(alpha = 0.8f)
                                    } else {
                                        BurnishedGold.copy(alpha = 0.35f)
                                    }
                                )
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(11.dp),
            color = if (mustTrade) {
                Color(0xFF451212)
            } else {
                MahoganyInk.copy(alpha = 0.92f)
            },
            border = BorderStroke(
                1.dp,
                if (mustTrade) Color(0xFFFF8A80) else BurnishedGoldBright.copy(alpha = 0.58f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("risk_contextual_micro_hint"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                LiveBeaconDot(
                    color = if (mustTrade) Color(0xFFFF8A80) else BurnishedGoldBright,
                    size = 6.dp,
                )
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 14.sp,
                    ),
                    color = if (mustTrade) Color(0xFFFFD6D1) else IvoryCardSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RiskCommandPhaseBody(
    uiState: RiskUiState,
    state: RiskGameState,
    strings: RiskStringBundle,
    canLocalAct: Boolean,
    onSetDeployBatch: (Int) -> Unit,
    onUndoLastReinforce: () -> Unit,
    onUndoAllReinforce: () -> Unit,
    onConfirmReinforce: () -> Unit,
    onOpenCards: () -> Unit,
    onSelectAttackDice: (Int) -> Unit,
    onRollAttack: () -> Unit,
    onAutoBlitz: (Int) -> Unit,
    onAutoBlitzWithRounds: (stopAtArmies: Int, maxRounds: Int?) -> Unit = { stopAt, _ -> onAutoBlitz(stopAt) },
    onConfirmOccupy: (Int) -> Unit,
    onEndAttack: () -> Unit,
    onConfirmFortify: (Int) -> Unit,
    onSkipFortify: () -> Unit,
    onClearSelection: () -> Unit,
    onOpenObjectives: () -> Unit = {},
    onSkipStartingManeuver: () -> Unit = {},
) {
    val haptics = rememberBoardHaptics()
    val active = state.activePlayer()
    val phase = state.phaseEnum()

    if (uiState.bannerMessage != null) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            border = BorderStroke(1.dp, BurnishedGold),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = uiState.bannerMessage,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }

    if (!canLocalAct && phase != RiskPhase.GAME_OVER) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = if (active?.isBot == true || uiState.isBotThinking) {
                    "${active?.name ?: "Bot"} — ${strings.botThinkingLabel}"
                } else {
                    "${strings.waitingForCommander} (${active?.name ?: ""})"
                },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            )
        }
        return
    }

    // Proactive Revised Edition CTA whenever the active commander has a claimable Objective ready!
    val claimableNow = if (state.isRevisedMode() && active != null && phase in setOf(RiskPhase.REINFORCE, RiskPhase.STARTING_MANEUVER, RiskPhase.ATTACK, RiskPhase.FORTIFY)) {
        RiskEngine.claimableObjectivesFor(state, active.id)
    } else emptyList()
    if (claimableNow.isNotEmpty()) {
        Button(
            onClick = {
                haptics.cardTap()
                onOpenObjectives()
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = ImperialJade,
                contentColor = IvoryCardSurface,
            ),
            border = BorderStroke(1.5.dp, BurnishedGoldBright),
            shape = RoundedCornerShape(11.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("risk_dock_claim_objective_cta"),
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${strings.claimObjectiveBtn} (${strings.digits(claimableNow.size)})",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    when (phase) {
        RiskPhase.SETUP_CLAIM -> {
            Text(
                text = strings.claimPrompt,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        RiskPhase.SETUP_REINFORCE -> {
            val left = active?.reinforcementsRemaining ?: 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.setupReinforcePrompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LacquerRed,
                ) {
                    Text(
                        text = "+${strings.digits(left)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        RiskPhase.SETUP_CAPITALS -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BurnishedGold.copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, BurnishedGoldBright),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "👑 ${strings.setupCapitalPrompt}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        RiskPhase.PLACE_AIRFIELD -> {
            val isMajor = state.pendingAirfieldIsMajor == true
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = (if (isMajor) LacquerRed else Color(0xFF1A5276)).copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, if (isMajor) BurnishedGoldBright else Color(0xFF4FC3F7)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "✈ ${if (isMajor) strings.placeMajorAirfieldPrompt else strings.placeMinorAirfieldPrompt}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        RiskPhase.REINFORCE -> {
            val left = active?.reinforcementsRemaining ?: 0
            val mustTrade = !state.isRevisedMode() && (active?.cards?.size ?: 0) >= RiskEngine.MAX_HAND_BEFORE_FORCED_TRADE
            val breakdown = active?.let { RiskEngine.calculateTurnReinforcements(state, it.id) }
            val stagedCount = state.turnReinforcements.size
            val totalStarsHeld = active?.cards?.sumOf { it.stars } ?: 0
            val canOfferTradeButton = if (state.isRevisedMode()) {
                totalStarsHeld >= 2
            } else {
                (active?.cards?.size ?: 0) >= 3
            }

            // Status & Remaining Troops Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            mustTrade -> strings.forcedCardTradeAlert
                            left == 0 -> strings.readyToFinalizePrompt
                            else -> strings.reinforcePrompt
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = when {
                            mustTrade -> MaterialTheme.colorScheme.error
                            left == 0 -> ImperialJade
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                    if (state.isRevisedMode() && active != null) {
                        val citiesAndCaps = RiskEngine.countCitiesAndCapitalsFor(state, active.id)
                        Text(
                            text = "${strings.citiesAndCapitalsLabel}: ${strings.digits(citiesAndCaps)}" +
                                if (active.hasReward(com.example.games.risk.model.RiskRewardType.EXTRA_TWO_TROOPS)) " · +${strings.digits(2)} ★" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (breakdown != null && breakdown.continentTotal > 0) {
                        Text(
                            text = "${strings.continentsLabel}: +${strings.digits(breakdown.continentTotal)} (${breakdown.continentBonuses.keys.joinToString { it.title(strings.isPersian) }})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (left == 0) ImperialJade else LacquerRed,
                    border = BorderStroke(1.dp, BurnishedGoldBright),
                ) {
                    Text(
                        text = "+${strings.digits(left)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    )
                }
            }

            // Deploy Batch Selector via FlowRow with crisp high-contrast active highlight
            if (left > 0) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(1 to "+${strings.digits(1)}", 5 to "+${strings.digits(5)}", -1 to strings.allLabel).forEach { (batch, label) ->
                        val isChosen = uiState.deployBatchSize == batch
                        FilterChip(
                            selected = isChosen,
                            onClick = {
                                haptics.cardTap()
                                onSetDeployBatch(batch)
                            },
                            label = {
                                Text(
                                    text = "${strings.deployLabel} $label",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isChosen) FontWeight.Black else FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LacquerRed,
                                selectedLabelColor = IvoryCardSurface,
                                selectedLeadingIconColor = BurnishedGoldBright,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isChosen,
                                borderColor = MaterialTheme.colorScheme.outline,
                                selectedBorderColor = BurnishedGoldBright,
                                selectedBorderWidth = 1.8.dp,
                            ),
                            modifier = Modifier.testTag("risk_deploy_batch_$batch"),
                        )
                    }
                }
            }

            // Dedicated Trade Cards CTA
            if (canOfferTradeButton) {
                Button(
                    onClick = {
                        haptics.cardTap()
                        onOpenCards()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (mustTrade) LacquerRed else BurnishedGold,
                        contentColor = if (mustTrade) IvoryCardSurface else MahoganyInk,
                    ),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("risk_trade_cards_dock_btn"),
                ) {
                    Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.isRevisedMode()) {
                            "${strings.tradeCardsAction} (${strings.digits(totalStarsHeld)}★)"
                        } else {
                            "${strings.tradeCardsAction} (${strings.digits(active?.cards?.size ?: 0)})"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Undo / Reset Row for staged reinforcement placements
            if (stagedCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onUndoLastReinforce()
                        },
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.2.dp, BurnishedGold),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("risk_undo_reinforce_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = strings.undoReinforceBtn, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${strings.undoReinforceBtn} (${strings.digits(stagedCount)})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (stagedCount > 1) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onUndoAllReinforce()
                            },
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("risk_undo_all_reinforce_btn"),
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = strings.resetReinforceBtn, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Finalize & Begin Attack Button
            if (left == 0 && !mustTrade) {
                Button(
                    onClick = {
                        haptics.cardTap()
                        onConfirmReinforce()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("risk_confirm_reinforce_btn"),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.finalizeReinforceBtn,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        RiskPhase.ATTACK -> {
            val originId = uiState.selectedOriginId
            val targetId = uiState.selectedTargetId
            val originDef = originId?.let { RiskWorldAtlas.byId[it] }
            val targetDef = targetId?.let { RiskWorldAtlas.byId[it] }
            val originArmies = originId?.let { state.territories[it]?.armies } ?: 0
            val targetArmies = targetId?.let { state.territories[it]?.armies } ?: 0

            if (originDef != null && targetDef != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, LacquerRed.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${originDef.name(strings.isPersian)} (${strings.digits(originArmies)}) ⚔ ${targetDef.name(strings.isPersian)} (${strings.digits(targetArmies)})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onClearSelection,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        ) {
                            Text(strings.closeBtn, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                val targetOwnerId = state.territories[targetDef.id]?.ownerId
                val targetAllyName = if (active != null && targetOwnerId != null && state.areAllied(active.id, targetOwnerId)) {
                    state.playerById(targetOwnerId)?.name
                } else null
                if (targetAllyName != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LacquerRed.copy(alpha = 0.16f),
                        border = BorderStroke(1.5.dp, LacquerRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("risk_ally_betrayal_warning"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = LacquerRed,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = strings.allyBetrayalWarning(targetAllyName),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                RiskDiceRollerPanel(
                    originArmies = originArmies,
                    targetArmies = targetArmies,
                    selectedAttackDice = uiState.selectedAttackDice,
                    lastBattleReport = state.lastBattleReport,
                    strings = strings,
                    onSelectAttackDice = onSelectAttackDice,
                    onRollDigital = onRollAttack,
                    onQuickBlitz = onAutoBlitz,
                    isRevisedMode = state.isRevisedMode(),
                    onQuickBlitzWithRounds = onAutoBlitzWithRounds,
                )
            } else {
                AnimatedVisibility(visible = state.lastBattleReport != null) {
                    state.lastBattleReport?.let { report ->
                        BattleReportStrip(report = report, strings = strings)
                    }
                }
                Text(
                    text = if (originDef == null) strings.selectAttackerPrompt else strings.selectTargetPrompt,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            OutlinedButton(
                onClick = {
                    haptics.cardTap()
                    onEndAttack()
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("risk_end_attack_btn"),
            ) {
                Text(
                    text = strings.endAttackBtn,
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        RiskPhase.OCCUPY -> {
            val pending = state.pendingOccupy
            if (pending != null) {
                val toName = RiskWorldAtlas.byId[pending.toTerritoryId]?.name(strings.isPersian) ?: pending.toTerritoryId
                var moveCount by remember(pending) { mutableIntStateOf(pending.maxArmies) }
                LaunchedEffect(pending) { moveCount = pending.maxArmies }

                Text(
                    text = "${strings.occupyTitle}: $toName (+${strings.digits(moveCount)})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Slider(
                    value = moveCount.toFloat(),
                    onValueChange = { moveCount = it.roundToInt().coerceIn(pending.minArmies, pending.maxArmies) },
                    valueRange = pending.minArmies.toFloat()..pending.maxArmies.toFloat(),
                    colors = SliderDefaults.colors(thumbColor = BurnishedGold, activeTrackColor = LacquerRed),
                    modifier = Modifier.testTag("risk_occupy_slider"),
                )
                RiskSliderPresetRow(
                    minVal = pending.minArmies,
                    maxVal = pending.maxArmies,
                    currentVal = moveCount,
                    activeColor = BurnishedGold,
                    activeContentColor = MahoganyInk,
                    testTagPrefix = "risk_occupy_preset",
                    strings = strings,
                    onSelect = {
                        haptics.cardTap()
                        moveCount = it
                    },
                )
                Button(
                    onClick = {
                        haptics.cardTap()
                        onConfirmOccupy(moveCount)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("risk_confirm_occupy_btn"),
                ) {
                    Text(
                        text = "${strings.confirmOccupyBtn} (${strings.digits(moveCount)})",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        RiskPhase.STARTING_MANEUVER -> {
            val originId = uiState.selectedOriginId
            val targetId = uiState.selectedTargetId
            if (originId != null && targetId != null) {
                val maxMove = ((state.territories[originId]?.armies ?: 2) - 1).coerceAtLeast(1)
                var moveCount by remember(originId, targetId, maxMove) { mutableIntStateOf(maxMove) }
                val fromName = RiskWorldAtlas.byId[originId]?.name(strings.isPersian) ?: originId
                val toName = RiskWorldAtlas.byId[targetId]?.name(strings.isPersian) ?: targetId

                Text(
                    text = "$fromName → $toName (+${strings.digits(moveCount)} ${strings.armiesLabel})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary,
                )
                if (maxMove > 1) {
                    Slider(
                        value = moveCount.toFloat(),
                        onValueChange = { moveCount = it.roundToInt().coerceIn(1, maxMove) },
                        valueRange = 1f..maxMove.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = BurnishedGold, activeTrackColor = ImperialJade),
                        modifier = Modifier.testTag("risk_starting_maneuver_slider"),
                    )
                    RiskSliderPresetRow(
                        minVal = 1,
                        maxVal = maxMove,
                        currentVal = moveCount,
                        activeColor = ImperialJade,
                        activeContentColor = IvoryCardSurface,
                        testTagPrefix = "risk_starting_maneuver_preset",
                        strings = strings,
                        onSelect = {
                            haptics.cardTap()
                            moveCount = it
                        },
                    )
                }
                Button(
                    onClick = {
                        haptics.cardTap()
                        onConfirmFortify(moveCount)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("risk_confirm_starting_maneuver_btn"),
                ) {
                    Text(
                        text = strings.confirmStartingManeuverBtn,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        onSkipStartingManeuver()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("risk_skip_starting_maneuver_btn"),
                ) {
                    Text(strings.skipStartingManeuverBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Text(
                    text = strings.startingManeuverPrompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Button(
                    onClick = {
                        haptics.cardTap()
                        onSkipStartingManeuver()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("risk_skip_starting_maneuver_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.skipStartingManeuverBtn,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        RiskPhase.FORTIFY -> {
            val originId = uiState.selectedOriginId
            val targetId = uiState.selectedTargetId
            val fortifiesLeft = active?.fortifiesRemainingThisTurn ?: 1
            if (originId != null && targetId != null) {
                val maxMove = ((state.territories[originId]?.armies ?: 2) - 1).coerceAtLeast(1)
                var moveCount by remember(originId, targetId, maxMove) { mutableIntStateOf(maxMove) }
                val fromName = RiskWorldAtlas.byId[originId]?.name(strings.isPersian) ?: originId
                val toName = RiskWorldAtlas.byId[targetId]?.name(strings.isPersian) ?: targetId

                Text(
                    text = "$fromName → $toName (+${strings.digits(moveCount)} ${strings.armiesLabel})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary,
                )
                if (maxMove > 1) {
                    Slider(
                        value = moveCount.toFloat(),
                        onValueChange = { moveCount = it.roundToInt().coerceIn(1, maxMove) },
                        valueRange = 1f..maxMove.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = BurnishedGold, activeTrackColor = ImperialJade),
                        modifier = Modifier.testTag("risk_fortify_slider"),
                    )
                    RiskSliderPresetRow(
                        minVal = 1,
                        maxVal = maxMove,
                        currentVal = moveCount,
                        activeColor = ImperialJade,
                        activeContentColor = IvoryCardSurface,
                        testTagPrefix = "risk_fortify_preset",
                        strings = strings,
                        onSelect = {
                            haptics.cardTap()
                            moveCount = it
                        },
                    )
                }
                Button(
                    onClick = {
                        haptics.cardTap()
                        onConfirmFortify(moveCount)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("risk_confirm_fortify_btn"),
                ) {
                    Text(
                        text = if (fortifiesLeft > 1) strings.fortifyContinueBtn else strings.fortifyConfirmBtn,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        onSkipFortify()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("risk_skip_fortify_btn"),
                ) {
                    Text(strings.skipFortifyBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Text(
                    text = if (originId == null) strings.selectFortifyOriginPrompt else strings.selectFortifyTargetPrompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Button(
                    onClick = {
                        haptics.cardTap()
                        onSkipFortify()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("risk_skip_fortify_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.skipFortifyBtn,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        RiskPhase.GAME_OVER -> Unit
    }
}

@Composable
private fun BattleReportStrip(report: RiskBattleReport, strings: RiskStringBundle) {
    val targetName = RiskWorldAtlas.byId[report.toTerritoryId]?.name(strings.isPersian) ?: report.toTerritoryId
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (report.conquered) ImperialJade.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (report.conquered) ImperialJade else BurnishedGold.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    report.attackerDice.forEach { DiePipBox(value = it, isAttacker = true, strings = strings) }
                    Text("⚔", style = MaterialTheme.typography.labelSmall, color = BurnishedGold, modifier = Modifier.padding(horizontal = 2.dp))
                    report.defenderDice.forEach { DiePipBox(value = it, isAttacker = false, strings = strings) }
                }
                Text(
                    text = "-${strings.digits(report.attackerLosses)} / -${strings.digits(report.defenderLosses)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (report.conquered) {
                Text(
                    text = "${strings.conqueredBanner} $targetName",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ImperialJade,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DiePipBox(value: Int, isAttacker: Boolean, strings: RiskStringBundle) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isAttacker) LacquerRed else Color(0xFF1D4E89),
        border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
        modifier = Modifier.size(22.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = strings.digits(value),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = IvoryCardSurface,
            )
        }
    }
}

/**
 * Escalating Territory War Cards Trade-In Modal Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiskWarCardsSheet(
    state: RiskGameState,
    player: RiskPlayerState,
    selectedCardIds: Set<String>,
    strings: RiskStringBundle,
    canTradeNow: Boolean,
    onToggleCard: (String) -> Unit,
    onAutoPickSet: () -> Unit,
    onConfirmTrade: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isRevised = state.isRevisedMode()
    val ownedIds = remember(state.territories, player.id) {
        state.territories.values.filter { it.ownerId == player.id }.map { it.territoryId }.toSet()
    }
    val chosenCards = player.cards.filter { it.id in selectedCardIds }
    val selectedStars = chosenCards.sumOf { it.stars }
    val totalHandStars = player.cards.sumOf { it.stars }
    val isValidSelection = if (isRevised) {
        selectedStars in 2..10
    } else {
        RiskEngine.isValidCardSet(chosenCards)
    }
    val nextBonus = if (isRevised) {
        RiskEngine.revisedStarTradeBonus(selectedStars)
    } else {
        RiskEngine.nextCardSetBonus(state.setsTradedCount)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("risk_war_cards_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRevised) {
                            "${strings.starCardsTitle} (${strings.digits(player.cards.size)} · ${strings.digits(totalHandStars)}★)"
                        } else {
                            "${strings.cardsLabel} (${strings.digits(player.cards.size)})"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isRevised) {
                            strings.starPayoutChartLabel
                        } else {
                            "${strings.nextSetBonusLabel}: +${strings.digits(nextBonus)} ${strings.armiesLabel}"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (canTradeNow && ((isRevised && totalHandStars >= 2) || (!isRevised && player.cards.size >= 3))) {
                    OutlinedButton(
                        onClick = onAutoPickSet,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.testTag("risk_auto_pick_cards_btn"),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isRevised) strings.autoPickStarsBtn else strings.autoPickSet,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                }
            }

            Text(
                text = if (isRevised) strings.starCardsRuleNote else strings.matchingBonusNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (player.cards.isEmpty()) {
                Text(
                    text = if (strings.isPersian) "هنوز کارت جنگی ندارید. با فتح حداقل یک سرزمین در هر نوبت یک کارت دریافت می‌کنید." else "No War Cards yet. Conquer at least one territory on your turn to earn a War Card.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    player.cards.forEach { card ->
                        WarCardTile(
                            card = card,
                            selected = card.id in selectedCardIds,
                            ownsTerritory = !isRevised && card.territoryId != null && card.territoryId in ownedIds,
                            isRevisedMode = isRevised,
                            strings = strings,
                            onClick = { onToggleCard(card.id) },
                        )
                    }
                }
            }

            if (canTradeNow) {
                Button(
                    onClick = onConfirmTrade,
                    enabled = isValidSelection,
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("risk_confirm_trade_cards_btn"),
                ) {
                    val ctaLabel = if (isRevised) {
                        if (isValidSelection) {
                            strings.tradeStarsCta(selectedStars, nextBonus)
                        } else {
                            "${strings.confirmTrade} (2★–10★)"
                        }
                    } else {
                        "${strings.confirmTrade} (+${strings.digits(nextBonus)})"
                    }
                    Text(ctaLabel, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun WarCardTile(
    card: RiskCard,
    selected: Boolean,
    ownsTerritory: Boolean,
    isRevisedMode: Boolean = false,
    strings: RiskStringBundle,
    onClick: () -> Unit,
) {
    val type = card.typeEnum()
    val territoryName = card.territoryId?.let { RiskWorldAtlas.byId[it]?.name(strings.isPersian) }
        ?: type.title(strings.isPersian)
    val badgeSymbol = if (isRevisedMode) {
        if (card.stars >= 2) "★★" else "★"
    } else {
        when (type) {
            RiskCardType.INFANTRY -> "⚔"
            RiskCardType.CAVALRY -> "♞"
            RiskCardType.ARTILLERY -> "✦"
            RiskCardType.WILD -> "★"
        }
    }

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
        border = BorderStroke(if (selected) 2.2.dp else 1.dp, if (selected) BurnishedGoldBright else MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .width(126.dp)
            .testTag("risk_card_${card.id}"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = badgeSymbol,
                fontSize = 26.sp,
                color = if (isRevisedMode) BurnishedGold else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (isRevisedMode) {
                    "${strings.digits(card.stars)} ★"
                } else {
                    type.title(strings.isPersian)
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(
                text = territoryName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (ownsTerritory) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ImperialJade,
                ) {
                    Text(
                        text = "+2 ★",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun RiskSecretMissionDialog(
    state: RiskGameState,
    player: RiskPlayerState,
    strings: RiskStringBundle,
    onDismiss: () -> Unit,
) {
    val mission = player.secretMissionId?.let { RiskWorldAtlas.missionById[it] }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = BurnishedGold) },
        title = { Text(strings.secretDossierTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = riskFactionColor(player.colorIndex),
                )
                if (state.victoryModeEnum() == RiskVictoryMode.SECRET_MISSIONS && mission != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.2.dp, BurnishedGold),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = mission.title(strings.isPersian),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = mission.description(strings.isPersian),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                } else {
                    Text(strings.worldDominationGoal, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeBtn) }
        },
    )
}

@Composable
fun RiskRulesAndContinentsDialog(
    strings: RiskStringBundle,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.continentBonusesTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RiskContinent.entries.forEach { continent ->
                    val count = RiskWorldAtlas.territoriesByContinent[continent]?.size ?: 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(continent.tintHex))
                            )
                            Text(
                                text = "${continent.title(strings.isPersian)} (${strings.digits(count)})",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "+${strings.digits(continent.bonusArmies)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                HorizontalDivider()
                Text(strings.escalatingLadderTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(strings.escalatingLadderBody, style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text(strings.combatRulesTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(strings.combatRulesBody, style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text(strings.revisedRulesTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                Text(strings.revisedRulesBody, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeBtn) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiskBattleLogSheet(
    state: RiskGameState,
    strings: RiskStringBundle,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(strings.battleLogLabel, style = MaterialTheme.typography.titleLarge)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(state.battleLog.reversed(), key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "T${strings.digits(entry.turn)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = entry.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RiskPrivacyCurtainOverlay(
    player: RiskPlayerState,
    strings: RiskStringBundle,
    onReveal: () -> Unit,
) {
    val factionColor = riskFactionColor(player.colorIndex)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xF5191210), Color(0xFA120C0A))
                )
            )
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, BurnishedGoldBright),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(30.dp))
                Text(
                    text = strings.passDeviceTo,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PixelAvatarMedallion(avatarId = player.avatarId, ringColor = factionColor, size = 62.dp)
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = factionColor,
                )
                Text(
                    text = strings.privacySecretNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onReveal,
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("risk_reveal_privacy_btn"),
                ) {
                    Text(strings.takeCommandBtn, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun RiskVictoryCeremonyOverlay(
    state: RiskGameState,
    strings: RiskStringBundle,
    canRematch: Boolean,
    onRematch: () -> Unit,
    onExitToHub: () -> Unit,
) {
    val winner = state.playerById(state.winnerId)
    val sorted = remember(state) {
        state.players.sortedWith(
            compareByDescending<RiskPlayerState> { it.id == state.winnerId }
                .thenByDescending { !it.isEliminated }
                .thenByDescending { RiskEngine.territoryCountFor(state, it.id) }
                .thenByDescending { RiskEngine.totalArmiesFor(state, it.id) }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD150E0C))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, BurnishedGoldBright),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(42.dp))
                Text(
                    text = strings.victoryTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                )
                if (winner != null) {
                    PixelAvatarMedallion(
                        avatarId = winner.avatarId,
                        ringColor = riskFactionColor(winner.colorIndex),
                        size = 56.dp,
                    )
                    Text(
                        text = if (strings.isPersian) state.winReasonFa ?: winner.name else state.winReasonEn ?: winner.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }

                HorizontalDivider()
                Text(
                    text = strings.standingsHeader,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                sorted.forEachIndexed { idx, p ->
                    val tCount = RiskEngine.territoryCountFor(state, p.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "#${strings.digits(idx + 1)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = BurnishedGold,
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(riskFactionColor(p.colorIndex))
                        )
                        Text(
                            text = p.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (p.isEliminated) strings.eliminatedTag else "${strings.digits(tCount)} ${strings.territoriesLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (canRematch) {
                        Button(
                            onClick = onRematch,
                            colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("risk_victory_rematch_btn"),
                        ) {
                            Text(strings.rematchBtn, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = onExitToHub,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("risk_victory_exit_btn"),
                    ) {
                        Text(strings.exitToHubBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/**
 * Reusable highlighted Min / Half / Max preset button bar paired with troop sliders
 * in both OCCUPY and FORTIFY phases. Lights up whichever preset matches the live slider value.
 */
@Composable
fun RiskSliderPresetRow(
    minVal: Int,
    maxVal: Int,
    currentVal: Int,
    activeColor: Color,
    activeContentColor: Color,
    testTagPrefix: String,
    strings: RiskStringBundle,
    onSelect: (Int) -> Unit,
) {
    val halfVal = ((minVal + maxVal) / 2).coerceIn(minVal, maxVal)
    val isMaxActive = currentVal == maxVal
    val isMinActive = currentVal == minVal && !isMaxActive
    val isHalfActive = currentVal == halfVal && !isMinActive && !isMaxActive

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RiskPresetChipButton(
            label = "${strings.minLabel} (${strings.digits(minVal)})",
            isActive = isMinActive,
            activeColor = activeColor,
            activeContentColor = activeContentColor,
            testTag = "${testTagPrefix}_min",
            onClick = { onSelect(minVal) },
            modifier = Modifier.weight(1f),
        )
        RiskPresetChipButton(
            label = "${strings.halfLabel} (${strings.digits(halfVal)})",
            isActive = isHalfActive,
            activeColor = activeColor,
            activeContentColor = activeContentColor,
            testTag = "${testTagPrefix}_half",
            onClick = { onSelect(halfVal) },
            modifier = Modifier.weight(1f),
        )
        RiskPresetChipButton(
            label = "${strings.maxLabel} (${strings.digits(maxVal)})",
            isActive = isMaxActive,
            activeColor = activeColor,
            activeContentColor = activeContentColor,
            testTag = "${testTagPrefix}_max",
            onClick = { onSelect(maxVal) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RiskPresetChipButton(
    label: String,
    isActive: Boolean,
    activeColor: Color,
    activeContentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isActive) activeColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
        ),
        shadowElevation = if (isActive) 4.dp else 0.dp,
        modifier = modifier
            .height(44.dp)
            .semantics { selected = isActive }
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isActive) FontWeight.Black else FontWeight.SemiBold,
                ),
                color = if (isActive) activeContentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Floating banner shown to a returning human commander whose seat is currently piloted by a Bot.
 */
@Composable
fun RiskReclaimSeatBanner(
    strings: RiskStringBundle,
    onReclaimSeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MahoganyInk.copy(alpha = 0.95f),
        border = BorderStroke(1.8.dp, BurnishedGoldBright),
        shadowElevation = 10.dp,
        modifier = modifier
            .widthIn(max = 460.dp)
            .testTag("risk_reclaim_seat_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Default.SmartToy,
                contentDescription = null,
                tint = BurnishedGoldBright,
                modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.reclaimSeatBannerTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = strings.reclaimSeatBannerBody,
                    style = MaterialTheme.typography.labelSmall,
                    color = IvoryCardSurface.copy(alpha = 0.80f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = {
                    haptics.cardTap()
                    onReclaimSeat()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ImperialJade,
                    contentColor = IvoryCardSurface,
                ),
                border = BorderStroke(1.dp, BurnishedGoldBright),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("risk_reclaim_seat_banner_btn"),
            ) {
                Text(
                    text = strings.reclaimSeatBtn,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Compact live banner shown at top of map whenever one or more human commanders are inside their
 * 1:30 reconnect grace period before automatic Bot takeover.
 */
@Composable
fun RiskReconnectCountdownStrip(
    disconnectedPlayers: List<RiskPlayerState>,
    strings: RiskStringBundle,
    onOpenRoster: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (disconnectedPlayers.isEmpty()) return
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(disconnectedPlayers) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val first = disconnectedPlayers.first()
    val started = first.disconnectedAtEpochMs ?: nowMs
    val remaining = (RiskEngine.RECONNECT_GRACE_MS - (nowMs - started)).coerceAtLeast(0L)

    Surface(
        onClick = onOpenRoster,
        shape = RoundedCornerShape(999.dp),
        color = LacquerRed.copy(alpha = 0.94f),
        border = BorderStroke(1.2.dp, BurnishedGoldBright),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("risk_reconnect_countdown_strip"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = Icons.Default.WifiOff,
                contentDescription = null,
                tint = BurnishedGoldBright,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = "${first.name} · ${strings.reconnectingLabel} ${strings.formatCountdownMmSs(remaining)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = IvoryCardSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Floating banner shown at top-center of the war map when a commander proposes a non-aggression
 * pact to the local human player.
 */
@Composable
fun RiskDiplomacyProposalBanner(
    state: RiskGameState,
    proposal: RiskAllianceProposal,
    strings: RiskStringBundle,
    onRespond: (proposalId: String, accept: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val proposer = state.playerById(proposal.fromPlayerId)
    val proposerColor = proposer?.let { riskFactionColor(it.colorIndex) } ?: BurnishedGold
    val enemyName = proposal.targetPlayerId?.let { state.playerById(it)?.name }
    val reasonLabel = strings.diplomacyReasonText(proposal.reasonCode)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MahoganyInk.copy(alpha = 0.96f),
        border = BorderStroke(1.6.dp, BurnishedGoldBright),
        shadowElevation = 10.dp,
        modifier = modifier
            .widthIn(max = 520.dp)
            .testTag("risk_diplomacy_proposal_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(proposerColor),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.incomingProposalBannerTitle(proposer?.name ?: proposal.fromPlayerId),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        strings.incomingProposalBannerTarget(enemyName),
                        reasonLabel.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = BurnishedGoldBright,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = {
                    haptics.cardTap()
                    onRespond(proposal.id, false)
                },
                border = BorderStroke(1.2.dp, LacquerRed),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("risk_decline_alliance_btn"),
            ) {
                Icon(Icons.Default.Close, contentDescription = null, tint = LacquerRed, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = strings.declinePactBtn,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = IvoryCardSurface,
                    maxLines = 1,
                )
            }
            Button(
                onClick = {
                    haptics.milestoneConfirm()
                    onRespond(proposal.id, true)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ImperialJade,
                    contentColor = IvoryCardSurface,
                ),
                border = BorderStroke(1.dp, BurnishedGoldBright),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("risk_accept_alliance_btn"),
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = strings.acceptPactBtn,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Compact auto-dismissing banner announcing diplomatic pacts, dissolutions, and betrayals.
 */
@Composable
fun RiskDiplomacyNoticeToast(
    state: RiskGameState,
    event: RiskDiplomacyEvent?,
    strings: RiskStringBundle,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (event == null) return
    LaunchedEffect(event) {
        delay(4500L)
        onDismiss()
    }
    val isBetrayalOrBreak = event.type == "BETRAYAL" || event.type == "BROKEN"
    val borderColor = when {
        event.type == "BETRAYAL" -> LacquerRed
        event.type == "ACCEPTED" -> ImperialJade
        isBetrayalOrBreak -> BurnishedGold
        else -> BurnishedGoldBright
    }
    Surface(
        onClick = onDismiss,
        shape = RoundedCornerShape(14.dp),
        color = MahoganyInk.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = 8.dp,
        modifier = modifier
            .widthIn(max = 460.dp)
            .testTag("risk_diplomacy_notice_toast"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (event.type == "BETRAYAL") Icons.Default.Warning else Icons.Default.Groups,
                contentDescription = null,
                tint = borderColor,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = strings.diplomacyEventText(event, state),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = IvoryCardSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Modal Commanders Roster showing live connection status, 1:30 reconnect countdowns, bot difficulty
 * tiers, active alliance pacts / betrayals, Host "Replace with Bot" kick controls, and
 * returning-player "Reclaim Seat" actions.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RiskCommandersRosterSheet(
    state: RiskGameState,
    strings: RiskStringBundle,
    localPlayerId: String?,
    hostPlayerId: String?,
    canHostKick: Boolean,
    isOnlineMatch: Boolean = false,
    friendUids: Set<String> = emptySet(),
    pendingFriendUids: Set<String> = emptySet(),
    blockedUids: Set<String> = emptySet(),
    onSendFriendRequest: (uid: String, name: String, avatarId: Int) -> Unit = { _, _, _ -> },
    onViewPlayerProfile: (String) -> Unit = {},
    onKickPlayerToBot: (String) -> Unit,
    onReclaimLocalSeat: () -> Unit,
    onProposeAlliance: (partnerId: String, commonEnemyId: String?) -> Unit = { _, _ -> },
    onRespondAlliance: (proposalId: String, accept: Boolean) -> Unit = { _, _ -> },
    onBreakAlliance: (partnerId: String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var pendingKickPlayer by remember { mutableStateOf<RiskPlayerState?>(null) }
    var pendingProposalPartner by remember { mutableStateOf<RiskPlayerState?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val localSeat = state.playerById(localPlayerId)
    val canLocalDiplomacy = state.livingPlayerCount() >= 3 &&
        localSeat != null &&
        !localSeat.isEliminated &&
        !localSeat.isBot &&
        state.phaseEnum() !in setOf(RiskPhase.SETUP_CLAIM, RiskPhase.SETUP_REINFORCE, RiskPhase.SETUP_CAPITALS, RiskPhase.GAME_OVER)

    LaunchedEffect(state.players) {
        while (state.players.any { it.disconnectedAtEpochMs != null }) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("risk_commanders_roster_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = BurnishedGold)
                    Text(
                        text = strings.commandersRosterTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "${strings.botLabel}: ${strings.botDifficultyLabel(state.defaultBotDifficultyEnum())}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.players, key = { it.id }) { player ->
                    val factionColor = riskFactionColor(player.colorIndex)
                    val terrCount = RiskEngine.territoryCountFor(state, player.id)
                    val armyCount = RiskEngine.totalArmiesFor(state, player.id)
                    val isHostSeat = player.id == hostPlayerId
                    val isLocalSeat = player.id == localPlayerId
                    val disconnectedAt = player.disconnectedAtEpochMs
                    val canReclaimThisSeat = isLocalSeat &&
                        !player.isEliminated &&
                        player.isBot &&
                        (player.originalHumanSeat || player.replacedByBotReason != null)
                    val canKickThisSeat = canHostKick &&
                        !player.isEliminated &&
                        !player.isBot &&
                        !isLocalSeat &&
                        !isHostSeat

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                        border = BorderStroke(1.2.dp, factionColor.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val isOnlineHumanRival = isOnlineMatch &&
                                !player.isBot &&
                                !isLocalSeat &&
                                player.id.isNotBlank() &&
                                !player.id.startsWith("bot_")
                            val isAlreadyFriend = player.id in friendUids
                            val isPendingFriend = player.id in pendingFriendUids
                            val isBlockedPlayer = player.id in blockedUids

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (isOnlineHumanRival) {
                                            Modifier.clickable {
                                                haptics.cardTap()
                                                onDismiss()
                                                onViewPlayerProfile(player.id)
                                            }
                                        } else {
                                            Modifier
                                        }
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PixelAvatarMedallion(
                                    avatarId = player.avatarId,
                                    ringColor = factionColor,
                                    size = 38.dp,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = player.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (isHostSeat) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = BurnishedGold,
                                            ) {
                                                Text(
                                                    text = strings.hostBadgeLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                                                    color = MahoganyInk,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (player.isEliminated) {
                                            strings.eliminatedTag
                                        } else if (state.isRevisedMode()) {
                                            val objDone = player.claimedObjectiveIds.size
                                            val capIcon = if (RiskEngine.controlsHomeCapital(state, player.id)) "👑" else "⚠"
                                            "${strings.digits(terrCount)} ${strings.territoriesLabel} · ${strings.digits(armyCount)} ${strings.armiesLabel} · $capIcon ${strings.digits(objDone)}/3"
                                        } else {
                                            "${strings.digits(terrCount)} ${strings.territoriesLabel} · ${strings.digits(armyCount)} ${strings.armiesLabel}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (state.isRevisedMode() && player.rewardEnums().isNotEmpty()) {
                                        Text(
                                            text = player.rewardEnums().joinToString(" · ") { it.shortBadge(strings.isPersian) },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = BurnishedGold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    // Status badge row
                                    when {
                                        player.isEliminated -> Unit
                                        disconnectedAt != null -> {
                                            val rem = (RiskEngine.RECONNECT_GRACE_MS - (nowMs - disconnectedAt)).coerceAtLeast(0L)
                                            Text(
                                                text = "${strings.reconnectingLabel} · ${strings.formatCountdownMmSs(rem)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = LacquerRed,
                                            )
                                        }
                                        player.isBot -> {
                                            val reasonLabel = when (player.replacedByBotReason) {
                                                RiskEngine.BOT_REASON_DISCONNECT_TIMEOUT -> strings.replacedByBotTimeoutTag
                                                RiskEngine.BOT_REASON_HOST_KICKED -> strings.replacedByBotHostTag
                                                else -> strings.botLabel
                                            }
                                            Text(
                                                text = "$reasonLabel · ${strings.botDifficultyLabel(player.botDifficultyEnum())}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = ImperialJade,
                                            )
                                        }
                                        else -> {
                                            Text(
                                                text = strings.connectedTag,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = ImperialJade,
                                            )
                                        }
                                    }

                                    // Active alliances & betrayal reputation chips
                                    val playerPacts = state.alliances.filter { it.involves(player.id) }
                                    val betrayalCount = state.betrayalCountBy(player.id)
                                    if (playerPacts.isNotEmpty() || betrayalCount > 0) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.padding(top = 2.dp),
                                        ) {
                                            playerPacts.forEach { pact ->
                                                val partnerId = pact.partnerOf(player.id) ?: return@forEach
                                                val partnerName = state.playerById(partnerId)?.name ?: partnerId
                                                val enemyName = pact.targetPlayerId?.let { state.playerById(it)?.name }
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = ImperialJade,
                                                    border = BorderStroke(0.8.dp, BurnishedGoldBright.copy(alpha = 0.65f)),
                                                ) {
                                                    val tagText = if (enemyName != null) {
                                                        "${strings.alliedWithTag(partnerName)} (${strings.alliedAgainstTag(enemyName)})"
                                                    } else {
                                                        strings.alliedWithTag(partnerName)
                                                    }
                                                    Text(
                                                        text = tagText,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                                        color = IvoryCardSurface,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            if (betrayalCount > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = LacquerRed,
                                                    border = BorderStroke(0.8.dp, BurnishedGoldBright.copy(alpha = 0.65f)),
                                                ) {
                                                    Text(
                                                        text = strings.betrayalsTag(betrayalCount),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                                        color = IvoryCardSurface,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (canLocalDiplomacy && !player.isEliminated && !isLocalSeat && localPlayerId != null) {
                                val incomingFromPlayer = state.allianceProposals.firstOrNull {
                                    it.fromPlayerId == player.id && it.toPlayerId == localPlayerId
                                }
                                val outgoingToPlayer = state.allianceProposals.firstOrNull {
                                    it.fromPlayerId == localPlayerId && it.toPlayerId == player.id
                                }
                                val isAlliedWithLocal = state.areAllied(localPlayerId, player.id)
                                val cooldownActive = (state.diplomacyCooldowns["$localPlayerId->${player.id}"] ?: 0) > state.turnNumber

                                when {
                                    incomingFromPlayer != null -> {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Button(
                                                onClick = {
                                                    haptics.milestoneConfirm()
                                                    onRespondAlliance(incomingFromPlayer.id, true)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .height(42.dp)
                                                    .testTag("risk_roster_accept_${player.id}"),
                                            ) {
                                                Text(
                                                    text = strings.acceptPactBtn,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    haptics.cardTap()
                                                    onRespondAlliance(incomingFromPlayer.id, false)
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = LacquerRed,
                                                    contentColor = IvoryCardSurface,
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .height(42.dp)
                                                    .testTag("risk_roster_decline_${player.id}"),
                                            ) {
                                                Text(
                                                    text = strings.declinePactBtn,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                    outgoingToPlayer != null -> {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = BurnishedGold.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                                            modifier = Modifier.testTag("risk_roster_pending_${player.id}"),
                                        ) {
                                            Text(
                                                text = strings.proposalPendingTag,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = BurnishedGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                    isAlliedWithLocal -> {
                                        Button(
                                            onClick = {
                                                haptics.cardTap()
                                                onBreakAlliance(player.id)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = LacquerRed,
                                                contentColor = IvoryCardSurface,
                                            ),
                                            border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .height(42.dp)
                                                .testTag("risk_break_alliance_${player.id}"),
                                        ) {
                                            Text(
                                                text = strings.breakAllianceBtn,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    !cooldownActive -> {
                                        Button(
                                            onClick = {
                                                haptics.cardTap()
                                                val otherRivals = state.players.filter {
                                                    !it.isEliminated && it.id != localPlayerId && it.id != player.id
                                                }
                                                if (otherRivals.size == 1) {
                                                    onProposeAlliance(player.id, otherRivals.first().id)
                                                } else {
                                                    pendingProposalPartner = player
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = BurnishedGold,
                                                contentColor = MahoganyInk,
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .height(42.dp)
                                                .testTag("risk_propose_alliance_${player.id}"),
                                        ) {
                                            Text(
                                                text = strings.proposeAllianceBtn,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            if (isOnlineHumanRival && !isBlockedPlayer) {
                                if (!isAlreadyFriend && !isPendingFriend) {
                                    Button(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            onSendFriendRequest(player.id, player.name, player.avatarId)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(42.dp)
                                            .testTag("risk_roster_add_friend_${player.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PersonAdd,
                                            contentDescription = if (strings.isPersian) "افزودن دوست" else "Add Friend",
                                            tint = IvoryCardSurface,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (strings.isPersian) "دوست" else "Add",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = IvoryCardSurface,
                                            maxLines = 1,
                                        )
                                    }
                                } else if (isPendingFriend) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = BurnishedGold.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                                    ) {
                                        Text(
                                            text = if (strings.isPersian) "ارسال شد" else "Pending",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = BurnishedGold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }

                            if (canReclaimThisSeat) {
                                Button(
                                    onClick = {
                                        haptics.cardTap()
                                        onReclaimLocalSeat()
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(42.dp)
                                        .testTag("risk_roster_reclaim_btn"),
                                ) {
                                    Text(
                                        text = strings.reclaimSeatBtn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        maxLines = 1,
                                    )
                                }
                            } else if (canKickThisSeat) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.cardTap()
                                        pendingKickPlayer = player
                                    },
                                    border = BorderStroke(1.2.dp, LacquerRed),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(42.dp)
                                        .testTag("risk_kick_player_${player.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonRemove,
                                        contentDescription = null,
                                        tint = LacquerRed,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = strings.replaceWithBotBtn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = LacquerRed,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    pendingKickPlayer?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingKickPlayer = null },
            title = {
                Text(
                    text = strings.replaceWithBotConfirmTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(
                    text = strings.replaceWithBotConfirmBody(target.name, state.defaultBotDifficultyEnum()),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.cardTap()
                        onKickPlayerToBot(target.id)
                        pendingKickPlayer = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    modifier = Modifier.testTag("risk_confirm_kick_btn"),
                ) {
                    Text(strings.confirmKickBtn, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingKickPlayer = null }) {
                    Text(strings.cancelBtn)
                }
            },
        )
    }

    pendingProposalPartner?.let { partner ->
        val rivalTargets = state.players.filter {
            !it.isEliminated && it.id != localPlayerId && it.id != partner.id
        }
        AlertDialog(
            onDismissRequest = { pendingProposalPartner = null },
            title = {
                Text(
                    text = "${strings.selectCommonEnemyTitle} (${partner.name})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rivalTargets.forEach { rival ->
                        val rColor = riskFactionColor(rival.colorIndex)
                        Button(
                            onClick = {
                                haptics.cardTap()
                                onProposeAlliance(partner.id, rival.id)
                                pendingProposalPartner = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = rColor,
                                contentColor = IvoryCardSurface,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("risk_select_pact_target_${rival.id}"),
                        ) {
                            Text(
                                text = "${strings.alliedAgainstTag(rival.name)} (${strings.digits(RiskEngine.territoryCountFor(state, rival.id))} ${strings.territoriesLabel})",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingProposalPartner = null }) {
                    Text(strings.cancelBtn)
                }
            },
            confirmButton = {},
        )
    }
}

