package com.example.games.deadofwinter.ui.components

import com.example.core.ui.localizedLetterSpacing
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NoMeals
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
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
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowColonyReport
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Colony Hub End-of-Round Food Phase Ledger:
 * - Tracks live Colony ration math: 1 Food per 2 Survivors (including Care Corner helpless survivors),
 *   respecting completed Colony food-discount improvements.
 * - Lets players quickly donate a Food Supply card from hand into the Colony pantry during their turn.
 * - Surfaces the End-of-Round Food Phase execution button during [DowPhase.COLONY_PHASE] and warns
 *   when pantry rations are short (which triggers [DowStarvationPenaltyOverlay]).
 */
@Composable
fun DowFoodPhaseHubCard(
    state: DowGameState,
    viewer: DowPlayerState?,
    isMyTurn: Boolean,
    strings: DowStrings,
    onAddFoodFromHand: (String) -> Unit,
    onResolveColonyPhase: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val colony = state.colony
    val colonySurvivorsCount = state.survivorsAt(DowBoard.COLONY_ID).size
    val helplessCount = colony.inCareCount()
    val mouthsToFeed = colonySurvivorsCount + helplessCount
    val foodRequired = remember(state) { DowEngine.requiredFood(state) }
    val shortfall = (foodRequired - colony.food).coerceAtLeast(0)
    val rationsSecured = shortfall == 0
    val isColonyPhase = state.phaseEnum() == DowPhase.COLONY_PHASE

    val firstFoodCardId = remember(viewer?.hand) {
        viewer?.hand.orEmpty().firstOrNull { id ->
            DowContent.itemById(id)?.playEffect == DowPlayEffect.ADD_FOOD
        }
    }
    val nextStarvationLoss = colony.starvation + 1

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(18.dp))
            .testTag("dow_colony_food_phase_card"),
        shape = RoundedCornerShape(18.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(
            width = if (!rationsSecured || isColonyPhase) 1.8.dp else 1.2.dp,
            color = when {
                !rationsSecured -> DeadOfWinterPalette.StarvationRust
                isColonyPhase -> BurnishedGoldBright
                else -> DeadOfWinterPalette.SnowdriftPaperEdge
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeadOfWinterPalette.SnowdriftPaper,
                            DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.52f),
                        ),
                    ),
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (rationsSecured) {
                                DeadOfWinterPalette.SymbolFood.copy(alpha = 0.16f)
                            } else {
                                DeadOfWinterPalette.StarvationRust.copy(alpha = 0.18f)
                            },
                        )
                        .border(
                            1.2.dp,
                            if (rationsSecured) DeadOfWinterPalette.SymbolFood else DeadOfWinterPalette.StarvationRust,
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (rationsSecured) Icons.Default.Restaurant else Icons.Default.NoMeals,
                        contentDescription = strings.food,
                        tint = if (rationsSecured) DeadOfWinterPalette.SymbolFood else DeadOfWinterPalette.StarvationRust,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.t("END-OF-ROUND FOOD PHASE", "مرحله غذای پایان دور"),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = if (strings.isPersian) 0.sp else 0.4.sp,
                        ),
                        color = DeadOfWinterPalette.WeatheredInk,
                    )
                    Text(
                        text = strings.t(
                            "Rule: 1 Food per 2 Colony survivors (rounded up)",
                            "قانون: ۱ غذا به ازای هر ۲ بازمانده در کلنی (گرد به بالا)",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                DowStatusHint(
                    titleEn = if (rationsSecured) "Rations secured" else "Starvation",
                    titleFa = if (rationsSecured) "جیره تأمین شد" else "قحطی",
                    bodyEn = if (rationsSecured) {
                        "Rations are secured: ${colony.food} food covers the $foodRequired required for $mouthsToFeed mouths. The colony adds no starvation token this round."
                    } else {
                        "Rations are short by $shortfall. The end-of-round Food Phase adds starvation token #$nextStarvationLoss and deducts -$nextStarvationLoss Morale."
                    },
                    bodyFa = if (rationsSecured) {
                        "جیره تأمین شده است: ${strings.digit(colony.food)} غذا هزینه ${strings.digit(foodRequired)} غذای لازم برای ${strings.digit(mouthsToFeed)} نفر را می‌پوشاند. این دور ژتون قحطی اضافه نمی‌شود."
                    } else {
                        "کمبود جیره ${strings.digit(shortfall)} است. مرحله غذای پایان دور ژتون قحطی شماره ${strings.digit(nextStarvationLoss)} را اضافه و ${strings.digit(nextStarvationLoss)}- روحیه کم می‌کند."
                    },
                    strings = strings,
                    testTag = "dow_status_hint_ration",
                    popoverTestTag = "dow_status_hint_popover_ration",
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (rationsSecured) {
                            DeadOfWinterPalette.SymbolFood.copy(alpha = 0.18f)
                        } else {
                            DeadOfWinterPalette.CrisisHeaderCrimson
                        },
                        border = BorderStroke(
                            1.dp,
                            if (rationsSecured) DeadOfWinterPalette.SymbolFood else DeadOfWinterPalette.BiohazardCrimson,
                        ),
                        modifier = Modifier.testTag("dow_hub_food_ration_status"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (rationsSecured) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (rationsSecured) DeadOfWinterPalette.SymbolFood else IvoryCardSurface,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = if (rationsSecured) {
                                    strings.t("FED", "کافی")
                                } else {
                                    strings.t("STARVING", "قحطی")
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                                color = if (rationsSecured) DeadOfWinterPalette.SymbolFood else IvoryCardSurface,
                            )
                        }
                    }
                }
            }

            // Three-column Ration Ledger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FoodLedgerMetricTile(
                    label = strings.t("MOUTHS", "نفرات"),
                    value = strings.digit(mouthsToFeed),
                    subtitle = strings.t(
                        "$colonySurvivorsCount surv + $helplessCount care",
                        "${strings.digit(colonySurvivorsCount)} بازمانده + ${strings.digit(helplessCount)} ناتوان",
                    ),
                    accent = DeadOfWinterPalette.GlacierIceDeep,
                    modifier = Modifier.weight(1f),
                )
                FoodLedgerMetricTile(
                    label = strings.t("REQUIRED", "مورد نیاز"),
                    value = strings.digit(foodRequired),
                    subtitle = strings.t("1 per 2", "۱ به ازای ۲"),
                    accent = if (rationsSecured) DeadOfWinterPalette.SymbolFood else DeadOfWinterPalette.StarvationRust,
                    modifier = Modifier.weight(1f),
                )
                FoodLedgerMetricTile(
                    label = strings.t("PANTRY", "انبار غذا"),
                    value = strings.digit(colony.food),
                    subtitle = if (rationsSecured) {
                        strings.t("+${colony.food - foodRequired} surplus", "${strings.digit(colony.food - foodRequired)}+ ذخیره")
                    } else {
                        strings.t("-$shortfall short", "${strings.digit(shortfall)}- کمبود")
                    },
                    accent = if (rationsSecured) DeadOfWinterPalette.MoraleSafeJade else DeadOfWinterPalette.BiohazardCrimson,
                    modifier = Modifier.weight(1f),
                )
            }

            // Starvation Risk Banner when pantry cannot cover required rations
            if (!rationsSecured) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = DeadOfWinterPalette.StarvationRust.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, DeadOfWinterPalette.StarvationRust.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = DeadOfWinterPalette.StarvationRust,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.t(
                                "Short $shortfall food! End-of-round Food Phase adds Starvation Token #$nextStarvationLoss and deducts -$nextStarvationLoss Morale.",
                                "کمبود ${strings.digit(shortfall)} غذا! پایان دور ژتون قحطی #${strings.digit(nextStarvationLoss)} اضافه و ${strings.digit(nextStarvationLoss)}- روحیه کم می‌کند.",
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.StarvationRust,
                        )
                    }
                }
            }

            // Quick Actions: Donate Food Card from Hand + Run End-of-Round Food Phase
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (firstFoodCardId != null && isMyTurn && state.phaseEnum() == DowPhase.PLAYER_TURNS) {
                    val itemName = DowContent.itemById(firstFoodCardId)?.let {
                        if (strings.isPersian) it.nameFa else it.name
                    } ?: strings.food
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onAddFoodFromHand(firstFoodCardId)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dow_hub_add_food_card_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeadOfWinterPalette.SymbolFood,
                            contentColor = IvoryCardSurface,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = strings.t("Stock $itemName (+1 Food)", "افزودن $itemName (+۱ غذا)"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (isColonyPhase) {
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onResolveColonyPhase()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dow_hub_run_food_phase_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (rationsSecured) ImperialJade else DeadOfWinterPalette.CrisisHeaderCrimson,
                            contentColor = IvoryCardSurface,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = if (rationsSecured) Icons.Default.Restaurant else Icons.Default.NoMeals,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (rationsSecured) {
                                strings.t("Run Food Phase (-$foodRequired Food)", "اجرای مرحله غذا (${strings.digit(foodRequired)}- غذا)")
                            } else {
                                strings.t("Run Food Phase (Starvation!)", "اجرای مرحله غذا (قحطی!)")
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
}

@Composable
private fun FoodLedgerMetricTile(
    label: String,
    value: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = IvoryCardSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = localizedLetterSpacing(0.5.sp),
                ),
                color = DeadOfWinterPalette.WeatheredInkMuted,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                color = accent,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                color = DeadOfWinterPalette.WeatheredInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Weathered-parchment Starvation Penalty Overlay triggered whenever the End-of-Round Food Phase
 * cannot meet the Colony's 1-food-per-2-survivors requirement.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowStarvationPenaltyOverlay(
    state: DowGameState,
    report: DowColonyReport,
    strings: DowStrings,
    onAcknowledge: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val tokensAfter = report.starvationTokensAfter.coerceAtLeast(state.colony.starvation).coerceAtLeast(1)
    val moraleLost = report.starvationMoraleLost.coerceAtLeast(tokensAfter)
    val shortfall = (report.foodRequired - report.foodAvailableBefore).coerceAtLeast(1)

    GuildEdgeToEdgeDialog(
        onDismissRequest = onAcknowledge,
        dismissOnBackPress = true,
        dismissOnClickOutside = false,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                // The overlay scrolls internally; capping the height keeps the whole
                // sheet on screen instead of letting it grow past the window.
                .heightIn(max = 560.dp)
                .shadow(18.dp, RoundedCornerShape(22.dp))
                .testTag("dow_starvation_penalty_overlay"),
            shape = RoundedCornerShape(22.dp),
            color = DeadOfWinterPalette.SnowdriftPaper,
            border = BorderStroke(2.2.dp, DeadOfWinterPalette.StarvationRust),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GildedCornerOrnamentCanvas(
                    modifier = Modifier.matchParentSize(),
                    color = DeadOfWinterPalette.StarvationRust.copy(alpha = 0.45f),
                    inset = 10.dp,
                    armLength = 14.dp,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    // Distressed Crimson-Rust Starvation Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        DeadOfWinterPalette.CrisisHeaderCrimson,
                                        DeadOfWinterPalette.StarvationRust,
                                    ),
                                ),
                            )
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.NoMeals,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(30.dp),
                        )
                        Text(
                            text = strings.t("STARVATION PENALTY", "جریمه قحطی و گرسنگی"),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = if (strings.isPersian) 0.sp else 1.sp,
                            ),
                            color = IvoryCardSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = strings.t(
                                "END-OF-ROUND FOOD PHASE FAILED",
                                "مرحله غذای پایان دور ناکام ماند",
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                            ),
                            color = BurnishedGoldBright,
                        )
                    }

                    // Parchment Body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = strings.t(
                                "The pantry ran dry before every mouth in the Colony could be fed. Hunger gnaws at morale and a permanent Starvation Token is added to the food supply.",
                                "انبار غذای کلنی پیش از سیر کردن همه بازماندگان خالی شد. گرسنگی روحیه کلنی را خرد می‌کند و یک ژتون قحطی دائمی اضافه می‌شود.",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DeadOfWinterPalette.WeatheredInk,
                            textAlign = TextAlign.Center,
                        )

                        // Ration Shortfall Breakdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FoodLedgerMetricTile(
                                label = strings.t("MOUTHS", "نفرات"),
                                value = strings.digit(report.mouthsToFeed),
                                subtitle = strings.t("in Colony", "در کلنی"),
                                accent = DeadOfWinterPalette.GlacierIceDeep,
                                modifier = Modifier.weight(1f),
                            )
                            FoodLedgerMetricTile(
                                label = strings.t("NEEDED", "نیاز"),
                                value = strings.digit(report.foodRequired),
                                subtitle = strings.t("1 per 2", "۱ به ۲"),
                                accent = DeadOfWinterPalette.StarvationRust,
                                modifier = Modifier.weight(1f),
                            )
                            FoodLedgerMetricTile(
                                label = strings.t("HAD", "موجود"),
                                value = strings.digit(report.foodAvailableBefore),
                                subtitle = strings.t("-$shortfall short", "${strings.digit(shortfall)}- کمبود"),
                                accent = DeadOfWinterPalette.BiohazardCrimson,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        BrassOrnamentDivider()

                        // Physical Starvation Tokens Stack
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dow_starvation_token_stack"),
                            shape = RoundedCornerShape(14.dp),
                            color = DeadOfWinterPalette.StarvationRust.copy(alpha = 0.12f),
                            border = BorderStroke(1.2.dp, DeadOfWinterPalette.StarvationRust.copy(alpha = 0.65f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DowStatusHint(
                                    titleEn = "Starvation tokens",
                                    titleFa = "ژتون‌های قحطی",
                                    bodyEn = "Cumulative starvation tokens: $tokensAfter. Starvation tokens are permanent for the rest of the game; every later Food Phase applies their morale penalty again.",
                                    bodyFa = "مجموع ژتون‌های قحطی: ${strings.digit(tokensAfter)}. ژتون‌های قحطی تا پایان بازی دائمی هستند؛ هر مرحله غذای بعدی دوباره جریمه روحیه آن‌ها را اعمال می‌کند.",
                                    strings = strings,
                                    testTag = "dow_status_hint_starvation_tokens",
                                    popoverTestTag = "dow_status_hint_popover_starvation_tokens",
                                ) {
                                    Text(
                                        text = strings.t(
                                            "CUMULATIVE STARVATION TOKENS: $tokensAfter",
                                            "مجموع ژتون‌های قحطی: ${strings.digit(tokensAfter)}",
                                        ),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                        color = DeadOfWinterPalette.StarvationRust,
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    repeat(tokensAfter) { idx ->
                                        Surface(
                                            shape = CircleShape,
                                            color = DeadOfWinterPalette.StarvationRust,
                                            border = BorderStroke(1.4.dp, BurnishedGoldBright),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.NoMeals,
                                                    contentDescription = null,
                                                    tint = IvoryCardSurface,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = "#${strings.digit(idx + 1)}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                                    color = IvoryCardSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Exact Morale Penalty Callout
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dow_starvation_morale_penalty"),
                            shape = RoundedCornerShape(14.dp),
                            color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.14f),
                            border = BorderStroke(1.4.dp, DeadOfWinterPalette.BiohazardCrimson),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = strings.morale,
                                        tint = DeadOfWinterPalette.BiohazardCrimson,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column {
                                        Text(
                                            text = strings.t("MORALE PENALTY APPLIED", "جریمه روحیه اعمال شد"),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = DeadOfWinterPalette.BiohazardCrimson,
                                        )
                                        Text(
                                            text = strings.t(
                                                "Colony Morale now at ${state.colony.morale} / 10",
                                                "روحیه فعلی کلنی: ${strings.digit(state.colony.morale)} از ۱۰",
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeadOfWinterPalette.WeatheredInkMuted,
                                        )
                                    }
                                }
                                DowStatusHint(
                                    titleEn = "Starvation penalty",
                                    titleFa = "جریمه قحطی",
                                    bodyEn = "Starvation added token #$tokensAfter and removed $moraleLost Morale. Starvation tokens stay for the rest of the game and reduce Morale again in every later Food Phase.",
                                    bodyFa = "قحطی ژتون شماره ${strings.digit(tokensAfter)} را اضافه کرد و ${strings.digit(moraleLost)} روحیه کم کرد. ژتون‌های قحطی تا پایان بازی می‌مانند و در هر مرحله غذای بعدی دوباره روحیه را کم می‌کنند.",
                                    strings = strings,
                                    testTag = "dow_status_hint_starvation_penalty",
                                    popoverTestTag = "dow_status_hint_popover_starvation_penalty",
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = DeadOfWinterPalette.BiohazardCrimson,
                                    ) {
                                        Text(
                                            text = "-${strings.digit(moraleLost)}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                            color = IvoryCardSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(2.dp))

                        Button(
                            onClick = {
                                haptics.milestoneConfirm()
                                onAcknowledge()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("dow_starvation_ack_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeadOfWinterPalette.CrisisHeaderCrimson,
                                contentColor = IvoryCardSurface,
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = strings.t("ACKNOWLEDGE STARVATION PENALTY", "تأیید جریمه قحطی"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            )
                        }
                    }
                }
            }
        }
    }
}
