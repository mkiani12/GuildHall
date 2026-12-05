package com.example.games.mars.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.ImperialJadeLight
import com.example.core.theme.OnImperialJade
import com.example.core.theme.OnLacquerRed
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsStandardProject
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens
import com.example.games.mars.viewmodel.MarsDeckTab
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.mars.viewmodel.MarsUiState

/**
 * Authentic Terraforming Mars Player Mat & Command Console Panel.
 * Houses the official 6-Resource/Production Player Board Strip, clear tabs (Hand / Actions / Projects / Awards),
 * authentic tabletop project cards, and Action Pip + End Turn / Pass Generation footer.
 */
@Composable
fun MarsCommandDeckPanel(
    state: MarsMatchState,
    uiState: MarsUiState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    strings: MarsStringBundle,
    viewModel: MarsSessionViewModel,
    showExpandToggle: Boolean,
    isDeckExpanded: Boolean,
    onToggleDeckExpanded: () -> Unit,
    onOpenResourceLegend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val plantNeed = MarsRulesEngine.plantCostForGreenery(player)
    val canConvertPlants = (state.phase == MarsPhase.MARS_ACTION || state.phase == MarsPhase.MARS_FINAL_GREENERY) &&
        isMyTurn && state.pendingPrompt == null && player.resources.plants >= plantNeed
    val canConvertHeat = state.phase == MarsPhase.MARS_ACTION &&
        isMyTurn && state.pendingPrompt == null && player.resources.heat >= 8 && state.temperature < MarsRulesEngine.MAX_TEMP

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        shape = if (showExpandToggle) RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp) else RoundedCornerShape(0.dp),
        border = BorderStroke(1.3.dp, BurnishedGold.copy(alpha = 0.78f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Optional Phone Sheet Handle & Quick Expand Toggle
            if (showExpandToggle) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            haptics.cardTap()
                            onToggleDeckExpanded()
                        }
                        .padding(vertical = 2.dp)
                        .testTag("mars_deck_expand_toggle"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isDeckExpanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                        contentDescription = null,
                        tint = MarsTokens.uiAccentGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (isDeckExpanded) {
                            if (strings.isPersian) "نمای نقشه" else "Show Map"
                        } else {
                            if (strings.isPersian) "بزرگ‌نمایی پنل" else "Expand Deck"
                        },
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 1. Iconized Six-Resource Stockpile & Production Strip
            MarsResourceStrip(
                player = player,
                plantCostForGreenery = plantNeed,
                canConvertPlants = canConvertPlants,
                canConvertHeat = canConvertHeat,
                isPersian = strings.isPersian,
                onConvertPlants = {
                    haptics.cardTap()
                    viewModel.convertPlantsToGreenery(player.id)
                },
                onConvertHeat = {
                    haptics.cardTap()
                    viewModel.convertHeatToTemp(player.id)
                },
                onShowLegend = {
                    haptics.cardTap()
                    onOpenResourceLegend()
                },
            )

            // 2. Clean Segmented Console Tabs (GuildHall Lacquer & Gold styling)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val tabs = listOf(
                    MarsDeckTab.HAND to "${strings.tabHand} (${player.handCardIds.size})",
                    MarsDeckTab.TABLEAU to strings.tabTableau,
                    MarsDeckTab.PROJECTS to strings.tabProjects,
                    MarsDeckTab.MILESTONES to strings.tabMilestones,
                )
                tabs.forEach { (tab, label) ->
                    val selected = uiState.selectedTab == tab
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            viewModel.selectTab(tab)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (selected) 1.4.dp else 1.dp,
                            color = if (selected) BurnishedGoldBright else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .testTag("mars_tab_${tab.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = label,
                                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selected) OnLacquerRed else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 3. Active Tab Content
            Box(modifier = Modifier.weight(1f)) {
                when (uiState.selectedTab) {
                    MarsDeckTab.HAND -> HandTabBody(
                        state = state,
                        uiState = uiState,
                        player = player,
                        isMyTurn = isMyTurn,
                        strings = strings,
                        onTapCard = { cid ->
                            haptics.cardTap()
                            viewModel.openPaymentDialog(cid)
                        },
                    )

                    MarsDeckTab.TABLEAU -> TableauActionsTabBody(
                        state = state,
                        player = player,
                        isMyTurn = isMyTurn,
                        strings = strings,
                        onActivate = { cid ->
                            haptics.cardTap()
                            viewModel.activateCardAction(player.id, cid)
                        },
                    )

                    MarsDeckTab.PROJECTS -> StandardProjectsTabBody(
                        state = state,
                        player = player,
                        isMyTurn = isMyTurn,
                        strings = strings,
                        onUseProject = { proj ->
                            haptics.cardTap()
                            viewModel.useStandardProject(player.id, proj)
                        },
                    )

                    MarsDeckTab.MILESTONES -> MilestonesAwardsTabBody(
                        state = state,
                        player = player,
                        isMyTurn = isMyTurn,
                        strings = strings,
                        onClaimMilestone = { ms ->
                            haptics.milestoneConfirm()
                            viewModel.claimMilestone(player.id, ms)
                        },
                        onFundAward = { aw ->
                            haptics.milestoneConfirm()
                            viewModel.fundAward(player.id, aw)
                        },
                    )
                }
            }

            // 4. Bottom Action Pips + Turn Control Footer
            MarsTurnControlFooter(
                state = state,
                player = player,
                isMyTurn = isMyTurn,
                strings = strings,
                onEndTurn = {
                    haptics.cardTap()
                    viewModel.endTurn(player.id)
                },
                onPassGen = {
                    haptics.cardTap()
                    viewModel.passGeneration(player.id)
                },
                onFinishGreenery = {
                    haptics.cardTap()
                    viewModel.finishFinalGreenery(player.id)
                },
            )
        }
    }
}

