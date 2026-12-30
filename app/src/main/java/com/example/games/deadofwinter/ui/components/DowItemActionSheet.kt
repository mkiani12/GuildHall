package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.ui.guildNavBarSafePadding
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowCrisisDef
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

private enum class DowItemSheetPicker { USE, EQUIP }

/**
 * Per-card action sheet opened by tapping a hand card in the footer Hand tab.
 *
 * Lists every action that specific card supports (use printed effect, equip, contribute to
 * the active crisis, or toggle multi-select) with plain-language explanations in the active
 * language. Disabled rows remain visible with a clear reason.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DowItemActionSheet(
    item: DowItemDef,
    state: DowGameState,
    viewer: DowPlayerState,
    actingSurvivor: DowSurvivorState?,
    crisis: DowCrisisDef?,
    isMyTurn: Boolean,
    selectedForCrisis: Boolean,
    strings: DowStrings,
    onDismiss: () -> Unit,
    onPlay: (targetSurvivorId: String?) -> Unit,
    onMoveWithFuel: (itemId: String, destinationId: String) -> Unit,
    onEquip: (targetSurvivorId: String) -> Unit,
    onContributeToCrisis: () -> Unit,
    onToggleSelection: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var picker by remember(item.id) { mutableStateOf<DowItemSheetPicker?>(null) }
    var fuelDestinationPickerOpen by remember(item.id) { mutableStateOf(false) }

    val living = viewer.livingSurvivors()
    val itemName = if (strings.isPersian) item.nameFa else item.name
    val primarySymbol = item.symbols.firstOrNull()
    val accent = primarySymbol?.let(::dowSymbolColor) ?: DeadOfWinterPalette.SymbolJunk
    val symbolLabels = item.symbols.joinToString(" · ") { dowSymbolLabel(it, strings) }
    val printedText = if (strings.isPersian) item.textFa else item.text
    val equipText = if (strings.isPersian) item.equipTextFa else item.equipText
    val useCopy = dowItemUseCopy(item, strings)
    val crisisMatch = crisis != null && item.symbols.any { it in crisis.preventSymbols }

    val notYourTurn = strings.t("Not your turn.", "نوبت شما نیست.")
    val noLivingSurvivor = strings.t("No living survivor.", "بازمانده زنده‌ای ندارید.")

    val fuelMove = item.playEffect == DowPlayEffect.FUEL_MOVE
    val fuelActor = actingSurvivor?.takeIf { !it.isDead } ?: living.firstOrNull()
    val fuelActorMovedReason = strings.t(
        "This survivor already moved this turn.",
        "این بازمانده در این نوبت حرکت کرده است.",
    )
    val fuelDestinations = if (fuelMove) {
        val actor = fuelActor
        if (actor == null) {
            emptyList()
        } else {
            buildList {
                add(DowBoard.COLONY_ID)
                addAll(state.locations.keys)
            }.distinct().filter { destinationId ->
                destinationId != actor.locationId &&
                    (destinationId != DowBoard.LONE_WOLF_DEN || viewer.isLoneWolf) &&
                    (destinationId == DowBoard.COLONY_ID || state.locations[destinationId] != null)
            }
        }
    } else {
        emptyList()
    }
    val fuelDestinationsWithRoom = fuelDestinations.count { !DowEngine.destinationIsFull(state, it) }
    val fuelBlockedReason = when {
        !isMyTurn -> notYourTurn
        fuelActor == null -> noLivingSurvivor
        fuelActor.movedThisTurn -> fuelActorMovedReason
        else -> null
    }

    fun pick(target: String) {
        when (picker) {
            DowItemSheetPicker.EQUIP -> {
                haptics.milestoneConfirm()
                onEquip(target)
            }
            DowItemSheetPicker.USE -> {
                haptics.cardTap()
                onPlay(target)
            }
            null -> Unit
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeadOfWinterPalette.SnowdriftPaper,
        contentColor = DeadOfWinterPalette.WeatheredInk,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        modifier = Modifier.testTag("dow_item_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .guildNavBarSafePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                DowFramedCardArtBanner(
                    artRes = DowCardArtCatalog.itemArtworkRes(item),
                    contentDescription = itemName,
                    modifier = Modifier.size(width = 300.dp, height = 225.dp),
                    height = 225.dp,
                    cornerRadius = 12.dp,
                    borderColor = BurnishedGold.copy(alpha = 0.72f),
                    tintGlaze = DowCardArtCatalog.itemTintColor(item.kind),
                    scrimAlpha = 0.18f,
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    testTag = "dow_item_sheet_art_${item.id}",
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(1.4.dp, BurnishedGold),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(accent)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = primarySymbol?.let(::dowSymbolIcon) ?: Icons.Default.Style,
                            contentDescription = symbolLabels.ifBlank { null },
                            tint = DeadOfWinterPalette.SnowdriftPaper,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = itemName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (symbolLabels.isNotBlank()) {
                            Text(
                                text = symbolLabels,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                        }
                        if (printedText.isNotBlank()) {
                            Text(
                                text = printedText,
                                style = MaterialTheme.typography.bodySmall,
                                color = DeadOfWinterPalette.WeatheredInk,
                            )
                        }
                        if (item.equippable && equipText.isNotBlank()) {
                            Text(
                                text = strings.t("Equip: ", "تجهیز: ") + equipText,
                                style = MaterialTheme.typography.bodySmall,
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                        }
                    }
                }
            }

            if (useCopy != null) {
                if (fuelMove) {
                    DowItemActionRow(
                        icon = useCopy.icon,
                        title = strings.t("Move with fuel — choose a destination", "حرکت با سوخت — مقصد را انتخاب کنید"),
                        explanation = fuelBlockedReason ?: if (fuelDestinationsWithRoom == 0) {
                            strings.t(
                                "No location has a free survivor space right now. This card will not be spent.",
                                "اکنون هیچ مکانی جای خالی برای بازمانده ندارد. این کارت مصرف نمی‌شود.",
                            )
                        } else {
                            strings.t(
                                "Choose a destination: that survivor moves there without an Exposure roll, then the card goes to the waste pile.",
                                "یک مقصد انتخاب کنید: آن بازمانده بدون پرتاب تاس خطرات به آنجا می‌رود، سپس کارت به زباله می‌رود.",
                            )
                        },
                        enabled = fuelBlockedReason == null,
                        accent = DeadOfWinterPalette.SymbolFuel,
                        testTag = "dow_item_action_use",
                        onClick = {
                            haptics.cardTap()
                            picker = null
                            fuelDestinationPickerOpen = !fuelDestinationPickerOpen
                        },
                    )
                    if (fuelDestinationPickerOpen && fuelBlockedReason == null) {
                        DowFuelDestinationPicker(
                            destinations = fuelDestinations,
                            state = state,
                            strings = strings,
                            onPick = { destinationId ->
                                haptics.milestoneConfirm()
                                onMoveWithFuel(item.id, destinationId)
                            },
                        )
                    }
                } else {
                    val useTargets = when (item.playEffect) {
                        DowPlayEffect.HEAL_WOUND -> living.filter { it.wounds > 0 || it.frostbite > 0 }
                        DowPlayEffect.REMOVE_DESPAIR -> living.filter { it.despair > 0 }
                        else -> living
                    }
                    val disabledReason = when {
                        !isMyTurn -> notYourTurn
                        useCopy.needsSurvivor && living.isEmpty() -> noLivingSurvivor
                        item.playEffect == DowPlayEffect.HEAL_WOUND && useTargets.isEmpty() -> strings.t(
                            "None of your living survivors have wounds or frostbite.",
                            "هیچ‌یک از بازمانده‌های زنده شما زخم یا سرمازدگی ندارد.",
                        )
                        item.playEffect == DowPlayEffect.REMOVE_DESPAIR && useTargets.isEmpty() -> strings.t(
                            "None of your living survivors have despair.",
                            "هیچ‌یک از بازمانده‌های زنده شما نشانه ناامیدی ندارد.",
                        )
                        else -> null
                    }
                    DowItemActionRow(
                        icon = useCopy.icon,
                        title = useCopy.title,
                        explanation = disabledReason ?: useCopy.explanation,
                        enabled = disabledReason == null,
                        accent = DeadOfWinterPalette.MoraleSafeJade,
                        testTag = "dow_item_action_use",
                        onClick = {
                            haptics.cardTap()
                            if (useCopy.needsSurvivor) {
                                picker = if (picker == DowItemSheetPicker.USE) null else DowItemSheetPicker.USE
                            } else {
                                onPlay(actingSurvivor?.takeIf { !it.isDead }?.instanceId)
                            }
                        },
                    )
                }
            }

            if (item.equippable) {
                val disabledReason = when {
                    !isMyTurn -> notYourTurn
                    living.isEmpty() -> noLivingSurvivor
                    else -> null
                }
                DowItemActionRow(
                    icon = Icons.Default.CheckCircle,
                    title = strings.t("Equip to a survivor", "تجهیز به یک بازمانده"),
                    explanation = disabledReason ?: equipExplanation(item, strings),
                    enabled = disabledReason == null,
                    accent = BurnishedGold,
                    testTag = "dow_item_action_equip",
                    onClick = {
                        haptics.cardTap()
                        picker = if (picker == DowItemSheetPicker.EQUIP) null else DowItemSheetPicker.EQUIP
                    },
                )
            }

            val crisisDisabledReason = when {
                !isMyTurn -> notYourTurn
                viewer.isExiled -> strings.t("Exiled players cannot contribute.", "تبعیدشدگان نمی‌توانند کمک کنند.")
                crisis == null -> strings.t("No crisis is active right now.", "اکنون هیچ بحرانی فعال نیست.")
                else -> null
            }
            DowItemActionRow(
                icon = Icons.Default.Warning,
                title = strings.t("Contribute to the crisis", "کمک به بحران"),
                explanation = crisisDisabledReason ?: if (crisisMatch) {
                    strings.t(
                        "This card matches the crisis: it adds +1 and leaves your hand for the crisis pile.",
                        "این کارت با بحران همخوان است: ۱+ اضافه می‌کند و از دست شما به توده بحران می‌رود.",
                    )
                } else {
                    strings.t(
                        "No matching symbol: this card counts against the crisis (-1). Mismatched cards still count, so contribute only if you must.",
                        "هیچ نماد همخوانی ندارد: این کارت علیه بحران شمرده می‌شود (۱−). کارت ناهمخوان هم شمرده می‌شود، پس فقط در صورت ضرورت کمک کنید.",
                    )
                },
                enabled = crisisDisabledReason == null,
                accent = if (crisisMatch) DeadOfWinterPalette.MoraleSafeJade else DeadOfWinterPalette.NoiseAmber,
                testTag = "dow_item_action_crisis",
                onClick = {
                    haptics.milestoneConfirm()
                    onContributeToCrisis()
                },
            )

            DowItemActionRow(
                icon = if (selectedForCrisis) Icons.Default.CheckCircle else Icons.Default.AddCircle,
                title = strings.t("Select for multi-contribute", "انتخاب برای کمک چندتایی"),
                explanation = if (selectedForCrisis) {
                    strings.t(
                        "This card is already selected — tap to remove it from the selection.",
                        "این کارت از قبل انتخاب شده است — برای حذف از انتخاب لمس کنید.",
                    )
                } else {
                    strings.t(
                        "Keep this card selected so the deck's Play Item and Add to Crisis buttons can act on it.",
                        "این کارت را انتخاب‌شده نگه دارید تا دکمه‌های بازی کالا و کمک به بحران پنل روی آن کار کنند.",
                    )
                },
                enabled = true,
                accent = DeadOfWinterPalette.GlacierIceDeep,
                testTag = "dow_item_action_select",
                onClick = {
                    haptics.cardTap()
                    onToggleSelection()
                },
            )

            if (picker != null) {
                val pickerSurvivors = when {
                    picker == DowItemSheetPicker.USE && item.playEffect == DowPlayEffect.HEAL_WOUND ->
                        living.filter { it.wounds > 0 || it.frostbite > 0 }
                    picker == DowItemSheetPicker.USE && item.playEffect == DowPlayEffect.REMOVE_DESPAIR ->
                        living.filter { it.despair > 0 }
                    else -> living
                }
                DowItemTargetPicker(
                    living = pickerSurvivors,
                    viewer = viewer,
                    strings = strings,
                    onPick = ::pick,
                )
            }
        }
    }
}
