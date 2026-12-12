package com.example.games.risk.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.ImperialJade
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskMatchOptions
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTroopLimitMode
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle

enum class RiskOptionsTagMode {
    LOBBY,
    ADVANCE_DIALOG,
    ONLINE_LOUNGE,
}

/**
 * Unified, responsive Game Options panel for Risk: Global Conquest.
 * Exposes all match rules in one structured surface: Edition / Victory Mode,
 * Contextual Map Deployment (including 2008 Official Static Setup), Troop Supply Limit,
 * Replacement / AI Bot Difficulty, and optional Pre-Match Dice Preparation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RiskMatchOptionsPanel(
    options: RiskMatchOptions,
    playerCount: Int,
    strings: RiskStringBundle,
    isHostEditable: Boolean,
    onOptionsChanged: (RiskMatchOptions) -> Unit,
    modifier: Modifier = Modifier,
    showPreparationToggle: Boolean = true,
    prepSwitchTestTag: String = "risk_prep_toggle_switch",
    useAdvanceDialogTestTags: Boolean = false,
    tagMode: RiskOptionsTagMode = if (useAdvanceDialogTestTags) RiskOptionsTagMode.ADVANCE_DIALOG else RiskOptionsTagMode.LOBBY,
    showOuterCard: Boolean = true,
) {
    val safe = options.normalized()
    val isDark = LocalIsDarkTheme.current
    val fa = strings.isPersian
    val haptics = rememberBoardHaptics()

    val update: (RiskMatchOptions) -> Unit = { candidate ->
        if (isHostEditable) {
            haptics.cardTap()
            onOptionsChanged(candidate.normalized())
        }
    }

    val panelBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (showOuterCard) 12.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header & Host / Guest indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.matchOptionsHeader,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (fa) 0.sp else 0.6.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (!isHostEditable) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = strings.hostReadOnlyOptionsNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Live configured ruleset summary strip
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("risk_options_summary_strip"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                strings.setupShortSummary(safe).forEach { chipLabel ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(0.9.dp, BurnishedGold.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = chipLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

            // 1. Edition / Victory Mode
            RiskOptionsSectionLabel(
                title = strings.victoryModeHeader,
                icon = Icons.Default.EmojiEvents,
                isPersian = fa,
            )
            val editionItems = listOf(
                Triple(
                    RiskVictoryMode.WORLD_DOMINATION,
                    Icons.Default.Public,
                    LacquerRed,
                ),
                Triple(
                    RiskVictoryMode.SECRET_MISSIONS,
                    Icons.Default.Visibility,
                    ImperialJade,
                ),
                Triple(
                    RiskVictoryMode.REVISED_COMMAND_ROOM,
                    Icons.Default.MilitaryTech,
                    BurnishedGold,
                ),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                editionItems.forEachIndexed { idx, (mode, icon, accent) ->
                    val modeTag = when (tagMode) {
                        RiskOptionsTagMode.ADVANCE_DIALOG -> "advance_risk_mode_${mode.name}"
                        RiskOptionsTagMode.ONLINE_LOUNGE -> "risk_online_victory_mode_${mode.name}"
                        RiskOptionsTagMode.LOBBY -> "risk_victory_mode_$idx"
                    }
                    RiskOptionChoiceCard(
                        title = strings.victoryModeTitle(mode),
                        description = strings.victoryModeDesc(mode),
                        icon = icon,
                        selected = safe.victoryMode == mode,
                        enabled = isHostEditable,
                        accent = accent,
                        isDark = isDark,
                        onClick = { update(safe.copy(victoryMode = mode)) },
                        modifier = Modifier.testTag(modeTag),
                    )
                }
            }

            // 2. Contextual Map Deployment: 2008 Balanced Random vs Static Setup OR Classic Auto vs Manual Draft
            if (safe.victoryMode == RiskVictoryMode.REVISED_COMMAND_ROOM) {
                RiskOptionsSectionLabel(
                    title = strings.mapDeploymentHeader,
                    icon = Icons.Default.GridView,
                    isPersian = fa,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RiskCompactTileCard(
                        title = strings.revisedDeploymentBalancedTitle,
                        description = strings.revisedDeploymentBalancedDesc,
                        icon = Icons.Default.AutoAwesome,
                        selected = !safe.revisedStaticSetup,
                        enabled = isHostEditable,
                        accent = ImperialJade,
                        isDark = isDark,
                        onClick = { update(safe.copy(revisedStaticSetup = false)) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("risk_revised_setup_random"),
                    )
                    RiskCompactTileCard(
                        title = strings.revisedDeploymentStaticTitle,
                        description = strings.revisedDeploymentStaticDesc,
                        icon = Icons.Default.GridView,
                        selected = safe.revisedStaticSetup,
                        enabled = isHostEditable,
                        accent = BurnishedGold,
                        isDark = isDark,
                        onClick = { update(safe.copy(revisedStaticSetup = true)) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("risk_revised_setup_static"),
                    )
                }
                if (safe.revisedStaticSetup && playerCount !in 3..5) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("risk_static_setup_count_note"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.staticSetupRequires3To5Hint,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            } else {
                RiskOptionsSectionLabel(
                    title = strings.setupStyleHeader,
                    icon = Icons.Default.Map,
                    isPersian = fa,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        Triple(RiskSetupStyle.AUTO_DEAL, Icons.Default.AutoAwesome, ImperialJade),
                        Triple(RiskSetupStyle.MANUAL_DRAFT, Icons.Default.Map, BurnishedGold),
                    ).forEachIndexed { idx, (style, icon, accent) ->
                        RiskCompactTileCard(
                            title = strings.setupStyleTitle(style),
                            description = strings.setupStyleDesc(style),
                            icon = icon,
                            selected = safe.setupStyle == style,
                            enabled = isHostEditable,
                            accent = accent,
                            isDark = isDark,
                            onClick = { update(safe.copy(setupStyle = style)) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("risk_setup_style_$idx"),
                        )
                    }
                }
            }

            // 3. Troop Supply Limit (Physical piece limit per color)
            RiskOptionsSectionLabel(
                title = strings.troopLimitHeader,
                icon = Icons.Default.Shield,
                isPersian = fa,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RiskTroopLimitMode.entries.forEach { limitMode ->
                    val accent = when (limitMode) {
                        RiskTroopLimitMode.UNLIMITED -> ImperialJade
                        RiskTroopLimitMode.OFFICIAL_REVISED_80 -> BurnishedGold
                        RiskTroopLimitMode.OFFICIAL_CLASSIC_180 -> LacquerRed
                    }
                    RiskSegmentedChip(
                        label = strings.troopLimitTitle(limitMode),
                        selected = safe.troopLimitMode == limitMode,
                        enabled = isHostEditable,
                        accent = accent,
                        onClick = { update(safe.copy(troopLimitMode = limitMode)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("risk_troop_limit_${limitMode.name}"),
                    )
                }
            }
            Text(
                text = strings.troopLimitDesc(safe.troopLimitMode),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // 4. Bot Difficulty
            RiskOptionsSectionLabel(
                title = strings.botDifficultyHeader,
                icon = Icons.Default.SmartToy,
                isPersian = fa,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RiskBotDifficulty.entries.forEachIndexed { idx, diff ->
                    val diffTag = when (tagMode) {
                        RiskOptionsTagMode.ADVANCE_DIALOG -> "advance_risk_bot_${diff.name}"
                        RiskOptionsTagMode.ONLINE_LOUNGE -> "risk_online_bot_difficulty_${diff.name}"
                        RiskOptionsTagMode.LOBBY -> "risk_bot_difficulty_$idx"
                    }
                    val accent = when (diff) {
                        RiskBotDifficulty.EASY -> ImperialJade
                        RiskBotDifficulty.MEDIUM -> BurnishedGold
                        RiskBotDifficulty.HARD -> LacquerRed
                    }
                    RiskSegmentedChip(
                        label = diff.title(fa),
                        selected = safe.botDifficulty == diff,
                        enabled = isHostEditable,
                        accent = accent,
                        onClick = { update(safe.copy(botDifficulty = diff)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(diffTag),
                    )
                }
            }

            // 5. Pre-Match Dice Preparation
            if (showPreparationToggle) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                RiskPreparationOptionRow(
                    enabled = safe.preparationStageEnabled,
                    isHostEditable = isHostEditable,
                    isPersian = fa,
                    switchTestTag = prepSwitchTestTag,
                    onToggle = { checked -> update(safe.copy(preparationStageEnabled = checked)) },
                )
            }
        }
    }

    if (showOuterCard) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.65f)),
            modifier = modifier.fillMaxWidth(),
        ) {
            panelBody()
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            panelBody()
        }
    }
}