@Composable
private fun HandTabBody(
    state: MarsMatchState,
    uiState: MarsUiState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    strings: MarsStringBundle,
    onTapCard: (String) -> Unit,
) {
    if (player.handCardIds.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = if (strings.isPersian) "کارتی در دست ندارید — از تب «پروژه‌ها» یا تبدیل گیاه/گرما استفاده کنید" else "No cards in hand — use Projects tab or convert Plants / Heat",
                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        return
    }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxSize(),
    ) {
        items(player.handCardIds, key = { it }) { cid ->
            val spec = MarsCardCatalog.get(cid) ?: return@items
            val playability = MarsRulesEngine.evaluateCardPlayability(state, player, spec)
            MarsProjectCardTile(
                card = spec,
                effectiveCost = playability.effectiveCost,
                canPlay = isMyTurn && state.phase == MarsPhase.MARS_ACTION && playability.canPlay,
                reasonLabel = if (strings.isPersian) playability.reasonFa else playability.reasonEn,
                isSelected = uiState.paymentDialogCardId == cid,
                isPersian = strings.isPersian,
                requirementMet = playability.canPlay || playability.reasonEn.contains("M€", ignoreCase = true),
                onClick = { onTapCard(cid) },
            )
        }
    }
}

@Composable
private fun TableauActionsTabBody(
    state: MarsMatchState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    strings: MarsStringBundle,
    onActivate: (String) -> Unit,
) {
    val actionCardIds = buildList {
        if (player.corporationId == MarsCorpCatalog.UNMI) add(MarsCorpCatalog.UNMI)
        addAll(player.playedCardIds.filter { MarsCardCatalog.get(it)?.action != null })
    }
    val corp = MarsCorpCatalog.get(player.corporationId)
    val corpAccent = Color(corp.accentHex)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = corpAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.2.dp, corpAccent.copy(alpha = 0.75f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(corpAccent.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Business, contentDescription = null, tint = corpAccent, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = corp.name(strings.isPersian),
                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = corp.ability(strings.isPersian),
                            fontFamily = MarsTokens.bodyFont(strings.isPersian),
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (actionCardIds.isEmpty()) {
            item {
                Text(
                    text = if (strings.isPersian) "کارت آبی فعالی هنوز بازی نشده است." else "No blue active action cards played yet.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        }

        items(actionCardIds) { cid ->
            val ready = isMyTurn && state.phase == MarsPhase.MARS_ACTION &&
                MarsRulesEngine.canActivateCardAction(state, player, cid)
            val used = cid in player.usedActionCardIds
            val title = if (cid == MarsCorpCatalog.UNMI) {
                if (strings.isPersian) "ابتکار مریخ سازمان ملل (UNMI)" else "UN Mars Initiative"
            } else {
                MarsCardCatalog.get(cid)?.name(strings.isPersian) ?: cid
            }
            val desc = if (cid == MarsCorpCatalog.UNMI) {
                if (strings.isPersian) "پرداخت ۳ M€ ← +۱ TR (اگر در این نسل TR بالا رفته)" else "Pay 3 M€ → +1 TR (if TR rose this gen)"
            } else {
                val sp = MarsCardCatalog.get(cid)
                if (strings.isPersian) sp?.action?.labelFa.orEmpty() else sp?.action?.labelEn.orEmpty()
            }
            val stored = player.cardResources[cid] ?: 0

            Surface(
                onClick = { if (ready) onActivate(cid) },
                shape = RoundedCornerShape(12.dp),
                color = if (ready) MarsTokens.CardActiveBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.2.dp, if (ready) MarsTokens.CardActiveBlue else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (stored > 0) "$title (● $stored)" else title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (used) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = desc,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            used -> MaterialTheme.colorScheme.surface
                            ready -> ImperialJade
                            else -> MaterialTheme.colorScheme.surface
                        },
                    ) {
                        Text(
                            text = when {
                                used -> if (strings.isPersian) "انجام شد" else "USED"
                                ready -> if (strings.isPersian) "اجرا" else "USE"
                                else -> if (strings.isPersian) "قفل" else "LOCKED"
                            },
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                used -> MaterialTheme.colorScheme.onSurfaceVariant
                                ready -> OnImperialJade
                                else -> MarsTokens.TempCoral
                            },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StandardProjectsTabBody(
    state: MarsMatchState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    strings: MarsStringBundle,
    onUseProject: (MarsStandardProject) -> Unit,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(MarsStandardProject.entries) { proj ->
            val cost = MarsRulesEngine.effectiveStandardProjectCost(player, proj)
            val affordable = isMyTurn && state.phase == MarsPhase.MARS_ACTION &&
                state.pendingPrompt == null &&
                (if (proj == MarsStandardProject.SELL_PATENTS) player.handCardIds.isNotEmpty()
                else MarsRulesEngine.maxBuyingPower(player, false, false) >= cost)

            val (accent, effectDesc) = when (proj) {
                MarsStandardProject.SELL_PATENTS -> MarsTokens.ResMc to
                    (if (strings.isPersian) "کارت‌های اضافه را با +۱ M€ بفروشید" else "Discard cards from hand for +1 M€ each")
                MarsStandardProject.POWER_PLANT -> MarsTokens.ResEnergy to
                    (if (strings.isPersian) "+۱ تولید انرژی در هر نسل" else "+1 Energy production every Generation")
                MarsStandardProject.ASTEROID -> MarsTokens.TempCoral to
                    (if (strings.isPersian) "+۲°C دمای مریخ و +۱ TR" else "Raise Temperature +2°C and gain +1 TR")
                MarsStandardProject.AQUIFER -> MarsTokens.OceanCerulean to
                    (if (strings.isPersian) "ساخت ۱ اقیانوس و +۱ TR" else "Place 1 Ocean tile and gain +1 TR")
                MarsStandardProject.GREENERY -> MarsTokens.OxygenEmerald to
                    (if (strings.isPersian) "ساخت ۱ فضای سبز، +۱٪ اکسیژن و +۱ TR" else "Place Greenery, +1% O₂, and +1 TR")
                MarsStandardProject.CITY -> MarsTokens.ResTitanium to
                    (if (strings.isPersian) "ساخت ۱ شهر و +۱ تولید M€" else "Place 1 City tile and +1 M€ production")
            }

            Surface(
                onClick = { if (affordable) onUseProject(proj) },
                shape = RoundedCornerShape(12.dp),
                color = if (affordable) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.1.dp, if (affordable) BurnishedGold else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mars_std_proj_${proj.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Authentic Board-Game Standard Project Iconography
                    Box(
                        modifier = Modifier.size(34.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (proj) {
                            MarsStandardProject.SELL_PATENTS -> MarsOfficialResourceCube(type = MarsResourceType.MC, size = 26.dp)
                            MarsStandardProject.POWER_PLANT -> MarsBoardProductionBox {
                                MarsOfficialResourceCube(type = MarsResourceType.ENERGY, size = 18.dp)
                            }
                            MarsStandardProject.ASTEROID -> MarsThermometerIcon(size = 26.dp)
                            MarsStandardProject.AQUIFER -> MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 28.dp)
                            MarsStandardProject.GREENERY -> MarsMiniHexTileIcon(tileType = MarsTileType.GREENERY, size = 28.dp)
                            MarsStandardProject.CITY -> MarsMiniHexTileIcon(tileType = MarsTileType.CITY, size = 28.dp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.standardProjectTitle(proj),
                            fontFamily = MarsTokens.bodyFont(strings.isPersian),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (affordable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = effectDesc,
                            fontFamily = MarsTokens.bodyFont(strings.isPersian),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // Official Yellow M€ Cost Coin
                    if (proj == MarsStandardProject.SELL_PATENTS) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (affordable) BurnishedGold.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (affordable) BurnishedGold else MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = "+1 M€",
                                fontFamily = MarsTokens.TelemetryMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = if (affordable) MarsTokens.uiAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    } else {
                        MarsOfficialResourceCube(
                            type = MarsResourceType.MC,
                            size = 28.dp,
                            mcNumberOverride = cost,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestonesAwardsTabBody(
    state: MarsMatchState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    strings: MarsStringBundle,
    onClaimMilestone: (MarsMilestone) -> Unit,
    onFundAward: (MarsAward) -> Unit,
) {
    if (state.mode == MarsPlayMode.SOLO_14_GEN) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = if (strings.isPersian) "در حالت تک‌نفره ۱۴ نسل، هدف شما تکمیل ۳ شاخص جهانی پیش از پایان نسل ۱۴ است." else "Solo 14-Gen Mode focuses purely on maxing Temp, Oxygen, and Oceans before Gen 14.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        return
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Text(
                text = "MILESTONES · ${state.claimedMilestones.size}/3 CLAIMED (8 M€ → 5 VP)",
                fontFamily = MarsTokens.TelemetryMono,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MarsTokens.uiAccentGold,
            )
        }
        items(MarsMilestone.entries) { ms ->
            val ownerId = state.claimedMilestones[ms]
            val ownerName = ownerId?.let { state.playerById(it)?.name }
            val (cur, req) = MarsRulesEngine.milestoneProgress(state, player, ms)
            val claimable = isMyTurn && state.phase == MarsPhase.MARS_ACTION &&
                MarsRulesEngine.canClaimMilestone(state, player, ms)

            Surface(
                onClick = { if (claimable) onClaimMilestone(ms) },
                shape = RoundedCornerShape(12.dp),
                color = when {
                    ownerName != null -> BurnishedGold.copy(alpha = 0.16f)
                    claimable -> ImperialJade.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        ownerName != null -> BurnishedGold
                        claimable -> MarsTokens.uiJadeAccent
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.milestoneTitle(ms),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = ownerName?.let { "★ $it" } ?: if (claimable) "CLAIM 8 M€" else "$cur / $req",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                ownerName != null -> MarsTokens.uiAccentGold
                                claimable -> MarsTokens.uiJadeAccent
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    if (ownerName == null) {
                        LinearProgressIndicator(
                            progress = { (cur.toFloat() / req.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                            color = if (claimable) MarsTokens.uiJadeAccent else BurnishedGold,
                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                        )
                    }
                }
            }
        }

        item {
            val nextCost = MarsRulesEngine.nextAwardCost(state)
            Text(
                text = "AWARDS · ${state.fundedAwards.size}/3 FUNDED (NEXT: ${nextCost?.let { "$it M€" } ?: "MAX"})",
                fontFamily = MarsTokens.TelemetryMono,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MarsTokens.uiAccentGold,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        items(MarsAward.entries) { aw ->
            val funded = aw in state.fundedAwards
            val fundable = isMyTurn && state.phase == MarsPhase.MARS_ACTION &&
                MarsRulesEngine.canFundAward(state, player, aw)
            val myVal = MarsRulesEngine.awardScoreForPlayer(state, player, aw)
            val nextCost = MarsRulesEngine.nextAwardCost(state)

            Surface(
                onClick = { if (fundable) onFundAward(aw) },
                shape = RoundedCornerShape(12.dp),
                color = if (funded) BurnishedGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (funded || fundable) BurnishedGold else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = if (funded) MarsTokens.uiAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.awardTitle(aw),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = when {
                            funded -> if (strings.isPersian) "تامین‌شده ($myVal)" else "FUNDED · You: $myVal"
                            fundable && nextCost != null -> "FUND $nextCost M€ ($myVal)"
                            else -> if (strings.isPersian) "امتیاز شما: $myVal" else "You: $myVal"
                        },
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (funded || fundable) MarsTokens.uiAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun MarsTurnControlFooter(
    state: MarsMatchState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    strings: MarsStringBundle,
    onEndTurn: () -> Unit,
    onPassGen: () -> Unit,
    onFinishGreenery: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.phase == MarsPhase.MARS_FINAL_GREENERY && isMyTurn) {
            BeveledLacquerCtaButton(
                onClick = onFinishGreenery,
                accentStart = ImperialJadeLight,
                accentEnd = ImperialJade,
                bevelBottomColor = Color(0xFF0E3D2E),
                cornerRadius = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(strings.finishGreeneryLabel, color = OnImperialJade, fontWeight = FontWeight.ExtraBold)
            }
            return
        }

        // Visual Action Pips (clear dots instead of cryptic "ACT 0/2")
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (state.mode == MarsPlayMode.SOLO_14_GEN) {
                    Text(
                        text = if (strings.isPersian) "تک‌نفره" else "SOLO",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MarsTokens.uiAccentGold,
                    )
                } else {
                    val remaining = (2 - player.actionsTakenThisTurn).coerceIn(0, 2)
                    repeat(2) { idx ->
                        val active = idx < remaining && isMyTurn
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (active) MarsTokens.uiJadeAccent else MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                    Text(
                        text = if (strings.isPersian) "${remaining} اقدام" else "${remaining} Left",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (remaining > 0 && isMyTurn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (state.mode != MarsPlayMode.SOLO_14_GEN) {
            OutlinedButton(
                onClick = onEndTurn,
                enabled = isMyTurn && state.phase == MarsPhase.MARS_ACTION && state.pendingPrompt == null && player.actionsTakenThisTurn >= 1,
                border = BorderStroke(1.2.dp, BurnishedGold),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("mars_end_turn_btn"),
            ) {
                Text(strings.endTurnLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            }
        }

        val canPass = isMyTurn && state.phase == MarsPhase.MARS_ACTION && state.pendingPrompt == null
        BeveledLacquerCtaButton(
            onClick = onPassGen,
            enabled = canPass,
            shimmer = canPass,
            cornerRadius = 12.dp,
            contentPaddingHorizontal = 12.dp,
            contentPaddingVertical = 10.dp,
            modifier = Modifier
                .weight(1.05f)
                .testTag("mars_pass_gen_btn"),
        ) {
            Icon(Icons.Default.SkipNext, contentDescription = null, tint = OnLacquerRed, modifier = Modifier.size(16.dp))
            Text(strings.passGenLabel, fontSize = 12.sp, color = OnLacquerRed, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}
