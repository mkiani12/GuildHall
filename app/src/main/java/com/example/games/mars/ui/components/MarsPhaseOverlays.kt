package com.example.games.mars.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.OnLacquerRed
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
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
    onConfirm: (corpId: String, keptCardIds: List<String>) -> Unit,
) {
    var selectedCorpId by remember(player.id) { mutableStateOf(player.offeredCorpIds.firstOrNull() ?: MarsCorpCatalog.BEGINNER) }
    var selectedCardIds by remember(player.id) { mutableStateOf(setOf<String>()) }

    val corp = MarsCorpCatalog.get(selectedCorpId)
    val effectiveKept = if (corp.isBeginner) player.offeredCardIds.toSet() else selectedCardIds
    val totalCardCost = if (corp.isBeginner) 0 else effectiveKept.size * 3
    val remainingMc = corp.startingMc - totalCardCost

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
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Text(
                                    text = "$remainingMc M€",
                                    fontFamily = MarsTokens.TelemetryMono,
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
                modifier = Modifier.weight(1f),
            ) {
                item {
                    SectionStepHeader(
                        stepNumber = "1",
                        title = if (strings.isPersian) "شرکت خود را انتخاب کنید" else "Choose Your Megacorporation",
                        subtitle = if (strings.isPersian) "توانایی ویژه و منابع اولیه هر شرکت را مقایسه کنید" else "Compare starting treasury, production boxes, and corporate powers",
                        isPersian = strings.isPersian,
                    )
                }

                items(player.offeredCorpIds) { cid ->
                    val c = MarsCorpCatalog.get(cid)
                    val isSel = cid == selectedCorpId
                    val accent = Color(c.accentHex)
                    // Authentic Terraforming Mars Corporation Card styling
                    Surface(
                        onClick = { selectedCorpId = cid },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1F222A),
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
                                    Brush.verticalGradient(listOf(Color(0xFFF2ECE0), Color(0xFFDDD3C2))),
                                ),
                        ) {
                            // Corporation Gold/Faction Header Band
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(listOf(Color(0xFF1D222B), accent.copy(alpha = 0.85f))),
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
                                            tint = if (isSel) Color(0xFF140B05) else Color.White,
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
                                        Text(
                                            text = if (strings.isPersian) "کارت شرکت" else "CORPORATION",
                                            fontFamily = MarsTokens.TelemetryMono,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MarsTokens.CopperBright,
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
                                            fontFamily = MarsTokens.TelemetryMono,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF140B05),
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
                                    color = Color(0xFF1A1D22),
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(6.dp))
                    SectionStepHeader(
                        stepNumber = "2",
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

                items(player.offeredCardIds) { cid ->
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
                    onClick = { onConfirm(selectedCorpId, effectiveKept.toList()) },
                    enabled = remainingMc >= 0,
                    shimmer = remainingMc >= 0,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("mars_confirm_corp_btn"),
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = OnLacquerRed, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${strings.confirmSelectionBtn} · $remainingMc M€",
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
) {
    val isDraft = state.phase == MarsPhase.MARS_RESEARCH_DRAFT
    var pickedSingle by remember(player.id, player.draftPackIds) { mutableStateOf<String?>(null) }
    var buySelection by remember(player.id, player.offeredCardIds) { mutableStateOf(setOf<String>()) }
    var isHandTrayExpanded by remember { mutableStateOf(true) }
    var inspectingCard by remember { mutableStateOf<MarsCardSpec?>(null) }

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
                                    if (strings.isPersian) {
                                        "${player.name}: ۱ کارت برای درفت انتخاب کنید · پاس $dir (${player.draftPickedIds.size}/۴)"
                                    } else {
                                        "${player.name}: Pick 1 draft target · Pass $dir (${player.draftPickedIds.size}/4 drafted)"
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
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MarsTokens.uiAccentGold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    // Mini Mars Global Telemetry Context Strip (so players can verify card requirements while drafting!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                    }
                    MarsCopperTurnPhaseTracker(
                        state = state,
                        strings = strings,
                        overrideStage = phaseOverrideStage,
                        compact = true,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.2.dp)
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
                        fontFamily = MarsTokens.TelemetryMono,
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
                            fontFamily = MarsTokens.TelemetryMono,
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
                    modifier = Modifier.fillMaxSize(),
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
                                    pickedSingle = cid
                                } else {
                                    buySelection = if (cid in buySelection) buySelection - cid else buySelection + cid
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
                                fontFamily = MarsTokens.TelemetryMono,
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
                            fontFamily = MarsTokens.TelemetryMono,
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
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 9.sp,
                            color = MarsTokens.uiAccentGold,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Icon(
                            imageVector = if (isHandTrayExpanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                            contentDescription = "Toggle Hand Tray",
                            tint = MarsTokens.uiAccentGold,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                // Tactile Gold-Bordered Hand Card Reference Shelf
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

    // Tap-to-Inspect Hand Card Modal during Drafting
    inspectingCard?.let { card ->
        DraftHandCardInspectDialog(
            card = card,
            isPersian = strings.isPersian,
            onDismiss = { inspectingCard = null },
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
                fontFamily = MarsTokens.TelemetryMono,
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
        color = Color(0xFF1F222A),
        border = BorderStroke(
            width = if (isNewlyDrafted) 1.8.dp else 1.dp,
            color = if (isNewlyDrafted) MarsTokens.CopperBright else Color(0xFF4A505E),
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
                .background(Brush.verticalGradient(listOf(Color(0xFFF0ECE3), Color(0xFFDCD4C6)))),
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
                    color = Color(0xFF181A1E),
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
                        color = if (isNewlyDrafted) MarsTokens.CopperPrimary else Color(0xFF2A303B),
                    ) {
                        Text(
                            text = if (isNewlyDrafted) {
                                if (isPersian) "درفت" else "DRAFTED"
                            } else {
                                if (isPersian) "دست" else "IN HAND"
                            },
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isNewlyDrafted) Color(0xFF140B06) else Color.White,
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

@Composable
private fun DraftHandCardInspectDialog(
    card: MarsCardSpec,
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    val catColor = MarsTokens.categoryColor(card.category)
    val vpText = formatVpBadge(card.vpFormula)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF1E222B),
            border = BorderStroke(2.dp, MarsTokens.CopperBright),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFF2ECE0), Color(0xFFDDD3C2)))),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(catColor)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        MarsOfficialCostBadge(cost = card.cost, size = 30.dp)
                        Text(
                            text = card.name(isPersian).uppercase(),
                            fontFamily = MarsTokens.displayFont(isPersian),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                // Authentic Board-Game Framed Artwork Window
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.2.dp, Color(0xFF3E352B), RoundedCornerShape(8.dp)),
                ) {
                    Image(
                        painter = painterResource(id = cardArtworkRes(card)),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (card.tags.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            card.tags.forEach { tag -> MarsOfficialTagMedallion(tag = tag, size = 24.dp) }
                        }
                    }
                    if (vpText.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp),
                        ) {
                            MarsOfficialVpMedallion(vpText = vpText, compact = false)
                        }
                    }
                }
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val req = formatRequirementLabel(card.requirement, isPersian)
                    if (req.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color(0xFFF6C84C),
                            border = BorderStroke(1.dp, Color(0xFF3A1E08)),
                        ) {
                            Text(
                                text = req,
                                fontFamily = MarsTokens.TelemetryMono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1C1005),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    CardIconographyStrip(card = card, compact = false)
                    Text(
                        text = card.summary(isPersian),
                        fontFamily = MarsTokens.bodyFont(isPersian),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF181A1E),
                    )
                    Text(
                        text = cardStoryQuote(card.id, card.tags, isPersian),
                        fontFamily = MarsTokens.bodyFont(isPersian),
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        color = Color(0xFF474B54),
                    )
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
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(nextPlayer.colorHex).copy(alpha = 0.22f))
                            .border(2.dp, Color(nextPlayer.colorHex), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = Color(nextPlayer.colorHex),
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (strings.isPersian) "دستگاه را تحویل دهید به" else "HAND CONSOLE TO",
                        fontFamily = MarsTokens.TelemetryMono,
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
    val standings = state.finalStandings.ifEmpty { MarsRulesEngine.calculateVpStandings(state) }
    val headline = if (state.mode == MarsPlayMode.SOLO_14_GEN && state.soloVictory == false) {
        strings.soloDefeatTitle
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
                        text = "Gen ${state.generation} · ${state.temperature}°C · ${state.oxygen}% O₂ · ${state.oceansPlaced}/9 Oceans",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 11.sp,
                        color = MarsTokens.uiAccentGold,
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(standings) { row ->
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
                            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                    Surface(
                                        shape = CircleShape,
                                        color = if (row.rank == 1) BurnishedGold else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "#${row.rank}",
                                                fontFamily = MarsTokens.TelemetryMono,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (row.rank == 1) Color(0xFF140B06) else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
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
                                Text(
                                    text = "${row.totalVp} VP",
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MarsTokens.uiAccentGold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                VpBreakdownPill("TR", row.trVp, MarsTokens.uiAccentGold, Modifier.weight(1f))
                                VpBreakdownPill("MS", row.milestoneVp, MarsTokens.uiJadeAccent, Modifier.weight(1f))
                                VpBreakdownPill("AW", row.awardVp, BurnishedGold, Modifier.weight(1f))
                                VpBreakdownPill("GR", row.greeneryVp, MarsTokens.ResPlants, Modifier.weight(1f))
                                VpBreakdownPill("CT", row.cityVp, MarsTokens.ResTitanium, Modifier.weight(1f))
                                VpBreakdownPill("CD", row.cardVp, MarsTokens.CardActiveBlue, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onExitHub,
                    border = BorderStroke(1.2.dp, BurnishedGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                ) {
                    Text(strings.exitHubBtn, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }
                if (state.mode == MarsPlayMode.SOLO_14_GEN || state.mode == MarsPlayMode.PASS_AND_PLAY) {
                    BeveledLacquerCtaButton(
                        onClick = onPlayAgain,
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
private fun VpBreakdownPill(label: String, value: Int, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.50f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, fontFamily = MarsTokens.TelemetryMono, fontSize = 8.sp, color = accent)
            Text("$value", fontFamily = MarsTokens.TelemetryMono, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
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
                fontFamily = MarsTokens.TelemetryMono,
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
