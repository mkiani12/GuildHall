package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowCrisisDef
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Separate Start-of-Round Parchment Crisis Board Overlay for Dead of Winter.
 *
 * Mirrors the physical board game's weathered parchment Crisis card & anonymous face-down
 * contribution pile:
 * - Appears automatically at the start of every round when a new Crisis is revealed, and can
 *   be reopened anytime from the Colony Hub or Command Deck.
 * - Displays the Crisis story, required resource symbols, anonymous face-down contribution
 *   stack, Heroic +2 bonus, and a detailed Penalty for Failure ledger.
 * - Allows the active non-exiled player to select resource cards from their hand and contribute
 *   them face-down directly from the overlay.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowCrisisBoardOverlay(
    state: DowGameState,
    viewer: DowPlayerState?,
    isMyTurn: Boolean,
    isStartOfRoundBanner: Boolean,
    strings: DowStrings,
    onContributeCards: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val crisis = state.currentCrisis() ?: return
    val haptics = rememberBoardHaptics()
    var selectedItemIds by remember(state.revision, viewer?.id, crisis.id) {
        mutableStateOf<List<String>>(emptyList())
    }

    val requiredCount = remember(state) { DowEngine.crisisNeeded(state) }
    val contributedCount = remember(state.crisisContributions) {
        state.crisisContributions.sumOf { it.itemIds.size }
    }
    val bonusTarget = requiredCount + 2
    val progressFraction = if (requiredCount > 0) {
        (contributedCount.toFloat() / requiredCount.toFloat()).coerceIn(0f, 1f)
    } else 1f
    val collapseWarning = state.colony.morale - crisis.failureMorale <= 0

    val viewerHand = viewer?.hand.orEmpty()
    val sortedHand = remember(viewerHand, crisis.preventSymbols) {
        viewerHand.sortedByDescending { id ->
            DowContent.itemById(id)?.symbols?.any { it in crisis.preventSymbols } == true
        }
    }
    val canContribute = isMyTurn && viewer != null && !viewer.isExiled && !viewer.isEliminated

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        dismissOnBackPress = true,
        dismissOnClickOutside = true,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("dow_crisis_board_overlay"),
            shape = RoundedCornerShape(22.dp),
            color = DeadOfWinterPalette.SnowdriftPaper,
            border = BorderStroke(2.2.dp, BurnishedGold),
            shadowElevation = 24.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                CrisisParchmentBackdrop(modifier = Modifier.matchParentSize())

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                ) {
                        // 1. Wax-Sealed Crimson Tabletop Crisis Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            DeadOfWinterPalette.BiohazardDark,
                                            DeadOfWinterPalette.CrisisHeaderCrimson,
                                            DeadOfWinterPalette.BiohazardDark,
                                        ),
                                    ),
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            GildedCornerOrnamentCanvas(
                                modifier = Modifier.matchParentSize(),
                                color = BurnishedGoldBright.copy(alpha = 0.4f),
                                inset = 4.dp,
                                armLength = 10.dp,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.55f))
                                        .border(1.6.dp, BurnishedGoldBright, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = strings.crisis,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isStartOfRoundBanner) {
                                            strings.t(
                                                "ROUND ${strings.digit(state.round)} START · NEW COLONY CRISIS",
                                                "شروع دور ${strings.digit(state.round)} · بحران جدید کلنی",
                                            )
                                        } else {
                                            strings.t(
                                                "ROUND ${strings.digit(state.round)} · COLONY CRISIS BOARD",
                                                "دور ${strings.digit(state.round)} · تابلو بحران کلنی",
                                            )
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                        ),
                                        color = BurnishedGoldBright,
                                        maxLines = 2,
                                        softWrap = true,
                                        lineHeight = 12.sp,
                                        overflow = TextOverflow.Visible,
                                    )
                                    Text(
                                        text = if (strings.isPersian) crisis.titleFa else crisis.titleEn,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = DeadOfWinterPalette.SnowdriftPaper,
                                        maxLines = 2,
                                        softWrap = true,
                                        lineHeight = 18.sp,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("dow_crisis_overlay_close"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.close,
                                        tint = DeadOfWinterPalette.SnowdriftPaper,
                                    )
                                }
                            }
                        }

                        // 2. Scrollable Aged-Parchment Crisis Ledger
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DowFramedCardArtBanner(
                                artRes = DowCardArtCatalog.crisisArtworkRes(crisis),
                                contentDescription = if (strings.isPersian) crisis.titleFa else crisis.titleEn,
                                height = 104.dp,
                                cornerRadius = 12.dp,
                                borderColor = DeadOfWinterPalette.CrisisHeaderCrimson.copy(alpha = 0.72f),
                                tintGlaze = DeadOfWinterPalette.BiohazardCrimson,
                                scrimAlpha = 0.54f,
                                testTag = "dow_crisis_overlay_art",
                            )

                            // Narrative Dispatch Quote
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = "“${if (strings.isPersian) crisis.narrativeFa else crisis.narrativeEn}”",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = FontStyle.Italic,
                                        lineHeight = 20.sp,
                                    ),
                                    color = DeadOfWinterPalette.WeatheredInk,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }

                            // Required Prevention Symbols + Anonymous Face-Down Pile Side-by-Side
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Physical Fanned Face-Down Crisis Pile
                                Box(
                                    modifier = Modifier
                                        .width(86.dp)
                                        .height(114.dp)
                                        .testTag("dow_crisis_overlay_pile"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (contributedCount >= 3) {
                                        com.example.core.ui.AsyncDrawableImage(
                                            resId = R.drawable.img_dow_cardback,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            placeholderColor = DeadOfWinterPalette.FrostTableNight,
                                            targetWidthDp = 68.dp,
                                            targetHeightDp = 94.dp,
                                            modifier = Modifier
                                                .size(width = 68.dp, height = 94.dp)
                                                .offset(x = (-6).dp, y = 4.dp)
                                                .rotate(-8f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, BurnishedGold, RoundedCornerShape(8.dp)),
                                        )
                                    }
                                    if (contributedCount >= 2) {
                                        com.example.core.ui.AsyncDrawableImage(
                                            resId = R.drawable.img_dow_cardback,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            placeholderColor = DeadOfWinterPalette.FrostTableNight,
                                            targetWidthDp = 68.dp,
                                            targetHeightDp = 94.dp,
                                            modifier = Modifier
                                                .size(width = 68.dp, height = 94.dp)
                                                .offset(x = 5.dp, y = 2.dp)
                                                .rotate(7f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, BurnishedGold, RoundedCornerShape(8.dp)),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(width = 72.dp, height = 100.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.8.dp, BurnishedGoldBright, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        com.example.core.ui.AsyncDrawableImage(
                                            resId = R.drawable.img_dow_cardback,
                                            contentDescription = strings.crisis,
                                            contentScale = ContentScale.Crop,
                                            placeholderColor = DeadOfWinterPalette.FrostTableNight,
                                            targetWidthDp = 72.dp,
                                            targetHeightDp = 100.dp,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.88f),
                                            border = BorderStroke(1.2.dp, BurnishedGoldBright),
                                        ) {
                                            Text(
                                                text = strings.digit(contributedCount),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                                color = BurnishedGoldBright,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }

                                // Prevent Requirements & Progress Bar
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = strings.t("PREVENT WITH SYMBOLS", "نمادهای مورد نیاز پیشگیری"),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                                        ),
                                        color = DeadOfWinterPalette.CrisisHeaderCrimson,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        crisis.preventSymbols.forEach { sym ->
                                            val symColor = dowSymbolColor(sym)
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = symColor,
                                                border = BorderStroke(1.dp, BurnishedGoldBright),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = dowSymbolIcon(sym),
                                                        contentDescription = dowSymbolLabel(sym, strings),
                                                        tint = DeadOfWinterPalette.SnowdriftPaper,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        text = dowSymbolLabel(sym, strings),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = DeadOfWinterPalette.SnowdriftPaper,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { progressFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = if (contributedCount >= requiredCount) ImperialJade else DeadOfWinterPalette.CrisisHeaderCrimson,
                                        trackColor = DeadOfWinterPalette.SnowdriftPaperEdge,
                                    )
                                    Text(
                                        text = strings.t(
                                            "${strings.digit(contributedCount)} sealed / ${strings.digit(requiredCount)} needed · ${strings.digit(bonusTarget)}+ for +${strings.digit(crisis.bonusMorale)} Morale",
                                            "${strings.digit(contributedCount)} مهروموم / نیاز ${strings.digit(requiredCount)} · ${strings.digit(bonusTarget)}+ برای +${strings.digit(crisis.bonusMorale)} روحیه",
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = DeadOfWinterPalette.WeatheredInk,
                                    )
                                    Text(
                                        text = strings.t(
                                            "Matching symbols score +1; wrong cards secretly subtract -1.",
                                            "نمادهای منطبق +۱ امتیاز و کارت‌های نامنطبق مخفیانه -۱ امتیاز دارند.",
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeadOfWinterPalette.WeatheredInkMuted,
                                    )
                                }
                            }

                            // Per-Player Anonymous Contribution Chips
                            if (state.crisisContributions.isNotEmpty()) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    state.crisisContributions.forEach { contrib ->
                                        val contributorName = if (contrib.playerId.startsWith("HIDDEN_")) {
                                            strings.t("Anonymous", "ناشناس")
                                        } else {
                                            state.playerById(contrib.playerId)?.name ?: contrib.playerId
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = DeadOfWinterPalette.SnowdriftPaperEdge,
                                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Layers,
                                                    contentDescription = null,
                                                    tint = DeadOfWinterPalette.CrisisHeaderCrimson,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = "$contributorName: ${strings.digit(contrib.itemIds.size)} ${strings.t("sealed", "محرمانه")}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = DeadOfWinterPalette.WeatheredInk,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. PENALTY FOR FAILURE & HEROIC BONUS LEDGER
                            CrisisPenaltyLedgerCard(
                                crisis = crisis,
                                collapseWarning = collapseWarning,
                                strings = strings,
                            )

                            BrassOrnamentDivider()

                            // 4. INTERACTIVE RESOURCE CONTRIBUTION TRAY
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dow_crisis_overlay_contribute_section"),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = strings.t("CONTRIBUTE RESOURCES FACE-DOWN", "اهدای مخفیانه منابع به بحران"),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                                        ),
                                        color = DeadOfWinterPalette.WeatheredInk,
                                    )
                                    if (selectedItemIds.isNotEmpty()) {
                                        Text(
                                            text = "${strings.selected}: ${strings.digit(selectedItemIds.size)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = DeadOfWinterPalette.CrisisHeaderCrimson,
                                        )
                                    }
                                }

                                when {
                                    viewer == null -> Unit
                                    viewer.isExiled -> {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = DeadOfWinterPalette.ExilePurple.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, DeadOfWinterPalette.ExilePurple),
                                        ) {
                                            Text(
                                                text = strings.t(
                                                    "Exiled survivors cannot contribute cards to the Colony Crisis.",
                                                    "بازماندگان تبعیدشده نمی‌توانند به بحران کلنی کارت اضافه کنند.",
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DeadOfWinterPalette.WeatheredInk,
                                                modifier = Modifier.padding(10.dp),
                                            )
                                        }
                                    }
                                    sortedHand.isEmpty() -> {
                                        Text(
                                            text = strings.t(
                                                "Your hand is currently empty. Search outer locations this round to gather supplies.",
                                                "دست شما اکنون خالی است. در این دور مکان‌های بیرونی را برای منابع جست‌وجو کنید.",
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DeadOfWinterPalette.WeatheredInkMuted,
                                        )
                                    }
                                    else -> {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            contentPadding = PaddingValues(vertical = 2.dp),
                                        ) {
                                            itemsIndexed(sortedHand) { idx, itemId ->
                                                val item = DowContent.itemById(itemId) ?: return@itemsIndexed
                                                val matches = item.symbols.any { it in crisis.preventSymbols }
                                                val isSelected = itemId in selectedItemIds
                                                DowPhysicalItemCard(
                                                    item = item,
                                                    selected = isSelected,
                                                    matchesCrisis = matches,
                                                    strings = strings,
                                                    onClick = {
                                                        if (canContribute) {
                                                            haptics.cardTap()
                                                            selectedItemIds = if (isSelected) {
                                                                selectedItemIds - itemId
                                                            } else {
                                                                selectedItemIds + itemId
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("dow_crisis_hand_card_$idx"),
                                                )
                                            }
                                        }

                                        if (canContribute) {
                                            Button(
                                                onClick = {
                                                    haptics.milestoneConfirm()
                                                    val cardsToSubmit = selectedItemIds
                                                    selectedItemIds = emptyList()
                                                    onContributeCards(cardsToSubmit)
                                                },
                                                enabled = selectedItemIds.isNotEmpty(),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = DeadOfWinterPalette.CrisisHeaderCrimson,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("dow_crisis_overlay_contribute_btn"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Layers,
                                                    contentDescription = null,
                                                    tint = BurnishedGoldBright,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (selectedItemIds.isEmpty()) {
                                                        strings.t("Tap Cards Above to Contribute Face-Down", "کارت‌های بالا را برای کمک انتخاب کنید")
                                                    } else {
                                                        strings.t(
                                                            "Contribute ${strings.digit(selectedItemIds.size)} Card(s) Face-Down",
                                                            "اهدای مخفیانه ${strings.digit(selectedItemIds.size)} کارت به بحران",
                                                        )
                                                    },
                                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = strings.t(
                                                    "You can contribute cards to this Crisis during your turn.",
                                                    "در نوبت خود می‌توانید کارت‌هایتان را به این بحران اضافه کنید.",
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DeadOfWinterPalette.WeatheredInkMuted,
                                            )
                                        }
                                    }
                                }
                            }

                            // 5. Primary Enter-Round / Return Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BeveledLacquerCtaButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("dow_crisis_overlay_dismiss_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isStartOfRoundBanner) {
                                            strings.t(
                                                "Begin Round ${strings.digit(state.round)}",
                                                "آغاز دور ${strings.digit(state.round)}",
                                            )
                                        } else {
                                            strings.t("Return to Colony Table", "بازگشت به میز کلنی")
                                        },
                                        color = IvoryCardSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrisisPenaltyLedgerCard(
    crisis: DowCrisisDef,
    collapseWarning: Boolean,
    strings: DowStrings,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_crisis_penalty_ledger"),
        shape = RoundedCornerShape(14.dp),
        color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.09f),
        border = BorderStroke(1.5.dp, DeadOfWinterPalette.CrisisHeaderCrimson),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Dangerous,
                        contentDescription = null,
                        tint = DeadOfWinterPalette.BiohazardCrimson,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = strings.t("PENALTY FOR FAILURE", "جریمه شکست بحران"),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                        ),
                        color = DeadOfWinterPalette.CrisisHeaderCrimson,
                    )
                }
                if (collapseWarning) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DeadOfWinterPalette.BiohazardCrimson,
                    ) {
                        Text(
                            text = strings.t("FATAL MORALE", "سقوط روحیه!"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                            ),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (crisis.failureMorale > 0) {
                    PenaltyBadge(
                        icon = Icons.Default.Favorite,
                        text = strings.t("-${strings.digit(crisis.failureMorale)} Morale", "-${strings.digit(crisis.failureMorale)} روحیه"),
                        tint = DeadOfWinterPalette.BiohazardCrimson,
                    )
                }
                if (crisis.failureZombiesColony > 0) {
                    PenaltyBadge(
                        icon = Icons.Default.Warning,
                        text = strings.t("+${strings.digit(crisis.failureZombiesColony)} Colony Zombies", "+${strings.digit(crisis.failureZombiesColony)} زامبی کلنی"),
                        tint = DeadOfWinterPalette.BiohazardDark,
                    )
                }
                if (crisis.failureZombiesLocations > 0) {
                    PenaltyBadge(
                        icon = Icons.Default.Warning,
                        text = strings.t("+${strings.digit(crisis.failureZombiesLocations)} Outskirts Zombies", "+${strings.digit(crisis.failureZombiesLocations)} زامبی حاشیه"),
                        tint = DeadOfWinterPalette.BiohazardDark,
                    )
                }
                if (crisis.failureDespair > 0) {
                    PenaltyBadge(
                        icon = Icons.Default.Psychology,
                        text = strings.t("+${strings.digit(crisis.failureDespair)} Despair", "+${strings.digit(crisis.failureDespair)} ناامیدی"),
                        tint = DeadOfWinterPalette.DespairViolet,
                    )
                }
                if (crisis.failureBandits > 0) {
                    PenaltyBadge(
                        icon = Icons.Default.Groups,
                        text = strings.t("+${strings.digit(crisis.failureBandits)} Bandits", "+${strings.digit(crisis.failureBandits)} راهزن"),
                        tint = DeadOfWinterPalette.CrossroadsHeaderAmber,
                    )
                }
                if (crisis.failureWaste > 0) {
                    PenaltyBadge(
                        icon = Icons.Default.DeleteOutline,
                        text = strings.t("+${strings.digit(crisis.failureWaste)} Waste", "+${strings.digit(crisis.failureWaste)} زباله"),
                        tint = DeadOfWinterPalette.WasteMoss,
                    )
                }
            }

            // Heroic Bonus Footer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = ImperialJade,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = strings.t(
                        "Heroic Resolve (+2 extra matching cards): Gain +${strings.digit(crisis.bonusMorale)} Morale",
                        "عزم قهرمانانه (+۲ کارت منطبق اضافه): دریافت +${strings.digit(crisis.bonusMorale)} روحیه",
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ImperialJade,
                )
            }
        }
    }
}

@Composable
private fun PenaltyBadge(
    icon: ImageVector,
    text: String,
    tint: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = DeadOfWinterPalette.WeatheredInk,
            )
        }
    }
}

@Composable
private fun CrisisParchmentBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    DeadOfWinterPalette.SnowdriftPaper,
                    DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.62f),
                    DeadOfWinterPalette.SnowdriftPaper,
                ),
            ),
        )
        // Double-ruled parchment frame matching physical Dead of Winter Crisis boards
        val outerInset = 8.dp.toPx()
        val innerInset = 12.dp.toPx()
        drawRoundRect(
            color = DeadOfWinterPalette.CrisisHeaderCrimson.copy(alpha = 0.28f),
            topLeft = Offset(outerInset, outerInset),
            size = Size(size.width - outerInset * 2, size.height - outerInset * 2),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx()),
        )
        drawRoundRect(
            color = BurnishedGold.copy(alpha = 0.35f),
            topLeft = Offset(innerInset, innerInset),
            size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            style = Stroke(width = 0.8.dp.toPx()),
        )
    }
}
