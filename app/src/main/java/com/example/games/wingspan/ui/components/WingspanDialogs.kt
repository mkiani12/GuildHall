package com.example.games.wingspan.ui.components

import com.example.core.theme.WingspanArtPalette

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.PlayerScore
import com.example.games.wingspan.model.RoundGoalType
import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanMatchState
import com.example.games.wingspan.model.WingspanPlayer
import com.example.games.wingspan.model.WingspanRules
import com.example.games.wingspan.ui.WingspanStrings
import com.example.games.wingspan.ui.theme.WingspanTokens

@Composable
private fun WingspanDialogCard(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    strings: WingspanStrings,
    dialogTestTag: String = "wingspan_dialog_card",
    footer: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = WingspanTokens.uiScrim,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 500.dp)
                .heightIn(max = 760.dp)
                .testTag(dialogTestTag),
            shape = shape,
            color = WingspanTokens.uiSurface,
            border = BorderStroke(1.4.dp, WingspanTokens.uiGoldBorder),
            shadowElevation = 18.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(WingspanTokens.ForestDeep, WingspanTokens.Forest, WingspanTokens.Teal)
                            )
                        )
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = WingspanArtPalette.C_FFFFF7E6,
                            fontFamily = WingspanTokens.displayFont(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                color = WingspanTokens.GoldPale.copy(alpha = 0.9f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("wingspan_dialog_close")
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.closeLabel,
                            tint = WingspanTokens.GoldPale,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    content()
                }
                if (footer != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WingspanTokens.uiSurface)
                            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        footer()
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------
// Gain Food picker
// -------------------------------------------------------------------------

@Composable
fun WingspanGainFoodDialog(
    state: WingspanMatchState,
    player: WingspanPlayer,
    strings: WingspanStrings,
    onConfirm: (WingspanAction.GainFood) -> Unit,
    onAuto: () -> Unit,
    onDismiss: () -> Unit,
) {
    val rowCount = player.rowCount(Habitat.FOREST)
    val strength = WingspanRules.actionStrength(rowCount)
    val extraAllowed = WingspanRules.optionalExtraAvailable(rowCount)
    val haptics = rememberBoardHaptics()
    var discardExtra by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<Int>()) }
    val discardCandidate = remember(player.hand) {
        player.hand.distinct()
            .mapNotNull { id -> WingspanCatalog.birdsById[id]?.let { it to it.points } }
            .minByOrNull { it.second }
            ?.first
    }
    val canDiscard = extraAllowed && discardCandidate != null
    val total = strength + if (discardExtra && canDiscard) 1 else 0
    LaunchedEffect(total) {
        if (selected.size > total) selected = selected.take(total).toSet()
    }

    WingspanDialogCard(
        title = strings.chooseFoodTitle,
        subtitle = strings.gainFoodSubtitle(rowCount, strength, extraAllowed, canDiscard),
        onDismiss = onDismiss,
        strings = strings,
        dialogTestTag = "wingspan_gain_food_dialog",
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WingspanPillChip(
                    text = strings.autoPick,
                    selected = false,
                    onClick = {
                        haptics.cardTap()
                        onAuto()
                    },
                    modifier = Modifier.weight(1f).testTag("wingspan_gain_auto"),
                )
                WingspanPrimaryButton(
                    text = strings.takeDiceLabel(total),
                    onClick = {
                        haptics.milestoneConfirm()
                        onConfirm(
                            WingspanAction.GainFood(
                                dieIndices = selected.toList(),
                                discardCardId = if (discardExtra && canDiscard) discardCandidate?.id else null,
                            )
                        )
                    },
                    modifier = Modifier.weight(1.3f).testTag("wingspan_gain_confirm"),
                )
            }
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(listOf(WingspanTokens.GoldPale, WingspanTokens.Parchment))
                )
                .border(1.2.dp, WingspanTokens.Gold.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            WingspanFeederDice(
                feeder = state.feeder,
                dieSize = 48.dp,
                selectedIndices = selected,
                enabled = true,
                onToggle = { index ->
                    haptics.cardTap()
                    selected = if (index in selected) selected - index
                    else if (selected.size < total) selected + index
                    else selected
                },
            )
        }
        Text(
            text = if (selected.isEmpty()) {
                strings.t(
                    "Tap dice to choose them, or confirm to let the guide auto-pick the best foods for your hand.",
                    "روی تاس‌ها بزنید تا انتخاب شوند، یا تأیید کنید تا بهترین غذاها برای دست شما انتخاب شود.",
                )
            } else {
                strings.diceChosenText(selected.size, total)
            },
            color = WingspanTokens.uiTextMuted,
            fontSize = 11.sp,
            lineHeight = 15.sp,
        )
        if (extraAllowed) {
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(if (discardExtra) WingspanTokens.GoldPale.copy(alpha = 0.55f) else WingspanTokens.uiSurfaceAlt.copy(alpha = 0.65f))
                    .border(1.dp, if (discardExtra) WingspanTokens.Gold else WingspanTokens.uiBorder, shape)
                    .testTag("wingspan_gain_discard_toggle")
                    .clickable(enabled = canDiscard) {
                        haptics.cardTap()
                        val nextExtra = !discardExtra
                        val nextTotal = strength + if (nextExtra && canDiscard) 1 else 0
                        discardExtra = nextExtra
                        if (selected.size > nextTotal) selected = selected.take(nextTotal).toSet()
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (discardExtra) WingspanTokens.Forest else Color.Transparent)
                        .border(1.4.dp, WingspanTokens.Forest, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (discardExtra) Text("✓", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.discardForDie,
                        color = WingspanTokens.uiTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = if (discardCandidate != null) {
                            strings.discardCandidateText(discardCandidate.nameEn, discardCandidate.points)
                        } else {
                            strings.t("No bird card in hand to discard.", "کارت پرنده‌ای در دست نیست.")
                        },
                        color = WingspanTokens.uiTextMuted,
                        fontSize = 9.5.sp,
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------
// Lay Eggs picker
// -------------------------------------------------------------------------

private fun autoAllocations(player: WingspanPlayer, total: Int): Map<String, Int> {
    val result = mutableMapOf<String, Int>()
    var remaining = total
    for (habitat in Habitat.entries) {
        for (pb in player.row(habitat)) {
            if (remaining <= 0) break
            val card = WingspanCatalog.birdsById[pb.cardId] ?: continue
            val room = card.eggLimit - pb.eggs
            if (room > 0) {
                val add = minOf(room, remaining)
                result[pb.id] = add
                remaining -= add
            }
        }
    }
    return result
}

@Composable
fun WingspanLayEggsDialog(
    state: WingspanMatchState,
    player: WingspanPlayer,
    strings: WingspanStrings,
    onConfirm: (WingspanAction.LayEggs) -> Unit,
    onDismiss: () -> Unit,
) {
    val rowCount = player.rowCount(Habitat.GRASSLAND)
    val strength = WingspanRules.actionStrength(rowCount)
    val extraAllowed = WingspanRules.optionalExtraAvailable(rowCount)
    val haptics = rememberBoardHaptics()
    var payExtra by remember { mutableStateOf(false) }
    val placedBirds = player.allPlaced().filter { pb ->
        val card = WingspanCatalog.birdsById[pb.cardId]
        card != null && card.eggLimit > 0
    }
    val freeEggCapacity = placedBirds.sumOf { pb ->
        val card = WingspanCatalog.birdsById[pb.cardId]
        if (card != null) (card.eggLimit - pb.eggs).coerceAtLeast(0) else 0
    }
    val canPayExtra = extraAllowed && player.totalFood() > 0 && freeEggCapacity >= strength + 1
    val total = strength + if (payExtra && canPayExtra) 1 else 0
    var allocations by remember { mutableStateOf(autoAllocations(player, total)) }
    LaunchedEffect(total) {
        allocations = autoAllocations(player, total)
    }
    val allocated = allocations.values.sum()

    WingspanDialogCard(
        title = strings.chooseEggsTitle,
        subtitle = strings.layEggsSubtitle(rowCount, total),
        onDismiss = onDismiss,
        strings = strings,
        dialogTestTag = "wingspan_lay_eggs_dialog",
        footer = {
            if (extraAllowed) {
                val shape = RoundedCornerShape(14.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(shape)
                        .background(if (payExtra) WingspanTokens.GoldPale.copy(alpha = 0.55f) else WingspanTokens.uiSurfaceAlt.copy(alpha = 0.65f))
                        .border(1.dp, if (payExtra) WingspanTokens.Gold else WingspanTokens.uiBorder, shape)
                        .testTag("wingspan_egg_pay_extra")
                        .clickable(enabled = canPayExtra) {
                            haptics.cardTap()
                            payExtra = !payExtra
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (payExtra) WingspanTokens.Forest else Color.Transparent)
                            .border(1.4.dp, WingspanTokens.Forest, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (payExtra) Text("✓", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                    Text(
                        text = "${strings.payFoodForEgg} (${strings.t("food on hand", "غذای موجود")}: ${strings.digits(player.totalFood())})",
                        color = WingspanTokens.uiTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            WingspanPrimaryButton(
                text = strings.layEggsConfirm(allocated),
                enabled = allocated > 0 || (allocated == 0 && placedBirds.isEmpty()),
                onClick = {
                    haptics.milestoneConfirm()
                    onConfirm(
                        WingspanAction.LayEggs(
                            allocations = allocations.filterValues { it > 0 },
                            payFoodForExtra = payExtra && canPayExtra,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("wingspan_egg_confirm"),
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.2.dp, WingspanTokens.Gold, CircleShape),
                ) {
                    AsyncDrawableImage(
                        resId = R.drawable.img_wingspan_egg,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        placeholderColor = WingspanTokens.Parchment,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                WingspanEggToken(size = 26.dp, count = allocated)
                Text(
                    text = strings.eggsPlacedText(allocated, total),
                    color = WingspanTokens.uiTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = strings.t("Each egg is 1 VP at game end", "هر تخم در پایان ۱ امتیاز است"),
                color = WingspanTokens.uiTextMuted,
                fontSize = 10.sp,
            )
        }
        if (placedBirds.isEmpty()) {
            Text(
                text = strings.t("You have no birds yet — play a bird first to have somewhere to lay eggs.", "هنوز پرنده‌ای ندارید."),
                color = WingspanTokens.uiTextMuted,
                fontSize = 12.sp,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            for (pb in placedBirds) {
                val card = WingspanCatalog.birdsById[pb.cardId] ?: continue
                val currentAlloc = allocations[pb.id] ?: 0
                val roomLeft = card.eggLimit - pb.eggs
                val rowShape = RoundedCornerShape(13.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(WingspanTokens.uiSurfaceAlt.copy(alpha = 0.6f))
                        .border(0.9.dp, WingspanTokens.uiBorder, rowShape)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 54.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, WingspanTokens.Gold.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                    ) {
                        AsyncDrawableImage(
                            resId = wingspanBirdArtRes(card),
                            contentDescription = card.nameEn,
                            contentScale = ContentScale.Crop,
                            placeholderColor = WingspanTokens.Forest,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.nameEn,
                            color = WingspanTokens.uiTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            WingspanEggToken(size = 13.dp)
                            Text(
                                text = strings.birdEggsText(pb.eggs + currentAlloc, card.eggLimit),
                                color = WingspanTokens.uiTextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        RoundStepperButton(
                            icon = Icons.Default.Remove,
                            contentDescription = strings.removeEgg,
                            enabled = currentAlloc > 0,
                            onClick = {
                                haptics.cardTap()
                                allocations = allocations.toMutableMap().also {
                                    if (currentAlloc - 1 <= 0) it.remove(pb.id) else it[pb.id] = currentAlloc - 1
                                }
                            },
                            testTag = "wingspan_egg_dec_${pb.id}",
                        )
                        Text(
                            text = strings.digits(currentAlloc),
                            color = WingspanTokens.uiTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.width(20.dp),
                            textAlign = TextAlign.Center,
                        )
                        RoundStepperButton(
                            icon = Icons.Default.Add,
                            contentDescription = strings.addEgg,
                            enabled = allocated < total && currentAlloc < roomLeft,
                            onClick = {
                                haptics.cardTap()
                                allocations = allocations.toMutableMap().also { it[pb.id] = currentAlloc + 1 }
                            },
                            testTag = "wingspan_egg_inc_${pb.id}",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundStepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String = "",
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (enabled) WingspanTokens.Forest else WingspanArtPalette.C_33807A70),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) WingspanArtPalette.C_FFFFF8E8 else WingspanArtPalette.C_99FFFFFF,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

// -------------------------------------------------------------------------
// Draw Cards picker
// -------------------------------------------------------------------------

@Composable
fun WingspanDrawCardsDialog(
    state: WingspanMatchState,
    player: WingspanPlayer,
    strings: WingspanStrings,
    onConfirm: (WingspanAction.DrawCards) -> Unit,
    onDismiss: () -> Unit,
) {
    val rowCount = player.rowCount(Habitat.WETLAND)
    val strength = WingspanRules.actionStrength(rowCount)
    val extraAllowed = WingspanRules.optionalExtraAvailable(rowCount)
    val haptics = rememberBoardHaptics()
    var discardEgg by remember { mutableStateOf(false) }
    val canDiscardEgg = extraAllowed && player.totalEggs() > 0
    val total = strength + if (discardEgg && canDiscardEgg) 1 else 0
    var selected by remember { mutableStateOf(listOf<String>()) }
    val deckCount = (total - selected.size).coerceAtLeast(0)
    LaunchedEffect(total) {
        if (selected.size > total) selected = selected.take(total)
    }

    WingspanDialogCard(
        title = strings.chooseCardsTitle,
        subtitle = strings.drawCardsSubtitle(rowCount, total),
        onDismiss = onDismiss,
        strings = strings,
        dialogTestTag = "wingspan_draw_cards_dialog",
        footer = {
            WingspanPrimaryButton(
                text = strings.drawCardsLabel(total),
                onClick = {
                    haptics.milestoneConfirm()
                    onConfirm(
                        WingspanAction.DrawCards(
                            trayCardIds = selected,
                            discardEggForExtra = discardEgg && canDiscardEgg,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("wingspan_draw_confirm"),
            )
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = strings.t("Pick from the tray", "انتخاب از سینی"),
                color = WingspanTokens.uiTextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = strings.trayDeckSplit(selected.size, deckCount),
                color = WingspanTokens.uiTextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.tray.forEach { cardId ->
                val selectedAlready = cardId in selected
                val canSelect = selectedAlready || selected.size < total
                WingspanSelectableTrayCard(
                    cardId = cardId,
                    strings = strings,
                    selected = selectedAlready,
                    enabled = canSelect,
                    onClick = {
                        haptics.cardTap()
                        selected = if (selectedAlready) selected - cardId else selected + cardId
                    },
                    modifier = Modifier
                        .width(112.dp)
                        .height(160.dp)
                        .testTag("wingspan_draw_tray_$cardId"),
                )
            }
        }
        if (state.tray.isEmpty()) {
            Text(
                text = strings.t("The tray is empty — all draws will come from the deck.", "سینی خالی است؛ همه کارت‌ها از دسته کشیده می‌شوند."),
                color = WingspanTokens.uiTextMuted,
                fontSize = 11.sp,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(WingspanTokens.uiSurfaceAlt.copy(alpha = 0.6f))
                .border(0.9.dp, WingspanTokens.uiBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WingspanCardBack(
                strings = strings,
                count = state.deck.size,
                modifier = Modifier.size(width = 40.dp, height = 56.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.drawFromDeck,
                    color = WingspanTokens.uiTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = strings.deckDrawNote(deckCount),
                    color = WingspanTokens.uiTextMuted,
                    fontSize = 9.5.sp,
                )
            }
        }
        if (extraAllowed) {
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(if (discardEgg) WingspanTokens.GoldPale.copy(alpha = 0.55f) else WingspanTokens.uiSurfaceAlt.copy(alpha = 0.65f))
                    .border(1.dp, if (discardEgg) WingspanTokens.Gold else WingspanTokens.uiBorder, shape)
                    .testTag("wingspan_draw_egg_toggle")
                    .clickable(enabled = canDiscardEgg) {
                        haptics.cardTap()
                        val nextDiscard = !discardEgg
                        val nextTotal = strength + if (nextDiscard && canDiscardEgg) 1 else 0
                        discardEgg = nextDiscard
                        if (selected.size > nextTotal) selected = selected.take(nextTotal)
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WingspanEggToken(size = 20.dp)
                Text(
                    text = "${strings.discardEggForCard} (${strings.eggCount(player.totalEggs())})",
                    color = WingspanTokens.uiTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                if (discardEgg) Text("✓", color = WingspanTokens.positiveText(), fontSize = 14.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

// -------------------------------------------------------------------------
// Rivals / Birdwatchers sheet
// -------------------------------------------------------------------------

@Composable
fun WingspanRivalsDialog(
    state: WingspanMatchState,
    scores: Map<String, PlayerScore>,
    strings: WingspanStrings,
    onDismiss: () -> Unit,
) {
    WingspanDialogCard(
        title = strings.rivalTables,
        subtitle = strings.t("Every ornithologist at the table at a glance.", "نگاه کلی به همه پرنده‌نگران میز."),
        onDismiss = onDismiss,
        strings = strings,
        dialogTestTag = "wingspan_rivals_dialog",
    ) {
        val localHumanId = state.players.firstOrNull { !it.isBot }?.id
        val viewerId = state.currentPlayer.takeIf { !it.isBot }?.id ?: localHumanId
        val revealAll = state.phase == GamePhase.GAME_OVER
        state.players.forEach { player ->
            val rawScore = scores[player.id]
            val isViewer = player.id == viewerId
            val displayScore = if (revealAll || isViewer) {
                rawScore
            } else {
                rawScore?.copy(
                    total = (rawScore.total - rawScore.bonusPoints).coerceAtLeast(0),
                    bonusPoints = 0,
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WingspanPlayerHeader(
                    player = player,
                    state = state,
                    strings = strings,
                    score = displayScore,
                    isCurrent = state.phase == GamePhase.PLAYING && state.currentPlayer.id == player.id,
                    showBonusCard = revealAll || isViewer,
                )
                // Public habitat table so humans can follow what rivals are building
                WingspanPlayerMat(
                    player = player,
                    state = state,
                    strings = strings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wingspan_rivals_mat_${player.id}"),
                )
            }
        }
    }
}

// -------------------------------------------------------------------------
// Rules / Field Guide dialog (shared with game launcher)
// -------------------------------------------------------------------------

@Composable
fun WingspanRulesDialog(
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    val strings = remember(isPersian) { WingspanStrings(isPersian) }
    WingspanDialogCard(
        title = strings.fieldGuideTitle,
        subtitle = strings.t("Everything you need for your first flight.", "هر چه برای نخستین پرواز لازم دارید."),
        onDismiss = onDismiss,
        strings = strings,
        dialogTestTag = "wingspan_rules_dialog",
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.2.dp, WingspanTokens.Gold.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
        ) {
            AsyncDrawableImage(
                resId = R.drawable.img_wingspan_hero,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholderColor = WingspanTokens.ForestDeep,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(WingspanArtPalette.C_22000000, WingspanArtPalette.C_CC101B17)))
            )
            Text(
                text = strings.t(
                    "Four rounds · three habitats · a flock of real birds.",
                    "چهار دور · سه زیستگاه · گله‌ای از پرندگان واقعی."
                ),
                color = WingspanArtPalette.C_FFFFF7E6,
                fontFamily = WingspanTokens.displayFont(),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
            )
        }
        RulesSection(
            title = strings.t("1 · The Three Actions", "۱ · سه کنش اصلی"),
            body = strings.t(
                "On your turn, either play a bird from your hand or take one of three habitat actions: Forest → gain food dice from the birdfeeder; Grassland → lay eggs on your birds; Wetland → draw bird cards from the tray or deck. More birds in a row make that row's action stronger (1, 2, 2, 3, 3, 4).",
                "در نوبت خود یا پرنده‌ای از دست بازی می‌کنید یا یکی از سه کنش زیستگاه را انجام می‌دهید: جنگل ← گرفتن تاس غذا از دان‌خوری؛ چمنزار ← گذاشتن تخم روی پرندگان؛ تالاب ← کشیدن کارت پرنده از سینی یا دسته. پرنده بیشتر در هر ردیف کنش آن را قوی‌تر می‌کند (۱، ۲، ۲، ۳، ۳، ۴)."
            ),
        )
        RulesSection(
            title = strings.t("2 · Playing a Bird", "۲ · بازی کردن پرنده"),
            body = strings.t(
                "Pay the bird's food cost shown on its card, then pay eggs equal to the number of birds already in the chosen habitat row (slots 1–5 cost 0–4 eggs). Two food of any kind may substitute for one needed food, and Nectar is wild. When played, the bird's white power triggers immediately. On later habitat actions, each brown power in that row triggers automatically in row order.",
                "هزینه غذای کارت را بپردازید، سپس به تعداد پرندگان موجود در ردیف زیستگاه انتخاب‌شده تخم بپردازید (جایگاه‌های ۱ تا ۵ هزینه ۰ تا ۴ تخم دارند). دو غذای دلخواه می‌تواند جای یک غذای موردنیاز را بگیرد و شهد غذای همه‌کاره است. قدرت سفید هنگام بازی فوراً فعال می‌شود و قدرت‌های قهوه‌ای در کنش‌های بعدی همان ردیف به‌ترتیب ردیف فعال می‌شوند."
            ),
        )
        RulesSection(
            title = strings.t("3 · Four Rounds & Goals", "۳ · چهار دور و اهداف"),
            body = strings.t(
                "The game lasts 4 rounds; each player takes 8, 7, 6 and 5 turns in them. Each round has a goal: GREEN side awards majority points (5 / 2 / 1, ties split and round down); BLUE side awards 1 point per matching item up to 5. Rows with 2 or 4 birds unlock an optional +1 (discard a card for a die, pay 1 food for an egg, or discard an egg for a card).",
                "بازی ۴ دور طول می‌کشد و هر بازیکن در آن‌ها ۸، ۷، ۶ و ۵ نوبت دارد. هر دور یک هدف دارد: روی سبز امتیاز اکثریت (۵ / ۲ / ۱، مساوی‌ها تقسیم و رو به پایین گرد می‌شوند) و روی آبی هر مورد ۱ امتیاز تا حداکثر ۵. ردیف‌های دارای ۲ یا ۴ پرنده یک پاداش اختیاری باز می‌کنند (دور انداختن کارت برای یک تاس، پرداخت ۱ غذا برای یک تخم یا دور انداختن یک تخم برای یک کارت)."
            ),
        )
        RulesSection(
            title = strings.t("4 · Final Scoring", "۴ · امتیاز نهایی"),
            body = strings.t(
                "Add up: printed bird points + 1 VP per egg + 1 VP per cached food + 1 VP per tucked card + bonus card matches + round-goal points + yellow game-end bird powers, plus nectar majorities and the Duet bonus from the always-enabled expansions. Ties are broken by most unused food.",
                "جمع کنید: امتیاز چاپی پرندگان + ۱ امتیاز برای هر تخم + ۱ امتیاز برای هر غذای ذخیره‌شده + ۱ امتیاز برای هر کارت جاسازی‌شده + امتیاز کارت جایزه + امتیاز اهداف دور + قدرت‌های پایان‌بازی زرد، به‌همراه اکثریت شهد و پاداش دوئت از بسته‌های همیشه‌فعال. در تساوی، غذای استفاده‌نشده بیشتر برنده است."
            ),
        )
        Text(
            text = strings.expansionsTitle,
            color = WingspanTokens.uiTextPrimary,
            fontFamily = WingspanTokens.displayFont(),
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
        WingspanCatalog.expansionInfos().forEach { info ->
            val shape = RoundedCornerShape(15.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(WingspanTokens.uiSurfaceAlt.copy(alpha = 0.6f))
                    .border(0.9.dp, WingspanTokens.uiBorder, shape)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, WingspanTokens.Gold.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
                ) {
                    AsyncDrawableImage(
                        resId = info.artRes,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        placeholderColor = WingspanTokens.Forest,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = strings.expansion(info.expansion),
                        color = WingspanTokens.uiTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = (if (isPersian) info.featuresFa else info.featuresEn).joinToString(" · "),
                        color = WingspanTokens.uiTextMuted,
                        fontSize = 9.5.sp,
                        lineHeight = 12.5.sp,
                    )
                }
            }
        }
        Text(
            text = strings.t(
                "Bird photography sourced from Wikipedia / Wikimedia Commons · design artwork generated with FLUX.",
                "عکس پرندگان از ویکی‌پدیا / ویکی‌مدیا کامنز · تصاویر طراحی با FLUX ساخته شده‌اند."
            ),
            color = WingspanTokens.uiTextMuted.copy(alpha = 0.8f),
            fontSize = 8.5.sp,
            lineHeight = 11.sp,
        )
        WingspanPrimaryButton(
            text = strings.continueLabel,
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wingspan_rules_continue"),
        )
    }
}

@Composable
private fun RulesSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            color = WingspanTokens.uiTextPrimary,
            fontFamily = WingspanTokens.displayFont(),
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
        )
        Text(
            text = body,
            color = WingspanTokens.uiTextMuted,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
        )
    }
}

// -------------------------------------------------------------------------
// Log & end-game dialogs
// -------------------------------------------------------------------------

@Composable
fun WingspanLogDialog(
    state: WingspanMatchState,
    strings: WingspanStrings,
    onDismiss: () -> Unit,
) {
    WingspanDialogCard(
        title = strings.matchLog,
        subtitle = strings.t("A chronicle of your expedition.", "رویدادنامه سفر شما."),
        onDismiss = onDismiss,
        strings = strings,
        dialogTestTag = "wingspan_log_dialog",
    ) {
        val logGold = WingspanTokens.accentGold()
        val logTeal = WingspanTokens.tealText()
        val logPositive = WingspanTokens.positiveText()
        val logDanger = WingspanTokens.dangerText()
        if (state.log.isEmpty()) {
            Text(
                text = strings.t("No events have been logged yet.", "هنوز رویدادی ثبت نشده است."),
                color = WingspanTokens.uiTextMuted,
                fontSize = 11.5.sp,
            )
        }
        state.log.asReversed().forEach { entry ->
            val tone = when (entry.tone.name) {
                "POWER" -> logDanger
                "ROUND" -> logTeal
                "SCORING" -> logGold
                "ACTION" -> logPositive
                else -> WingspanTokens.uiTextMuted
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WingspanTokens.uiSurfaceAlt.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${strings.t("R", "د")}${strings.digits(entry.round)}",
                        color = tone,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = entry.actorName,
                        color = WingspanTokens.uiTextPrimary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Text(
                    text = if (strings.isPersian && entry.messageFa.isNotBlank()) entry.messageFa else entry.messageEn,
                    color = WingspanTokens.uiTextMuted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}

@Composable
fun WingspanEndGameDialog(
    state: WingspanMatchState,
    scores: List<PlayerScore>,
    strings: WingspanStrings,
    onPlayAgain: () -> Unit,
    onExitToHub: () -> Unit,
    onDismiss: () -> Unit,
) {
    val winner = scores.firstOrNull { it.rank == 1 } ?: scores.firstOrNull()
    val winners = scores.filter { it.rank == 1 }
    val winnerHeadline = when {
        scores.isEmpty() -> strings.expeditionComplete
        winners.size > 1 -> strings.t(
            "${winners.joinToString(" & ") { it.playerName }} share the dawn count!",
            "${winners.joinToString(" و ") { it.playerName }} در شمارش سپیده‌دم مساوی شدند!",
        )
        else -> strings.t(
            "${winner?.playerName ?: ""} wins the dawn count!",
            "${winner?.playerName ?: ""} برنده شمارش سپیده‌دم شد!",
        )
    }
    val shape = RoundedCornerShape(26.dp)
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        scrimColor = WingspanArtPalette.C_CC08110F,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .heightIn(max = 800.dp)
                .testTag("wingspan_end_dialog"),
            shape = shape,
            color = WingspanTokens.uiSurface,
            border = BorderStroke(1.6.dp, WingspanTokens.GoldBright),
            shadowElevation = 20.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                ) {
                    AsyncDrawableImage(
                        resId = R.drawable.img_wingspan_bonus_art,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        placeholderColor = WingspanTokens.ForestDeep,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(WingspanArtPalette.C_55000000, WingspanArtPalette.C_33000000, WingspanArtPalette.C_EE101B17)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) strings.expeditionComplete else strings.expeditionComplete.uppercase(),
                            color = WingspanTokens.GoldBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = if (strings.isPersian) 0.sp else 1.8.sp,
                        )
                        Text(
                            text = winnerHeadline,
                            color = WingspanArtPalette.C_FFFFF8E8,
                            fontFamily = WingspanTokens.displayFont(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 25.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(48.dp)
                            .testTag("wingspan_end_close")
                            .clip(CircleShape)
                            .background(WingspanArtPalette.C_CC12201B)
                            .border(1.dp, WingspanTokens.GoldBright, CircleShape)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.closeLabel,
                            tint = WingspanTokens.GoldPale,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    scores.forEach { score ->
                        val playerColor = state.playerById(score.playerId)?.colorHex?.let { Color(it) } ?: WingspanTokens.Forest
                        val isWinner = score.rank == 1
                        val cardShape = RoundedCornerShape(16.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(if (isWinner) WingspanTokens.GoldPale.copy(alpha = 0.42f) else WingspanTokens.uiSurfaceAlt.copy(alpha = 0.6f))
                                .border(if (isWinner) 1.5.dp else 0.9.dp, if (isWinner) WingspanTokens.Gold else WingspanTokens.uiBorder, cardShape)
                                .padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(playerColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = strings.digits(score.rank),
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                                Text(
                                    text = score.playerName,
                                    color = WingspanTokens.uiTextPrimary,
                                    fontFamily = WingspanTokens.displayFont(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = strings.vpShort(score.total),
                                    color = WingspanTokens.accentGold(),
                                    fontFamily = WingspanTokens.displayFont(),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 22.sp,
                                    maxLines = 1,
                                )
                            }
                            ScoreBreakdownRow(strings, listOf(
                                strings.t("Birds", "پرندگان") to score.birdPoints,
                                strings.t("Eggs", "تخم‌ها") to score.eggPoints,
                                strings.t("Cached food", "غذای ذخیره") to score.cachedFoodPoints,
                                strings.t("Tucked cards", "کارت‌های جاسازی") to score.tuckedPoints,
                                strings.t("Bonus card", "کارت امتیاز") to score.bonusPoints,
                                strings.t("Round goals", "اهداف دور") to score.roundGoalPoints,
                                strings.t("Nectar", "شهد") to score.nectarPoints,
                                strings.t("Duet", "دوئت") to score.duetBonus,
                                strings.t("Powers", "قدرت‌ها") to score.extraPoints,
                            ).filter { it.second > 0 })
                            Text(
                                text = strings.tieBreakerText(score.unusedFood),
                                color = WingspanTokens.uiTextMuted,
                                fontSize = 9.5.sp,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WingspanPrimaryButton(
                            text = strings.playAgain,
                            onClick = onPlayAgain,
                            modifier = Modifier.fillMaxWidth().testTag("wingspan_end_play_again"),
                        )
                        WingspanSecondaryButton(
                            text = strings.exitToHub,
                            onClick = onExitToHub,
                            modifier = Modifier.fillMaxWidth().testTag("wingspan_end_exit"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreBreakdownRow(strings: WingspanStrings, items: List<Pair<String, Int>>) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        items.chunked(3).forEach { chunk ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                chunk.forEach { (label, value) ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(WingspanArtPalette.C_16000000)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            color = WingspanTokens.uiTextMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = strings.digits(value),
                            color = WingspanTokens.uiTextPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                repeat(3 - chunk.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
