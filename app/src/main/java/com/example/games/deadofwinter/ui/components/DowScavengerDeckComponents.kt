package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPendingScavenge
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Colony Hub Scavenger Deck Cache Card:
 * Allows survivors to spend an Action Die (3+) during their turn to pull 2 specialized gear cards
 * from the Colony Scavenger Deck and choose 1 to keep in hand or equip immediately.
 */
@Composable
fun DowScavengerCacheCard(
    state: DowGameState,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    isMyTurn: Boolean,
    selectedDieValue: Int?,
    strings: DowStrings,
    onDrawScavengerGear: (survivorId: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val deckRemaining = state.scavengerDeck.size
    val activeSurvivor = selectedSurvivor?.takeIf { !it.isDead }
        ?: viewer?.livingSurvivors()?.firstOrNull()
    val survName = activeSurvivor?.let { sv ->
        state.survivorCard(sv.cardId)?.let { if (strings.isPersian) it.nameFa else it.name }
    }
    val hasQualifyingDie = remember(viewer?.unusedDice, selectedDieValue) {
        val dice = viewer?.unusedDice.orEmpty()
        if (selectedDieValue != null) selectedDieValue >= 3 else dice.any { it >= 3 }
    }
    val canDraw = isMyTurn &&
        state.phaseEnum() == DowPhase.PLAYER_TURNS &&
        state.pendingScavenge == null &&
        state.pendingSearch == null &&
        activeSurvivor != null &&
        deckRemaining > 0 &&
        hasQualifyingDie

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(18.dp))
            .testTag("dow_colony_scavenger_card"),
        shape = RoundedCornerShape(18.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.78f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            GildedCornerOrnamentCanvas(
                modifier = Modifier.matchParentSize(),
                color = BurnishedGold.copy(alpha = 0.4f),
                inset = 8.dp,
                armLength = 10.dp,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                DeadOfWinterPalette.SnowdriftPaper,
                                DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.5f),
                            ),
                        ),
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DowFramedCardArtBanner(
                    artRes = DowCardArtCatalog.scavengerArtworkRes(),
                    contentDescription = strings.t("Scavenger Gear Deck", "دسته تجهیزات غارتگر"),
                    height = 76.dp,
                    cornerRadius = 12.dp,
                    borderColor = BurnishedGold.copy(alpha = 0.7f),
                    tintGlaze = DeadOfWinterPalette.CrossroadsHeaderAmber,
                    scrimAlpha = 0.54f,
                    testTag = "dow_scavenger_cache_art",
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(DeadOfWinterPalette.CrossroadsHeaderAmber.copy(alpha = 0.16f))
                            .border(1.2.dp, BurnishedGold, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backpack,
                            contentDescription = strings.t("Scavenger Deck", "دسته تجهیزات غارتگر"),
                            tint = DeadOfWinterPalette.CrossroadsHeaderAmber,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.t("SCAVENGER GEAR DECK", "دسته تجهیزات تخصصی غارتگر"),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.4.sp,
                            ),
                            color = DeadOfWinterPalette.WeatheredInk,
                        )
                        Text(
                            text = strings.t(
                                "Spend a 3+ Action Die to draw 2 specialized gear cards & keep or equip 1.",
                                "یک تاس عمل ۳+ خرج کنید، ۲ کارت تجهیزات تخصصی بکشید و ۱ کارت بردارید یا تجهیز کنید.",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DeadOfWinterPalette.FrostTableSlate,
                        border = BorderStroke(1.dp, BurnishedGoldBright),
                        modifier = Modifier.testTag("dow_scavenger_deck_count"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = strings.digit(deckRemaining),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = IvoryCardSurface,
                            )
                        }
                    }
                }

                // Cost & Active Survivor Status Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (hasQualifyingDie) {
                            DeadOfWinterPalette.MoraleSafeJade.copy(alpha = 0.16f)
                        } else {
                            DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.14f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (hasQualifyingDie) DeadOfWinterPalette.MoraleSafeJade else DeadOfWinterPalette.WeatheredInkMuted,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Casino,
                                contentDescription = null,
                                tint = if (hasQualifyingDie) DeadOfWinterPalette.MoraleSafeJade else DeadOfWinterPalette.WeatheredInkMuted,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = strings.t("Cost: Action Die 3+", "هزینه: تاس عمل ۳+"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = DeadOfWinterPalette.WeatheredInk,
                            )
                        }
                    }

                    if (!survName.isNullOrBlank()) {
                        Text(
                            text = strings.t("For: $survName", "برای: $survName"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Button(
                    onClick = {
                        haptics.milestoneConfirm()
                        onDrawScavengerGear(activeSurvivor?.instanceId)
                    },
                    enabled = canDraw,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dow_hub_scavenge_draw_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeadOfWinterPalette.CrossroadsHeaderAmber,
                        contentColor = IvoryCardSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Default.Backpack, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (deckRemaining == 0) {
                            strings.t("Scavenger Cache Empty", "ذخیره تجهیزات خالی است")
                        } else {
                            strings.t("Draw Specialized Gear (Spend 3+ Die)", "کشیدن تجهیزات تخصصی (خرج تاس ۳+)")
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Weathered-parchment Scavenger Gear Selection Modal:
 * Displays the 2 specialized gear cards drawn from the Colony Scavenger Deck and allows the player
 * to either Keep in Hand or Equip directly onto their survivor (for equippable gear).
 */
@Composable
fun DowScavengerDrawModal(
    pendingScavenge: DowPendingScavenge,
    state: DowGameState,
    strings: DowStrings,
    onResolve: (keepIndex: Int, equipImmediately: Boolean) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val crisis = state.currentCrisis()
    val player = state.playerById(pendingScavenge.playerId)
    val survivor = player?.survivorById(pendingScavenge.survivorId)
    val survName = survivor?.let { sv ->
        state.survivorCard(sv.cardId)?.let { if (strings.isPersian) it.nameFa else it.name }
    } ?: strings.survivors

    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .shadow(16.dp, RoundedCornerShape(22.dp))
                .testTag("dow_scavenger_draw_modal"),
            shape = RoundedCornerShape(22.dp),
            color = DeadOfWinterPalette.SnowdriftPaper,
            border = BorderStroke(2.dp, BurnishedGold),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(DeadOfWinterPalette.CrossroadsHeaderAmber)
                            .border(1.4.dp, BurnishedGoldBright, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backpack,
                            contentDescription = null,
                            tint = IvoryCardSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.t(
                                "SCAVENGER GEAR CACHE · DIE ${pendingScavenge.dieValueSpent}",
                                "ذخیره تجهیزات غارتگر · تاس ${strings.digit(pendingScavenge.dieValueSpent)}",
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = DeadOfWinterPalette.WeatheredInk,
                        )
                        Text(
                            text = strings.t(
                                "Claim 1 specialized gear card for $survName. Unkept cards return to the cache.",
                                "۱ کارت تجهیزات تخصصی برای $survName انتخاب کنید. کارت دیگر به دسته برمی‌گردد.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(pendingScavenge.drawnItemIds) { idx, itemId ->
                        val item = DowContent.itemById(itemId)
                        if (item != null) {
                            val matchesCrisis = crisis != null && item.symbols.any { it in crisis.preventSymbols }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                DowPhysicalItemCard(
                                    item = item,
                                    selected = false,
                                    matchesCrisis = matchesCrisis,
                                    strings = strings,
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onResolve(idx, false)
                                    },
                                )
                                Button(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onResolve(idx, false)
                                    },
                                    modifier = Modifier
                                        .width(156.dp)
                                        .heightIn(min = 48.dp)
                                        .testTag("dow_scavenge_keep_$idx"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ImperialJade,
                                        contentColor = IvoryCardSurface,
                                    ),
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.keep, fontWeight = FontWeight.Bold)
                                }
                                if (item.equippable && survivor != null && !survivor.isDead) {
                                    OutlinedButton(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            onResolve(idx, true)
                                        },
                                        border = BorderStroke(1.3.dp, BurnishedGold),
                                        modifier = Modifier
                                            .width(156.dp)
                                            .heightIn(min = 48.dp)
                                            .testTag("dow_scavenge_equip_$idx"),
                                    ) {
                                        Icon(Icons.Default.Build, contentDescription = null, tint = DeadOfWinterPalette.CrossroadsHeaderAmber, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = strings.t("Equip Now", "تجهیز فوری"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DeadOfWinterPalette.WeatheredInk,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
