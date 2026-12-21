package com.example.games.mars.ui.components

import com.example.core.theme.MarsPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.OnLacquerRed
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsPlayedCardHistoryItem
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.engine.MarsTableauIntelHelper
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTag
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

/**
 * Guided Generation 1 Corporation & Initial 10-Card Research Selection Overlay.
 * Sits over the deep-space cosmos tabletop with authentic physical Corporation Cards
 * (gold-rimmed headers, official resource cubes, brown production boxes, tag medallions)
 * and physical Project Cards.
 */
@Composable
fun MarsCorpSelectionOverlay(
    player: MarsPlayerState,
    strings: MarsStringBundle,
    onConfirm: (corpId: String, keptCardIds: List<String>, preludeIds: List<String>) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var selectedCorpId by remember(player.id) { mutableStateOf(player.offeredCorpIds.firstOrNull() ?: MarsCorpCatalog.BEGINNER) }
    var selectedCardIds by remember(player.id) { mutableStateOf(setOf<String>()) }
    var selectedPreludeIds by remember(player.id) { mutableStateOf(setOf<String>()) }

    val corp = MarsCorpCatalog.get(selectedCorpId)
    val effectiveKept = if (corp.isBeginner) player.offeredCardIds.toSet() else selectedCardIds
    val totalCardCost = if (corp.isBeginner) 0 else effectiveKept.size * 3
    val remainingMc = corp.startingMc - totalCardCost
    val hasPreludes = player.offeredPreludeIds.isNotEmpty()
    val requiredPreludes = minOf(2, player.offeredPreludeIds.size)
    val prelimReady = !hasPreludes || selectedPreludeIds.size == requiredPreludes
    val canConfirm = remainingMc >= 0 && prelimReady

    TabletopAtmosphereBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("mars_corp_select_overlay"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Header with GuildHall Gold Rim & Live Budget Summary
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MarsTokens.uiGoldBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${player.name} · ${strings.corpSelectTitle}",
                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = strings.corpSelectSubtitle,
                            fontFamily = MarsTokens.bodyFont(strings.isPersian),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (remainingMc >= 0) MaterialTheme.colorScheme.surfaceVariant else MarsTokens.TempCoral.copy(alpha = 0.16f),
                        border = BorderStroke(1.4.dp, if (remainingMc >= 0) BurnishedGold else MarsTokens.TempCoral),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MarsOfficialResourceCube(type = MarsResourceType.MC, size = 20.dp)
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (strings.isPersian) "بودجه شروع" else "START M€",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Text(
                                    text = "$remainingMc M€",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (remainingMc >= 0) MarsTokens.uiAccentGold else MarsTokens.TempCoral,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            // Scrollable Body: Step 1 Corporations + Step 2 Starting Projects
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("mars_corp_select_list"),
            ) {
                item {
                    SectionStepHeader(
                        stepNumber = "1",
                        title = if (strings.isPersian) "شرکت خود را انتخاب کنید" else "Choose Your Megacorporation",
                        subtitle = if (strings.isPersian) "توانایی ویژه و منابع اولیه هر شرکت را مقایسه کنید" else "Compare starting treasury, production boxes, and corporate powers",
                        isPersian = strings.isPersian,
                    )
                }

                items(items = player.offeredCorpIds, key = { "corp_$it" }) { cid ->
                    val c = MarsCorpCatalog.get(cid)
                    val isSel = cid == selectedCorpId
                    val accent = Color(c.accentHex)
                    // Authentic Terraforming Mars Corporation Card styling
                    Surface(
                        onClick = { selectedCorpId = cid },
                        shape = RoundedCornerShape(14.dp),
                        color = MarsPalette.Navy_FF1F222A,
                        border = BorderStroke(
                            width = if (isSel) 2.5.dp else 1.2.dp,
                            color = if (isSel) MarsTokens.CopperBright else accent.copy(alpha = 0.65f),
                        ),
                        shadowElevation = if (isSel) 8.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mars_corp_option_$cid"),
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(3.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    Brush.verticalGradient(listOf(MarsPalette.Ivory_FFF2ECE0, MarsPalette.Sepia_FFDDD3C2)),
                                ),
                        ) {
                            // Corporation Gold/Faction Header Band
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(listOf(MarsPalette.Navy_FF1D222B, accent.copy(alpha = 0.85f))),
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(if (isSel) MarsTokens.CopperBright else accent.copy(alpha = 0.35f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (isSel) Icons.Default.Check else Icons.Default.Business,
                                            contentDescription = null,
                                            tint = if (isSel) MarsPalette.Amber_FF140B05 else Color.White,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = c.name(strings.isPersian).uppercase(),
                                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val corpBadge = MarsTokens.corpExpansionBadge(c, strings.isPersian)
                                        Text(
                                            text = if (corpBadge != null) {
                                                if (strings.isPersian) "شرکت $corpBadge" else "$corpBadge CORPORATION"
                                            } else {
                                                if (strings.isPersian) "کارت شرکت" else "CORPORATION"
                                            },
                                            fontFamily = MarsTokens.telemetryMonoFont(),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (corpBadge != null) MarsTokens.corpExpansionColor(c) else MarsTokens.CopperBright,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                if (isSel) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MarsTokens.CopperBright,
                                    ) {
                                        Text(
                                            text = if (strings.isPersian) "انتخاب شد" else "SELECTED",
                                            fontFamily = MarsTokens.telemetryMonoFont(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MarsPalette.Amber_FF140B05,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CorpStartingBundleChips(corp = c, isPersian = strings.isPersian)
                                Text(
                                    text = c.ability(strings.isPersian),
                                    fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MarsPalette.Navy_FF1A1D22,
                                )
                            }
                        }
                    }
                }

                if (hasPreludes) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        SectionStepHeader(
                            stepNumber = "2",
                            title = if (strings.isPersian) {
                                "انتخاب ۲ کارت پیش‌درآمد (${selectedPreludeIds.size}/$requiredPreludes رایگان)"
                            } else {
                                "Choose $requiredPreludes Prelude Cards (${selectedPreludeIds.size}/$requiredPreludes Free)"
                            },
                            subtitle = if (strings.isPersian) {
                                "۲ کارت از ۴ کارت پیش‌درآمد را رایگان برای شروع قوی‌تر انتخاب کنید"
                            } else {
                                "Pick $requiredPreludes of 4 Prelude cards for free — played right after setup"
                            },
                            isPersian = strings.isPersian,
                        )
                    }

                    items(player.offeredPreludeIds, key = { "pre_$it" }) { pid ->
                        val spec = MarsCardCatalog.get(pid) ?: return@items
                        val isPicked = pid in selectedPreludeIds
                        MarsWideSelectableCard(
                            card = spec,
                            effectiveCost = spec.cost,
                            isSelected = isPicked,
                            isPersian = strings.isPersian,
                            strings = strings,
                            badgeText = when {
                                isPicked -> if (strings.isPersian) "انتخاب شد (پیش‌درآمد)" else "PRELUDE PICKED"
                                else -> if (strings.isPersian) "لمس برای انتخاب پیش‌درآمد" else "TAP TO PICK PRELUDE"
                            },
                            onClick = {
                                haptics.cardTap()
                                selectedPreludeIds = if (isPicked) {
                                    selectedPreludeIds - pid
                                } else if (selectedPreludeIds.size < requiredPreludes) {
                                    selectedPreludeIds + pid
                                } else {
                                    (selectedPreludeIds.drop(1) + pid).toSet()
                                }
                            },
                            cardTestTag = "mars_prelude_option_$pid",
                        )
                    }
                }

                item {
                    Spacer(Modifier.height(6.dp))
                    SectionStepHeader(
                        stepNumber = if (hasPreludes) "3" else "2",
                        title = if (corp.isBeginner) {
                            if (strings.isPersian) "۱۰ کارت اولیه رایگان (شرکت آغازگر)" else "All 10 Starting Projects Included Free"
                        } else {
                            if (strings.isPersian) "پروژه‌های اولیه را بخرید (${effectiveKept.size}/۱۰ · $totalCardCost M€)" else "Select Starting Projects (${effectiveKept.size}/10 · $totalCardCost M€)"
                        },
                        subtitle = if (corp.isBeginner) {
                            if (strings.isPersian) "شرکت آغازگر همه کارت‌ها را رایگان نگه می‌دارد" else "Beginner Corp keeps all 10 cards at zero cost"
                        } else {
                            if (strings.isPersian) "هر کارت ۳ M€ از بودجه اولیه شما کسر می‌کند" else "Tap any project card to keep it for 3 M€"
                        },
                        isPersian = strings.isPersian,
                    )
                }

                items(items = player.offeredCardIds, key = { "offer_$it" }) { cid ->
                    val spec = MarsCardCatalog.get(cid) ?: return@items
                    val isKept = cid in effectiveKept
                    MarsWideSelectableCard(
                        card = spec,
                        effectiveCost = spec.cost,
                        isSelected = isKept,
                        isPersian = strings.isPersian,
                        strings = strings,
                        badgeText = when {
                            corp.isBeginner -> if (strings.isPersian) "رایگان (شامل‌شده)" else "INCLUDED FREE"
                            isKept -> if (strings.isPersian) "خریداری شد (۳ M€)" else "KEEPING (3 M€)"
                            else -> if (strings.isPersian) "لمس برای خرید (۳ M€)" else "TAP TO KEEP (3 M€)"
                        },
                        onClick = {
                            if (!corp.isBeginner) {
                                haptics.cardTap()
                                selectedCardIds = if (isKept) selectedCardIds - cid else selectedCardIds + cid
                            }
                        },
                    )
                }
            }

            // Sticky Confirm Bar (GuildHall Beveled Lacquer CTA)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MarsTokens.uiGoldBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BeveledLacquerCtaButton(
                    onClick = {
                        haptics.milestoneConfirm()
                        onConfirm(selectedCorpId, effectiveKept.toList(), selectedPreludeIds.toList())
                    },
                    enabled = canConfirm,
                    shimmer = canConfirm,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("mars_confirm_corp_btn"),
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = OnLacquerRed, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (!prelimReady) {
                            if (strings.isPersian) {
                                "ابتدا $requiredPreludes پیش‌درآمد انتخاب کنید (${selectedPreludeIds.size}/$requiredPreludes)"
                            } else {
                                "Pick $requiredPreludes Preludes First (${selectedPreludeIds.size}/$requiredPreludes)"
                            }
                        } else {
                            "${strings.confirmSelectionBtn} · $remainingMc M€"
                        },
                        fontFamily = MarsTokens.displayFont(strings.isPersian),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OnLacquerRed,
                    )
                }
            }
        }
    }
}

