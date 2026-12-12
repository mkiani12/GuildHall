package com.example.games.chinatown.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.ChinatownPalette
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.games.chinatown.model.ChinatownBotDifficulty
import com.example.games.chinatown.model.DiplomacyStance
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOfferIntent

/**
 * Lobby card allowing the host to configure Easy / Medium / Hard intelligence for Chinatown bots.
 */
@Composable
fun ChinatownBotDifficultySelectorCard(
    selectedDifficulty: ChinatownBotDifficulty,
    onSelectDifficulty: (ChinatownBotDifficulty) -> Unit,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = null,
                    tint = if (isDark) BurnishedGoldBright else LacquerRed,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (isPersian) "سطح هوش و دیپلماسی ربات‌ها" else "SMART BOT STRATEGY & DIPLOMACY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = if (isPersian) 0.sp else 0.7.sp,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChinatownBotDifficulty.entries.forEach { diff ->
                    val selected = diff == selectedDifficulty
                    val accent = when (diff) {
                        ChinatownBotDifficulty.EASY -> ImperialJade
                        ChinatownBotDifficulty.MEDIUM -> BurnishedGold
                        ChinatownBotDifficulty.HARD -> LacquerRed
                    }
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            onSelectDifficulty(diff)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) BurnishedGoldBright else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("chinatown_bot_diff_${diff.name}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = diff.title(isPersian),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Text(
                text = selectedDifficulty.description(isPersian),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Compact chips displaying a bot seat's difficulty tier, negotiation persona, and live stance.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChinatownBotMetaRow(
    bot: PlayerState,
    stance: DiplomacyStance,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val diff = bot.botDifficultyEnum()
    val persona = bot.botPersonaEnum()
    val (stanceBg, stanceFg) = stanceColors(stance, isDark)

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (isDark) ChinatownPalette.Cobalt_FF1F4E6A else BurnishedGoldContainer.copy(alpha = 0.7f),
            border = BorderStroke(0.8.dp, if (isDark) BurnishedGoldBright.copy(alpha = 0.45f) else HairlineSepia),
        ) {
            Text(
                text = "${diff.shortLabel(isPersian)} · ${persona.shortLabel(isPersian)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = if (isDark) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = stanceBg,
            border = BorderStroke(0.8.dp, stanceFg.copy(alpha = 0.5f)),
        ) {
            Text(
                text = stance.label(isPersian),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = stanceFg,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

/**
 * Localized intent badge / pitch line surfaced on bot trade offers.
 */
@Composable
fun ChinatownOfferIntentBadge(
    intent: TradeOfferIntent,
    isPersian: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val accent = when (intent) {
        TradeOfferIntent.WIN_WIN_SWAP,
        TradeOfferIntent.ALLIANCE_DEAL -> if (isDark) ChinatownPalette.Emerald_FF7BE0B8 else ImperialJade
        TradeOfferIntent.COMPLEX_BUNDLE,
        TradeOfferIntent.MONOPOLY_PUSH,
        TradeOfferIntent.FAIR_COUNTER -> if (isDark) BurnishedGoldBright else BurnishedGold
        TradeOfferIntent.STRATEGIC_SALE,
        TradeOfferIntent.LEADER_TAX -> if (isDark) ChinatownPalette.Crimson_FFFF8A80 else LacquerRed
        TradeOfferIntent.CASH_BUYOUT -> MaterialTheme.colorScheme.primary
    }
    val container = when {
        isDark -> ChinatownPalette.Amber_FF372419
        else -> accent.copy(alpha = 0.11f)
    }

    Surface(
        shape = RoundedCornerShape(if (compact) 7.dp else 9.dp),
        color = container,
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 2.dp else 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = if (compact) Icons.Default.Handshake else Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(if (compact) 11.dp else 14.dp),
            )
            Text(
                text = if (compact) intent.badgeLabel(isPersian) else "${intent.badgeLabel(isPersian)} · ${intent.pitchLine(isPersian)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (isDark) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun stanceColors(stance: DiplomacyStance, isDark: Boolean): Pair<Color, Color> = when (stance) {
    DiplomacyStance.ALLY -> if (isDark) {
        ChinatownPalette.AlphaE6Jade_E6144232 to ChinatownPalette.Emerald_FF7BE0B8
    } else {
        ImperialJade.copy(alpha = 0.14f) to ImperialJade
    }
    DiplomacyStance.FRIENDLY -> if (isDark) {
        ChinatownPalette.Emerald_FF6B9762.copy(alpha = 0.22f) to ChinatownPalette.Emerald_FF7BE0B8
    } else {
        ImperialJade.copy(alpha = 0.10f) to ImperialJade
    }
    DiplomacyStance.NEUTRAL -> if (isDark) {
        ChinatownPalette.Amber_FF372419 to ChinatownPalette.Sepia_FFE5D4BE
    } else {
        BurnishedGoldContainer.copy(alpha = 0.5f) to HairlineSepia
    }
    DiplomacyStance.WARY -> if (isDark) {
        ChinatownPalette.Amber_FF3E291D to BurnishedGoldBright
    } else {
        BurnishedGold.copy(alpha = 0.16f) to BurnishedGold
    }
    DiplomacyStance.RIVAL -> if (isDark) {
        ChinatownPalette.Crimson_FF7B1C1C.copy(alpha = 0.45f) to ChinatownPalette.Crimson_FFFF8A80
    } else {
        LacquerRed.copy(alpha = 0.14f) to LacquerRed
    }
}
