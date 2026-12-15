package com.example.games.chinatown.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ChinatownPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.clanColor
import com.example.core.ui.GuildTopHudMenuButton
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState

/**
 * Slim single-row Landscape Telemetry Top HUD benchmarked on Risk & Dead of Winter:
 * - Back/Exit button
 * - Compact Year 1–6 Lantern Stepper
 * - Live Phase pill
 * - Viewing Family Cash + Live Projected Yearly Income (+$K/yr)
 * - Compact Clan Status Strip (instant Pass-and-Play switch in Trade, or opens Clans tab)
 * - Rules, Online Chat, Sound toggle & Guild Menu button
 */
@Composable
fun ChinatownLandscapeTopHud(
    gameState: GameState,
    viewingPlayer: PlayerState,
    soundEnabled: Boolean,
    showChatButton: Boolean,
    unreadChatCount: Int,
    onBackPressed: () -> Unit,
    onSwitchPassAndPlayPlayer: (String) -> Unit,
    onOpenClansTab: () -> Unit,
    onShowRules: () -> Unit,
    onOpenChat: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenMatchMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val phase = gameState.phaseEnum()
    val projectedIncome = remember(gameState.boardLots, viewingPlayer.id) {
        ChinatownEngine.projectedIncomeForPlayer(gameState, viewingPlayer.id)
    }
    val canDirectSwitchSeat = gameState.modeEnum() == GameMode.PASS_AND_PLAY && phase == GamePhase.TRADE

    Surface(
        color = MahoganyInk,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("chinatown_landscape_top_hud"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .displayCutoutPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // 1. Back / Leave
                IconButton(
                    onClick = {
                        haptics.cardTap()
                        onBackPressed()
                    },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("chinatown_hud_back_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.leaveButton,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(18.dp),
                    )
                }

                // 2. Compact Year 1–6 Lantern Stepper
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ChinatownPalette.Mahogany_FF3A1A16,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("chinatown_hud_year_track"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = strings.yearBadge(gameState.year),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = BurnishedGoldBright,
                        )
                        Spacer(Modifier.width(2.dp))
                        for (yr in 1..ChinatownEngine.TOTAL_YEARS) {
                            val isCurrent = yr == gameState.year
                            val isPast = yr < gameState.year
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 9.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isCurrent -> LacquerRed
                                            isPast -> ImperialJade
                                            else -> ChinatownPalette.Sepia_FF5D4837
                                        },
                                    ),
                            )
                        }
                    }
                }

                // 3. Active Phase Pill
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = LacquerRed.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("chinatown_hud_phase_pill"),
                ) {
                    Text(
                        text = strings.phaseTitle(phase),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                // 4. Viewing Clan Cash + Live Projected Yearly Income
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ChinatownPalette.Mahogany_FF2A1D19,
                    border = BorderStroke(1.1.dp, clanColor(viewingPlayer.colorIndex).copy(alpha = 0.85f)),
                    modifier = Modifier.testTag("chinatown_hud_wealth_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = viewingPlayer.avatarId,
                            ringColor = clanColor(viewingPlayer.colorIndex),
                            size = 22.dp,
                            isActive = true,
                            isBot = viewingPlayer.isBot,
                        )
                        Text(
                            text = strings.formatShortUsd(viewingPlayer.cash),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = BurnishedGoldBright,
                        )
                        if (projectedIncome > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ImperialJade.copy(alpha = 0.25f),
                                border = BorderStroke(0.7.dp, ChinatownPalette.Emerald_FF7BE0B8),
                            ) {
                                Text(
                                    text = "+${strings.formatShortUsd(projectedIncome)}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = ChinatownPalette.Emerald_FF7BE0B8,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }

                // 5. Scrollable Compact Clan Status Strip (middle flexible area)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .testTag("player_dashboard_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    gameState.players.forEach { player ->
                        val isViewer = player.id == viewingPlayer.id
                        val isDone = when (phase) {
                            GamePhase.DEAL_LOTS -> player.lotSelectionDone
                            GamePhase.DRAW_SHOPS -> player.shopsDrawnThisYear
                            GamePhase.TRADE -> player.doneTrading
                            GamePhase.BUILD -> player.doneBuilding
                            GamePhase.INCOME, GamePhase.GAME_OVER -> true
                        }
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                if (canDirectSwitchSeat && !player.isBot && !isViewer) {
                                    onSwitchPassAndPlayPlayer(player.id)
                                } else {
                                    onOpenClansTab()
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isViewer) BurnishedGold.copy(alpha = 0.22f) else ChinatownPalette.Mahogany_FF261A17,
                            border = BorderStroke(
                                width = if (isViewer) 1.2.dp else 0.8.dp,
                                color = if (isViewer) BurnishedGoldBright else clanColor(player.colorIndex).copy(alpha = 0.6f),
                            ),
                            modifier = Modifier.testTag("hud_clan_chip_${player.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(clanColor(player.colorIndex)),
                                )
                                Text(
                                    text = player.name.take(7),
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isViewer) FontWeight.Black else FontWeight.SemiBold,
                                    color = if (isViewer) IvoryCardSurface else ChinatownPalette.Sepia_FFE5D4BE,
                                    maxLines = 1,
                                )
                                if (isDone && phase != GamePhase.INCOME && phase != GamePhase.GAME_OVER) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = ChinatownPalette.Emerald_FF7BE0B8,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Right Quick Utility Icons (uniform framed lacquer buttons + Menu)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (showChatButton) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    onOpenChat()
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = ChinatownPalette.Mahogany_FF2A1D19,
                                border = BorderStroke(0.9.dp, BurnishedGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("match_room_chat_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = strings.roomChatButtonLabel,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            if (unreadChatCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = LacquerRed,
                                    border = BorderStroke(1.dp, MahoganyInk),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .height(15.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 3.5.dp),
                                    ) {
                                        Text(
                                            text = strings.digits(unreadChatCount.coerceAtMost(99)),
                                            style = TextStyle(
                                                fontSize = 8.sp,
                                                lineHeight = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                            color = IvoryCardSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            onShowRules()
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = ChinatownPalette.Mahogany_FF2A1D19,
                        border = BorderStroke(0.9.dp, BurnishedGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("chinatown_hud_rules_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = strings.rulesButton,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            onToggleSound()
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = ChinatownPalette.Mahogany_FF2A1D19,
                        border = BorderStroke(0.9.dp, BurnishedGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("chinatown_hud_sound_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Sound",
                                tint = if (soundEnabled) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.45f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    GuildTopHudMenuButton(
                        onClick = {
                            haptics.cardTap()
                            onOpenMatchMenu()
                        },
                        size = 34.dp,
                        badgeCount = if (showChatButton) unreadChatCount else 0,
                        tint = BurnishedGoldBright,
                        containerColor = ChinatownPalette.Mahogany_FF2A1D19,
                        testTag = "guild_match_menu_btn",
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BurnishedGold.copy(alpha = 0.55f)),
            )
        }
    }
}