/**
 * Clean, Focused Card Drafting & Research Buy Phase Layout.
 *
 * Implements a strict two-zone tabletop hierarchy separated by a tactile copper accent border:
 * - Zone 1 (Top / Focused Primary): Potential Draft Targets (or Research Buy pack) with live
 *   draft pass-direction indicator, global parameter telemetry mini-strip, and brushed-copper selection highlight.
 * - Tactile Copper Accent Separator Bar: Embossed metallic copper bezel separating draft targets from hand cards.
 * - Zone 2 (Bottom / Recessed Synergy Tray with Tactile Copper Border): Current Hand Cards &
 *   Already-Drafted Cards so players can inspect tag/requirement synergies at a glance without leaving the draft!
 */
@Composable
fun MarsResearchPhaseOverlay(
    state: MarsMatchState,
    player: MarsPlayerState,
    strings: MarsStringBundle,
    onPickDraft: (String) -> Unit,
    onConfirmBuy: (List<String>) -> Unit,
    phaseOverrideStage: MarsTurnTrackerStage? = null,
    onViewMap: (() -> Unit)? = null,
    selectedDraftCardId: String? = null,
    onSelectedDraftCardIdChange: ((String?) -> Unit)? = null,
    selectedBuyCardIds: Set<String>? = null,
    onSelectedBuyCardIdsChange: ((Set<String>) -> Unit)? = null,
) {
    val isDraft = state.phase == MarsPhase.MARS_RESEARCH_DRAFT
    var internalPickedSingle by remember(player.id, player.draftPackIds) { mutableStateOf<String?>(null) }
    var internalBuySelection by remember(player.id, player.offeredCardIds) { mutableStateOf(setOf<String>()) }
    val pickedSingle = if (onSelectedDraftCardIdChange != null) selectedDraftCardId else internalPickedSingle
    val setPickedSingle: (String?) -> Unit = onSelectedDraftCardIdChange ?: { internalPickedSingle = it }
    val buySelection = if (onSelectedBuyCardIdsChange != null) (selectedBuyCardIds ?: emptySet()) else internalBuySelection
    val setBuySelection: (Set<String>) -> Unit = onSelectedBuyCardIdsChange ?: { internalBuySelection = it }
    val selfDetailedVp = remember(state, player.id) {
        MarsRulesEngine.calculateDetailedVpStandings(state).firstOrNull { it.summary.playerId == player.id }
    }
    var isHandTrayExpanded by remember { mutableStateOf(true) }
    var selectedShelfTab by remember(player.id) { mutableIntStateOf(0) } // 0 = Hand & Draft, 1 = Played & Tags
    var inspectingCard by remember { mutableStateOf<MarsCardSpec?>(null) }
    var inspectingPlayedItem by remember { mutableStateOf<MarsPlayedCardHistoryItem?>(null) }
    val rivals = remember(state.players, state.generation, player.id) {
        MarsRulesEngine.orderedRivalsForDraft(state, player.id)
    }
    val passTarget = remember(state.players, state.generation, player.id) {
        MarsRulesEngine.draftPassTargetPlayer(state, player.id)
    }
    val selfSnapshot = remember(
        state.structuredLog.size,
        player.playedCardIds,
        player.playedEventIds,
        player.corporationId,
        player.cardResources,
    ) {
        MarsTableauIntelHelper.buildPlayerSnapshot(state, player)
    }
    var isRivalsStripExpanded by remember(state.phase, rivals.size) {
        mutableStateOf(isDraft && rivals.isNotEmpty())
    }
    var showRivalsDetailDialog by remember { mutableStateOf(false) }
    var detailFocusPlayerId by remember { mutableStateOf<String?>(null) }
    var detailInitialTag by remember { mutableStateOf<MarsTag?>(null) }
    var showHistoryLogDialog by remember { mutableStateOf(false) }
    val haptics = rememberBoardHaptics()

    val buyCost = buySelection.size * 3
    val canAffordBuy = MarsRulesEngine.maxBuyingPower(player, false, false) >= buyCost

    val copperBorderBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                MarsTokens.CopperDeep,
                MarsTokens.CopperPrimary,
                MarsTokens.CopperBright,
                MarsTokens.CopperPrimary,
                MarsTokens.CopperDeep,
            ),
        )
    }

    // Cards already in player's hand + newly drafted cards this generation (for synergy reference)
    val synergyCards = remember(player.draftPickedIds, player.handCardIds) {
        buildList {
            player.draftPickedIds.forEach { add(it to true) }
            player.handCardIds.forEach { add(it to false) }
        }
    }

    TabletopAtmosphereBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("mars_research_overlay"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Focused Drafting Telemetry Header (GuildHall Gold Trimmed)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(copperBorderBrush),
                )
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.genShort} ${state.generation} · ${if (isDraft) strings.draftTitle else strings.researchBuyTitle}",
                                fontFamily = MarsTokens.displayFont(strings.isPersian),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = MarsTokens.uiAccentGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isDraft) {
                                    val dir = if (state.generation % 2 == 0) {
                                        if (strings.isPersian) "ساعتگرد ←" else "Clockwise →"
                                    } else {
                                        if (strings.isPersian) "→ پادساعتگرد" else "← Counter-Clockwise"
                                    }
                                    val targetSuffix = passTarget?.name?.let { " $it" }.orEmpty()
                                    if (strings.isPersian) {
                                        "${player.name}: ۱ کارت برای درفت انتخاب کنید · پاس $dir$targetSuffix (${player.draftPickedIds.size}/۴)"
                                    } else {
                                        "${player.name}: Pick 1 draft target · Pass $dir$targetSuffix (${player.draftPickedIds.size}/4 drafted)"
                                    }
                                } else {
                                    if (strings.isPersian) {
                                        "${player.name}: پروژه‌های دلخواه را با ۳ M€ بخرید"
                                    } else {
                                        "${player.name}: Tap projects to buy for 3 M€ each (or keep 0)"
                                    }
                                },
                                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (onViewMap != null) {
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    onViewMap()
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = BurnishedGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.2.dp, BurnishedGoldBright),
                                modifier = Modifier.testTag("mars_research_view_map_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Map,
                                        contentDescription = strings.viewMapBtn,
                                        tint = MarsTokens.uiAccentGold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = strings.viewMapBtn,
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MarsTokens.uiAccentGold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        // Official M€ Treasury Pill (Single-line non-wrapping badge)
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.2.dp, BurnishedGold),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                MarsOfficialResourceCube(type = MarsResourceType.MC, size = 17.dp)
                                Text(
                                    text = "${player.resources.mc} M€",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MarsTokens.uiAccentGold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    // Mini Mars Global Telemetry Context Strip + Rival State Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MiniDraftTelemetryBadge(
                            icon = { MarsThermometerIcon(size = 13.dp) },
                            value = "${state.temperature}°C",
                        )
                        MiniDraftTelemetryBadge(
                            icon = { MarsOxygenBadgeIcon(size = 13.dp) },
                            value = "${state.oxygen}% O₂",
                        )
                        MiniDraftTelemetryBadge(
                            icon = { MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 13.dp) },
                            value = "${state.oceansPlaced}/9",
                        )
                        MiniDraftTelemetryBadge(
                            icon = { MarsTrGlobeIcon(size = 13.dp) },
                            value = "TR ${player.tr}",
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BurnishedGold.copy(alpha = 0.20f),
                            border = BorderStroke(0.9.dp, BurnishedGold),
                            modifier = Modifier
                                .semantics(mergeDescendants = true) {}
                                .testTag("mars_draft_self_vp_badge"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = strings.vpSectionTitle,
                                    tint = MarsTokens.uiAccentGold,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "${selfDetailedVp?.summary?.totalVp ?: player.tr} VP",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MarsTokens.uiAccentGold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        if (rivals.isNotEmpty()) {
                            Surface(
                                onClick = { isRivalsStripExpanded = !isRivalsStripExpanded },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isRivalsStripExpanded) MarsTokens.TrackCopperMid else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    0.9.dp,
                                    if (isRivalsStripExpanded) BurnishedGold else MarsTokens.uiGoldBorder,
                                ),
                                modifier = Modifier.testTag("mars_draft_rivals_toggle_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = strings.rivalsTitle,
                                        tint = if (isRivalsStripExpanded) MarsTokens.ParchmentEdgeHighlight else MarsTokens.uiAccentGold,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = strings.draftRivalsBtn(rivals.size),
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isRivalsStripExpanded) MarsTokens.ParchmentEdgeHighlight else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Icon(
                                        imageVector = if (isRivalsStripExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = if (isRivalsStripExpanded) MarsTokens.ParchmentEdgeHighlight else MarsTokens.uiAccentGold,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }

                        // Always-accessible Cards & Tags Inspector (Own + Rivals) during Draft & Research Buy
                        Surface(
                            onClick = {
                                detailFocusPlayerId = if (rivals.isEmpty()) player.id else null
                                detailInitialTag = null
                                showRivalsDetailDialog = true
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.9.dp, BurnishedGold),
                            modifier = Modifier.testTag("mars_draft_cards_tags_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Style,
                                    contentDescription = strings.cardsAndTagsBtn,
                                    tint = MarsTokens.uiAccentGold,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "${strings.cardsAndTagsBtn} (${selfSnapshot.totalPlayedCards})",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        // Always-accessible Full Generation & Played-Cards Telemetry History during Draft & Research Buy
                        Surface(
                            onClick = { showHistoryLogDialog = true },
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.9.dp, MarsTokens.uiGoldBorder),
                            modifier = Modifier.testTag("mars_draft_history_log_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = strings.historyLogBtn,
                                    tint = MarsTokens.uiAccentGold,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = strings.historyLogBtn,
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                    MarsCopperTurnPhaseTracker(
                        state = state,
                        strings = strings,
                        overrideStage = phaseOverrideStage,
                        compact = true,
                    )
                }
                MarsCompactSelfTagStrip(
                    snapshot = selfSnapshot,
                    strings = strings,
                    onTapTag = { tag ->
                        detailFocusPlayerId = player.id
                        detailInitialTag = tag
                        showRivalsDetailDialog = true
                    },
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.2.dp)
                        .background(copperBorderBrush),
                )
            }

            // 1B. Collapsible Rival State & Resource Strip for Informed Drafting
            if (rivals.isNotEmpty() && isRivalsStripExpanded) {
                MarsDraftRivalsIntelStrip(
                    state = state,
                    viewingPlayer = player,
                    strings = strings,
                    onOpenFullIntel = {
                        detailFocusPlayerId = null
                        detailInitialTag = null
                        showRivalsDetailDialog = true
                    },
                    onOpenPlayerIntel = { rivalId ->
                        detailFocusPlayerId = rivalId
                        detailInitialTag = null
                        showRivalsDetailDialog = true
                    },
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(copperBorderBrush),
                )
            }

            // 2. ZONE 1 (PRIMARY FOCUS): POTENTIAL DRAFT TARGETS
            val cardsToShow = if (isDraft) player.draftPackIds else player.offeredCardIds
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("mars_draft_targets_zone"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isDraft) {
                            if (strings.isPersian) "اهداف درفت این بسته (${cardsToShow.size} کارت)" else "POTENTIAL DRAFT TARGETS (${cardsToShow.size} IN PACK)"
                        } else {
                            if (strings.isPersian) "بسته پژوهشی (${cardsToShow.size} کارت · هرکدام ۳ M€)" else "RESEARCH PACK (${cardsToShow.size} CARDS · 3 M€ EACH)"
                        },
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = MarsTokens.uiAccentGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isDraft) {
                        Text(
                            text = if (pickedSingle != null) {
                                if (strings.isPersian) "۱ انتخاب شد" else "1 SELECTED"
                            } else {
                                if (strings.isPersian) "۱ کارت انتخاب کنید" else "PICK 1"
                            },
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (pickedSingle != null) MarsTokens.uiJadeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("mars_research_cards_list"),
                ) {
                    items(cardsToShow, key = { it }) { cid ->
                        val spec = MarsCardCatalog.get(cid) ?: return@items
                        val selected = if (isDraft) pickedSingle == cid else cid in buySelection
                        MarsWideSelectableCard(
                            card = spec,
                            effectiveCost = MarsRulesEngine.effectiveCardCost(player, spec),
                            isSelected = selected,
                            isPersian = strings.isPersian,
                            strings = strings,
                            badgeText = when {
                                isDraft && selected -> if (strings.isPersian) "هدف درفت انتخاب شد" else "DRAFT TARGET LOCKED"
                                isDraft -> if (strings.isPersian) "لمس برای درفت" else "TAP TO DRAFT"
                                selected -> if (strings.isPersian) "خریداری می‌شود (۳ M€)" else "BUYING (3 M€)"
                                else -> if (strings.isPersian) "لمس برای خرید (۳ M€)" else "TAP TO BUY (3 M€)"
                            },
                            onClick = {
                                if (isDraft) {
                                    setPickedSingle(cid)
                                } else {
                                    setBuySelection(if (cid in buySelection) buySelection - cid else buySelection + cid)
                                }
                            },
                        )
                    }
                }
            }

            // 3. TACTILE GOLD/COPPER ACCENT SEPARATOR & ZONE 2: HAND CARDS & DRAFTED SYNERGY TRAY
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .testTag("mars_draft_hand_zone"),
            ) {
                // Brushed Metallic Tactile Gold/Copper Accent Border & Embossed Zone Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(copperBorderBrush),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isHandTrayExpanded = !isHandTrayExpanded }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BurnishedGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, BurnishedGold),
                        ) {
                            Text(
                                text = if (strings.isPersian) "دست شما و درفت‌شده‌ها" else "YOUR HAND & DRAFTED",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = MarsTokens.uiAccentGold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = if (strings.isPersian) {
                                "${player.handCardIds.size} دست · ${player.draftPickedIds.size} درفت"
                            } else {
                                "${player.handCardIds.size} Hand · ${player.draftPickedIds.size} Drafted"
                            },
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (isHandTrayExpanded) {
                                if (strings.isPersian) "بستن" else "Hide"
                            } else {
                                if (strings.isPersian) "نمایش" else "Show"
                            },
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 9.sp,
                            color = MarsTokens.uiAccentGold,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Icon(
                            imageVector = if (isHandTrayExpanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                            contentDescription = strings.toggleHandTrayDesc,
                            tint = MarsTokens.uiAccentGold,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                // Tactile Gold-Bordered Reference Shelf (Switchable: Hand & Draft vs Played Cards & Tags)
                if (isHandTrayExpanded) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.6.dp, copperBorderBrush),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .padding(bottom = 8.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Mode Switcher Bar inside Zone 2
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 8.dp, top = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    onClick = { selectedShelfTab = 0 },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selectedShelfTab == 0) BurnishedGold.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (selectedShelfTab == 0) BurnishedGoldBright else MarsTokens.uiBorder.copy(alpha = 0.45f)),
                                    modifier = Modifier.testTag("mars_draft_shelf_tab_hand"),
                                ) {
                                    Text(
                                        text = "${strings.draftShelfHandTab} (${synergyCards.size})",
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Surface(
                                    onClick = { selectedShelfTab = 1 },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selectedShelfTab == 1) BurnishedGold.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (selectedShelfTab == 1) BurnishedGoldBright else MarsTokens.uiBorder.copy(alpha = 0.45f)),
                                    modifier = Modifier.testTag("mars_draft_shelf_tab_played"),
                                ) {
                                    Text(
                                        text = "${strings.draftShelfPlayedTab} (${selfSnapshot.totalPlayedCards})",
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Surface(
                                    onClick = {
                                        detailFocusPlayerId = null
                                        detailInitialTag = null
                                        showRivalsDetailDialog = true
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.8.dp, MarsTokens.uiGoldBorder),
                                    modifier = Modifier.testTag("mars_draft_shelf_all_players_btn"),
                                ) {
                                    Text(
                                        text = strings.allPlayersFilter,
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MarsTokens.uiAccentGold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    )
                                }
                            }

                            if (selectedShelfTab == 0) {
                                if (synergyCards.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp, horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = if (strings.isPersian) {
                                                "هنوز کارتی در دست یا درفت ندارید — کارت‌های انتخابی اینجا برای بررسی هم‌افزایی نمایش داده می‌شوند"
                                            } else {
                                                "No cards in hand yet — drafted & kept cards appear here for tag synergy reference"
                                            },
                                            fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(synergyCards, key = { (cid, drafted) -> "${if (drafted) "d" else "h"}_$cid" }) { (cid, isDrafted) ->
                                            val spec = MarsCardCatalog.get(cid) ?: return@items
                                            CompactDraftHandCard(
                                                card = spec,
                                                isNewlyDrafted = isDrafted,
                                                isPersian = strings.isPersian,
                                                onClick = { inspectingCard = spec },
                                            )
                                        }
                                    }
                                }
                            } else {
                                if (selfSnapshot.playedCardsHistory.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp, horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = strings.noPlayedCardsYet,
                                            fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.testTag("mars_draft_played_shelf_list"),
                                    ) {
                                        items(
                                            items = selfSnapshot.playedCardsHistory.reversed(),
                                            key = { "${it.sequenceOrder}_${it.cardId}" },
                                        ) { playedItem ->
                                            MarsPlayedCardShelfTile(
                                                item = playedItem,
                                                strings = strings,
                                                onClick = { inspectingPlayedItem = playedItem },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Primary Sticky Confirm Button Bar (GuildHall Beveled Lacquer CTA)
                val confirmEnabled = if (isDraft) pickedSingle != null else canAffordBuy
                BeveledLacquerCtaButton(
                    onClick = {
                        if (isDraft) {
                            pickedSingle?.let(onPickDraft)
                        } else {
                            onConfirmBuy(buySelection.toList())
                        }
                    },
                    enabled = confirmEnabled,
                    shimmer = confirmEnabled,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 10.dp)
                        .testTag("mars_research_confirm_btn"),
                ) {
                    Text(
                        text = if (isDraft) {
                            strings.pickDraftCardBtn
                        } else {
                            "${strings.confirmSelectionBtn} (${buySelection.size} · $buyCost M€)"
                        },
                        fontFamily = MarsTokens.displayFont(strings.isPersian),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = OnLacquerRed,
                    )
                }
            }
        }
    }

    // Tap-to-Inspect Hand or Played Card Modal during Drafting
    inspectingCard?.let { card ->
        MarsProjectCardInspectDialog(
            card = card,
            strings = strings,
            onDismiss = { inspectingCard = null },
        )
    }

    inspectingPlayedItem?.let { playedItem ->
        MarsProjectCardInspectDialog(
            card = playedItem.spec,
            strings = strings,
            ownerName = player.name,
            generationPlayed = playedItem.generationPlayed,
            storedResources = playedItem.storedResources,
            onDismiss = { inspectingPlayedItem = null },
        )
    }

    // Full Players, Played Cards, Tags, Resources & Productions Modal during Drafting / Buying
    if (showRivalsDetailDialog) {
        MarsRivalsDetailDialog(
            state = state,
            viewingPlayerId = player.id,
            strings = strings,
            initialFocusPlayerId = detailFocusPlayerId,
            initialSelectedTag = detailInitialTag,
            onDismiss = { showRivalsDetailDialog = false },
        )
    }

    // Full Generation-Grouped Card & Action History Modal during Drafting / Buying
    if (showHistoryLogDialog) {
        MarsTelemetryLogDialog(
            state = state,
            viewingPlayerId = player.id,
            strings = strings,
            onDismiss = { showHistoryLogDialog = false },
        )
    }
}

@Composable
private fun MiniDraftTelemetryBadge(
    icon: @Composable () -> Unit,
    value: String,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(0.8.dp, MarsTokens.uiGoldBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            icon()
            Text(
                text = value,
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Compact authentic physical card thumbnail rendered inside the copper-bordered Hand Tray
 * during the Drafting Phase so players can check tags, cost, and requirements immediately.
 */
@Composable
private fun CompactDraftHandCard(
    card: MarsCardSpec,
    isNewlyDrafted: Boolean,
    isPersian: Boolean,
    onClick: () -> Unit,
) {
    val catColor = MarsTokens.categoryColor(card.category)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = MarsPalette.Navy_FF1F222A,
        border = BorderStroke(
            width = if (isNewlyDrafted) 1.8.dp else 1.dp,
            color = if (isNewlyDrafted) MarsTokens.CopperBright else MarsPalette.Navy_FF4A505E,
        ),
        modifier = Modifier
            .width(126.dp)
            .height(94.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Brush.verticalGradient(listOf(MarsPalette.Ivory_FFF0ECE3, MarsPalette.Ivory_FFDCD4C6))),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(catColor)
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MarsOfficialCostBadge(cost = card.cost, size = 20.dp)
                Spacer(modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    card.tags.take(3).forEach { tag ->
                        MarsOfficialTagMedallion(tag = tag, size = 15.dp)
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = card.name(isPersian).uppercase(),
                    fontFamily = MarsTokens.displayFont(isPersian),
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = MarsPalette.Navy_FF181A1E,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isNewlyDrafted) MarsTokens.CopperPrimary else MarsPalette.Navy_FF2A303B,
                    ) {
                        Text(
                            text = if (isNewlyDrafted) {
                                if (isPersian) "درفت" else "DRAFTED"
                            } else {
                                if (isPersian) "دست" else "IN HAND"
                            },
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isNewlyDrafted) MarsPalette.Amber_FF140B06 else Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    val vp = formatVpBadge(card.vpFormula)
                    if (vp.isNotEmpty()) {
                        MarsOfficialVpMedallion(vpText = vp, compact = true)
                    }
                }
            }
        }
    }
}

/**
 * Pass-and-Play Privacy Handover Curtain (Unified GuildHall Styling).
 */
@Composable
fun MarsPrivacyCurtainOverlay(
    nextPlayer: MarsPlayerState,
    strings: MarsStringBundle,
    onReveal: () -> Unit,
) {
    val corp = MarsCorpCatalog.get(nextPlayer.corporationId)
    TabletopAtmosphereBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("mars_privacy_curtain"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.8.dp, BurnishedGold),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PixelAvatarMedallion(
                        avatarId = nextPlayer.avatarId,
                        ringColor = Color(nextPlayer.colorHex),
                        size = 72.dp,
                        isActive = true,
                        isBot = nextPlayer.isBot,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (strings.isPersian) "دستگاه را تحویل دهید به" else "HAND CONSOLE TO",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MarsTokens.uiAccentGold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = nextPlayer.name,
                        fontFamily = MarsTokens.displayFont(strings.isPersian),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (nextPlayer.setupConfirmed) {
                        Text(
                            text = corp.name(strings.isPersian),
                            fontFamily = MarsTokens.bodyFont(strings.isPersian),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(22.dp))
                    BeveledLacquerCtaButton(
                        onClick = onReveal,
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.readyHandoverBtn,
                            color = OnLacquerRed,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Endgame Terraforming Ceremony & VP Category Breakdown Overlay (Unified GuildHall Styling).
 */
@Composable
fun MarsEndgameCeremonyOverlay(
    state: MarsMatchState,
    strings: MarsStringBundle,
    onPlayAgain: () -> Unit,
    onExitHub: () -> Unit,
) {
    val detailedStandings = remember(state) { MarsRulesEngine.calculateDetailedVpStandings(state) }
    val headline = if (state.isSolo && state.soloVictory == false) {
        strings.soloDefeatTitle(state.maxSoloGenerations)
    } else strings.victoryTitle

    TabletopAtmosphereBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("mars_endgame_overlay"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(BurnishedGold.copy(alpha = 0.2f))
                        .border(1.5.dp, BurnishedGold, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MarsTokens.uiAccentGold, modifier = Modifier.size(28.dp))
                }
                Column {
                    Text(
                        text = headline,
                        fontFamily = MarsTokens.displayFont(strings.isPersian),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (strings.isPersian) {
                            "${strings.genShort} ${state.generation} · ${state.temperature}°C · ${state.oxygen}٪ O₂ · ${state.oceansPlaced}/۹ اقیانوس"
                        } else {
                            "Gen ${state.generation} · ${state.temperature}°C · ${state.oxygen}% O₂ · ${state.oceansPlaced}/9 Oceans"
                        },
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 11.sp,
                        color = MarsTokens.uiAccentGold,
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(detailedStandings, key = { it.summary.playerId }) { detailed ->
                    val row = detailed.summary
                    val corp = MarsCorpCatalog.get(row.corporationId)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (row.rank == 1) 2.2.dp else 1.2.dp,
                            color = if (row.rank == 1) BurnishedGold else Color(row.colorHex).copy(alpha = 0.7f),
                        ),
                        shadowElevation = if (row.rank == 1) 6.dp else 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    val rowPlayer = state.playerById(row.playerId)
                                    Surface(
                                        shape = CircleShape,
                                        color = if (row.rank == 1) BurnishedGold else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "#${row.rank}",
                                                fontFamily = MarsTokens.telemetryMonoFont(),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (row.rank == 1) MarsPalette.Amber_FF140B06 else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                    PixelAvatarMedallion(
                                        avatarId = rowPlayer?.avatarId ?: 0,
                                        ringColor = Color(row.colorHex),
                                        size = 36.dp,
                                        isActive = row.rank == 1,
                                        isBot = rowPlayer?.isBot == true,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.playerName,
                                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = corp.name(strings.isPersian),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${row.totalVp} VP",
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MarsTokens.uiAccentGold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Text(
                                        text = strings.vpTieBreakerMc(row.tieBreakerMc),
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }

                            MarsVpBreakdownPanel(
                                detailed = detailed,
                                strings = strings,
                                isLiveMidGame = false,
                                isSoloMode = state.isSolo,
                                defaultSourcesExpanded = row.rank == 1,
                                modifier = Modifier.testTag("mars_endgame_vp_breakdown_${row.playerId}"),
                            )
                        }
                    }
                }
            }

            val endHaptics = rememberBoardHaptics()
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = {
                        endHaptics.cardTap()
                        onExitHub()
                    },
                    border = BorderStroke(1.2.dp, BurnishedGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                ) {
                    Text(strings.exitHubBtn, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }
                if (state.mode == MarsPlayMode.SOLO_14_GEN || state.mode == MarsPlayMode.PASS_AND_PLAY) {
                    BeveledLacquerCtaButton(
                        onClick = {
                            endHaptics.milestoneConfirm()
                            onPlayAgain()
                        },
                        cornerRadius = 14.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.playAgainBtn, color = OnLacquerRed, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionStepHeader(
    stepNumber: String,
    title: String,
    subtitle: String,
    isPersian: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .border(1.dp, BurnishedGoldBright, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stepNumber,
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = OnLacquerRed,
            )
        }
        Column {
            Text(
                text = title,
                fontFamily = MarsTokens.displayFont(isPersian),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                fontFamily = MarsTokens.bodyFont(isPersian),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
