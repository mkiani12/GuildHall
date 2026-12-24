package com.example.games.monopoly.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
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
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.DarkLacquerSurfaceVariant
import com.example.core.theme.ImperialJade
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.WarmIvoryText
import com.example.core.ui.GuildAnimatedCounterText
import com.example.core.ui.GuildTopHudDivider
import com.example.core.ui.GuildTopHudIconButton
import com.example.core.ui.GuildTopHudMenuButton
import com.example.core.ui.LiveBeaconDot
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.ui.MonopolyStrings

/**
 * Slim single-row Landscape Top HUD styled to match GuildHall's landscape parlor top bar:
 * - Framed Back button
 * - Round + Phase pill with live breathing beacon
 * - Viewing/Active player animated Cash + Net Worth ticker
 * - Optional Free Parking Jackpot pill
 * - Compact scrollable Player Roster chips with active & bot indicators
 * - Logs, Online Chat, Rules, Sound Toggle, and Canonical Guild Menu button
 */
@Composable
fun MonopolyLandscapeTopHud(
    state: MonopolyGameState,
    viewingPlayerId: String?,
    soundEnabled: Boolean,
    showChatButton: Boolean,
    unreadChatCount: Int,
    isPersian: Boolean,
    onBackPressed: () -> Unit,
    onOpenLogs: () -> Unit,
    onShowRules: () -> Unit,
    onOpenChat: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenMatchMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val phase = state.phaseEnum()
    val focusPlayer = state.playerById(viewingPlayerId) ?: state.activePlayer ?: state.players.firstOrNull()
    val netWorth = focusPlayer?.let { MonopolyEngine.calculateNetWorth(state, it.id) } ?: 0

    Surface(
        color = MahoganyInk,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("monopoly_landscape_top_hud"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(DarkLacquerSurface, MahoganyInk)))
                .statusBarsPadding()
                .displayCutoutPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                GuildTopHudIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.leaveButton,
                    onClick = {
                        haptics.cardTap()
                        onBackPressed()
                    },
                    testTag = "monopoly_hud_back_btn",
                )

                // Round + Phase badge with live beacon
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = DarkLacquerSurfaceVariant,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier.height(30.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = MonopolyStrings.roundLabel(isPersian, state.roundNumber),
                            color = BurnishedGoldBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                        )
                        LiveBeaconDot(
                            color = when (phase) {
                                MonopolyPhase.AUCTION, MonopolyPhase.DEBT_RECOVERY -> LacquerRed
                                else -> ImperialJade
                            },
                            size = 5.dp,
                        )
                        Text(
                            text = MonopolyStrings.phaseLabel(phase, isPersian),
                            color = WarmIvoryText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }

                // Focus Player Cash + Net Worth animated odometer pill
                if (focusPlayer != null) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = ImperialJade.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, ImperialJade.copy(alpha = 0.82f)),
                        modifier = Modifier.height(30.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            GuildAnimatedCounterText(
                                numericValue = focusPlayer.cash,
                                formattedText = "$${focusPlayer.cash}",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = BurnishedGoldBright,
                            )
                            GuildAnimatedCounterText(
                                numericValue = netWorth,
                                formattedText = "${MonopolyStrings.netWorthLabel(isPersian)} $$netWorth",
                                style = TextStyle(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = WarmIvoryText.copy(alpha = 0.88f),
                            )
                        }
                    }
                }

                // Optional Free Parking Jackpot badge when active
                if (state.config.freeParkingJackpotEnabled && state.freeParkingPot > 0) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = MonopolyPalette.FreeParkingGold.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.80f)),
                        modifier = Modifier.height(30.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalParking,
                                contentDescription = MonopolyStrings.freeParkingPot(isPersian, state.freeParkingPot),
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(13.dp),
                            )
                            GuildAnimatedCounterText(
                                numericValue = state.freeParkingPot,
                                formattedText = "$${state.freeParkingPot}",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = BurnishedGoldBright,
                            )
                        }
                    }
                }

                // Compact Player Roster Strip
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (player in state.players) {
                        val isActive = state.activePlayer?.id == player.id
                        val seatColor = MonopolyPalette.seatColor(player.seatIndex)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isActive) seatColor.copy(alpha = 0.34f) else DarkLacquerSurfaceVariant.copy(alpha = 0.72f),
                            border = BorderStroke(
                                width = if (isActive) 1.4.dp else 0.8.dp,
                                color = if (isActive) BurnishedGoldBright else seatColor.copy(alpha = 0.6f),
                            ),
                            modifier = Modifier.heightIn(min = 30.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                PixelAvatarMedallion(
                                    avatarId = player.avatarId,
                                    ringColor = seatColor,
                                    size = 20.dp,
                                    isActive = isActive,
                                    isBot = player.isBot || player.disconnectedBotTakeover,
                                )
                                Column {
                                    Text(
                                        text = player.name,
                                        color = if (player.bankrupt) WarmIvoryText.copy(alpha = 0.4f) else WarmIvoryText,
                                        fontSize = 9.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    )
                                    Text(
                                        text = if (player.bankrupt) {
                                            MonopolyStrings.bankruptBadge(isPersian)
                                        } else {
                                            "$${player.cash}"
                                        },
                                        color = if (player.bankrupt) LacquerRed else BurnishedGoldBright,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                    )
                                }
                            }
                        }
                    }
                }

                GuildTopHudDivider()

                // Right Utility Controls
                GuildTopHudIconButton(
                    icon = Icons.Default.History,
                    contentDescription = MonopolyStrings.logsTitle(isPersian),
                    onClick = {
                        haptics.cardTap()
                        onOpenLogs()
                    },
                    testTag = "monopoly_hud_logs_btn",
                )
                if (showChatButton) {
                    GuildTopHudIconButton(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = if (isPersian) "گفتگو" else "Chat",
                        badgeText = if (unreadChatCount > 0) unreadChatCount.coerceAtMost(99).toString() else null,
                        onClick = {
                            haptics.cardTap()
                            onOpenChat()
                        },
                        testTag = "monopoly_hud_chat_btn",
                    )
                }
                GuildTopHudIconButton(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = MonopolyStrings.rulesTitle(isPersian),
                    onClick = {
                        haptics.cardTap()
                        onShowRules()
                    },
                    testTag = "monopoly_hud_rules_btn",
                )
                GuildTopHudIconButton(
                    icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = if (isPersian) "جلوه‌های صوتی" else "Sound Effects",
                    onClick = {
                        haptics.cardTap()
                        onToggleSound()
                    },
                    testTag = "monopoly_hud_sound_btn",
                )
                // Canonical GuildHall Menu Button keeping default testTag = "guild_match_menu_btn"
                GuildTopHudMenuButton(
                    onClick = {
                        haptics.cardTap()
                        onOpenMatchMenu()
                    },
                )
            }
        }
    }
}
