package com.example.games.deadofwinter.ui.components

import com.example.core.ui.mirrorForRtl

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowColonyPhaseSequence
import com.example.games.deadofwinter.engine.DowColonyPhaseStep
import com.example.games.deadofwinter.engine.DowPacingDirector
import com.example.games.deadofwinter.model.DowColonyReport
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Interactive 5-Step Colony Phase Storyboard Dialog:
 * 1. Pay Food -> 2. Check Waste -> 3. Resolve Crisis -> 4. Add Zombies -> 5. Advance Round.
 * Auto-advances smoothly with an animated progress bar while providing always-reachable
 * Next, Skip, and Opt-Out to Quick Summary controls.
 */
@Composable
fun DowColonyPhaseSequenceOverlay(
    sequence: DowColonyPhaseSequence,
    strings: DowStrings,
    onNextStep: () -> Unit,
    onSkipAll: () -> Unit,
    onSwitchToCompactSummary: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val timerProgress = remember(sequence.id, sequence.step) { Animatable(0f) }

    // Smooth auto-advance countdown for each step
    LaunchedEffect(sequence.id, sequence.step) {
        timerProgress.snapTo(0f)
        timerProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = DowPacingDirector.COLONY_STEP_AUTO_ADVANCE_MS.toInt(),
                easing = LinearEasing,
            ),
        )
        onNextStep()
    }

    val accent = stepAccent(sequence.step, sequence.report)

    GuildEdgeToEdgeDialog(
        onDismissRequest = onSkipAll,
        dismissOnBackPress = true,
        dismissOnClickOutside = false,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("dow_colony_phase_sequence_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = DeadOfWinterPalette.FrostTableSlate,
            border = BorderStroke(2.dp, accent),
            shadowElevation = 22.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                // Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    DeadOfWinterPalette.FrostTableNight,
                                    accent.copy(alpha = 0.28f),
                                    DeadOfWinterPalette.FrostTableNight,
                                ),
                            ),
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    GildedCornerOrnamentCanvas(
                        modifier = Modifier.matchParentSize(),
                        color = BurnishedGoldBright.copy(alpha = 0.35f),
                        inset = 4.dp,
                        armLength = 10.dp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.t(
                                        "COLONY PHASE · ROUND ${strings.digit(sequence.report.completedRound)}",
                                        "مرحله کلنی · دور ${strings.digit(sequence.report.completedRound)}",
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                    ),
                                    color = BurnishedGoldBright,
                                )
                                Text(
                                    text = stepTitle(sequence.step, strings),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = DeadOfWinterPalette.FrostTableNight,
                                border = BorderStroke(1.dp, accent),
                            ) {
                                Text(
                                    text = "${strings.digit(sequence.stepNumber)} / ${strings.digit(sequence.totalSteps)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        // Segmented Milestone Rail
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dow_colony_step_rail"),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DowColonyPhaseStep.entries.take(sequence.totalSteps).forEach { step ->
                                val isDone = step.index < sequence.step.index
                                val isCurrent = step == sequence.step
                                val pillColor = when {
                                    isCurrent -> accent
                                    isDone -> ImperialJade
                                    else -> DeadOfWinterPalette.FrostTableBorder.copy(alpha = 0.55f)
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCurrent) pillColor.copy(alpha = 0.28f) else DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.7f),
                                    border = BorderStroke(if (isCurrent) 1.4.dp else 0.8.dp, pillColor),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Default.Check else stepIcon(step),
                                            contentDescription = null,
                                            tint = pillColor,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Auto-advance progress bar
                LinearProgressIndicator(
                    progress = { timerProgress.value },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp),
                    color = accent,
                    trackColor = DeadOfWinterPalette.FrostTableNight,
                )

                // Animated Step Content
                AnimatedContent(
                    targetState = sequence.step,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInHorizontally { it / 5 }) togetherWith
                            (fadeOut(tween(160)) + slideOutHorizontally { -it / 5 })
                    },
                    label = "dow_colony_step_body",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) { activeStep ->
                    when (activeStep) {
                        DowColonyPhaseStep.FOOD -> FoodStepCard(sequence.report, strings)
                        DowColonyPhaseStep.WASTE -> WasteStepCard(sequence.report, strings)
                        DowColonyPhaseStep.CRISIS -> CrisisStepCard(sequence.report, strings)
                        DowColonyPhaseStep.ZOMBIES -> ZombiesStepCard(sequence.report, strings)
                        DowColonyPhaseStep.ROUND_ADVANCE -> RoundAdvanceStepCard(sequence.report, strings)
                    }
                }

                // Bottom Controls: Skip + Next/Finish + Opt-out link
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onSkipAll()
                            },
                            border = BorderStroke(1.2.dp, DeadOfWinterPalette.FrostTableBorder),
                            modifier = Modifier
                                .weight(0.42f)
                                .heightIn(min = 48.dp)
                                .testTag("dow_colony_step_skip_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = null,
                                tint = DeadOfWinterPalette.GlacierIce,
                                modifier = Modifier.size(18.dp).mirrorForRtl(),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.t("Skip", "رد کردن"),
                                color = DeadOfWinterPalette.SnowdriftPaper,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Button(
                            onClick = {
                                haptics.milestoneConfirm()
                                onNextStep()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BurnishedGold,
                                contentColor = DeadOfWinterPalette.WeatheredInk,
                            ),
                            modifier = Modifier
                                .weight(0.58f)
                                .heightIn(min = 48.dp)
                                .testTag("dow_colony_step_next_button"),
                        ) {
                            Text(
                                text = if (sequence.isLastStep) {
                                    strings.t("Continue", "ادامه")
                                } else {
                                    strings.t("Next Step", "مرحله بعد")
                                },
                                fontWeight = FontWeight.Black,
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        TextButton(
                            onClick = onSwitchToCompactSummary,
                            modifier = Modifier.testTag("dow_colony_opt_out_animations_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.FastForward,
                                contentDescription = null,
                                tint = DeadOfWinterPalette.GlacierIce,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = strings.t(
                                    "Turn off animations (switch to compact summary)",
                                    "خاموش کردن انیمیشن‌ها (نمایش خلاصه کوتاه)",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = DeadOfWinterPalette.GlacierIce,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodStepCard(report: DowColonyReport, strings: DowStrings) {
    val alert = report.starved
    val accent = if (alert) DeadOfWinterPalette.BiohazardCrimson else ImperialJade
    StepSurfaceBox(accent = accent) {
        StepIconHeader(
            icon = Icons.Default.Restaurant,
            accent = accent,
            title = if (alert) {
                strings.t("Starvation Strikes the Colony!", "قحطی به کلنی رسید!")
            } else {
                strings.t("Colony Fed Successfully", "غذای کلنی تأمین شد")
            },
            subtitle = strings.t(
                "${strings.digit(report.mouthsToFeed)} mouths to feed · Needed ${strings.digit(report.foodRequired)} food (Had ${strings.digit(report.foodAvailableBefore)})",
                "${strings.digit(report.mouthsToFeed)} نفر در کلنی · نیاز به ${strings.digit(report.foodRequired)} غذا (موجودی ${strings.digit(report.foodAvailableBefore)})",
            ),
        )
        StepOutcomeBadge(
            text = if (alert) {
                strings.t(
                    "Starvation Token #${strings.digit(report.starvationTokensAfter)} · -${strings.digit(report.starvationMoraleLost)} Morale",
                    "نشانه گرسنگی شماره ${strings.digit(report.starvationTokensAfter)} · -${strings.digit(report.starvationMoraleLost)} روحیه",
                )
            } else {
                strings.t(
                    "Paid ${strings.digit(report.foodPaid)} Food · No Morale Lost",
                    "${strings.digit(report.foodPaid)} غذا مصرف شد · بدون کاهش روحیه",
                )
            },
            accent = accent,
        )
    }
}

@Composable
private fun WasteStepCard(report: DowColonyReport, strings: DowStrings) {
    val alert = report.wasteMoraleLost > 0
    val accent = if (alert) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.WasteMoss
    StepSurfaceBox(accent = accent) {
        StepIconHeader(
            icon = Icons.Default.DeleteOutline,
            accent = accent,
            title = if (alert) {
                strings.t("Overflowing Waste Pile!", "سرریز انبوه زباله!")
            } else {
                strings.t("Waste Pile Contained", "انبوه زباله تحت کنترل است")
            },
            subtitle = strings.t(
                "${strings.digit(report.wasteCount)} waste cards in pile (every 10 costs 1 Morale)",
                "${strings.digit(report.wasteCount)} کارت زباله (هر ۱۰ کارت ۱ روحیه کم می‌کند)",
            ),
        )
        StepOutcomeBadge(
            text = if (alert) {
                strings.t(
                    "-${strings.digit(report.wasteMoraleLost)} Morale from filth",
                    "-${strings.digit(report.wasteMoraleLost)} روحیه به دلیل زباله",
                )
            } else {
                strings.t("No Morale penalty this round", "بدون جریمه روحیه در این دور")
            },
            accent = accent,
        )
    }
}

@Composable
private fun CrisisStepCard(report: DowColonyReport, strings: DowStrings) {
    val accent = when {
        !report.crisisPrevented -> DeadOfWinterPalette.BiohazardCrimson
        report.crisisBonus -> BurnishedGoldBright
        else -> ImperialJade
    }
    val crisisName = if (strings.isPersian) report.crisisTitleFa.ifBlank { strings.crisis } else report.crisisTitleEn.ifBlank { strings.crisis }
    StepSurfaceBox(accent = accent) {
        StepIconHeader(
            icon = Icons.Default.Warning,
            accent = accent,
            title = when {
                !report.crisisPrevented -> strings.t("Crisis Failed: $crisisName", "شکست در بحران: $crisisName")
                report.crisisBonus -> strings.t("Crisis Overcome (+Bonus!): $crisisName", "مهار عالی بحران (پاداش!): $crisisName")
                else -> strings.t("Crisis Prevented: $crisisName", "بحران مهار شد: $crisisName")
            },
            subtitle = strings.t(
                "Contributed ${strings.digit(report.crisisPoints)} / ${strings.digit(report.crisisNeeded.coerceAtLeast(1))} required points",
                "امتیاز جمع‌شده: ${strings.digit(report.crisisPoints)} از ${strings.digit(report.crisisNeeded.coerceAtLeast(1))}",
            ),
        )
        StepOutcomeBadge(
            text = when {
                report.crisisMoraleDelta > 0 -> strings.t(
                    "+${strings.digit(report.crisisMoraleDelta)} Morale Bonus!",
                    "+${strings.digit(report.crisisMoraleDelta)} پاداش روحیه!",
                )
                report.crisisMoraleDelta < 0 -> strings.t(
                    "${strings.signed(report.crisisMoraleDelta)} Morale Penalty",
                    "${strings.signed(report.crisisMoraleDelta)} جریمه روحیه",
                )
                else -> strings.t("Colony held steady", "کلنی در امان ماند")
            },
            accent = accent,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ZombiesStepCard(report: DowColonyReport, strings: DowStrings) {
    val accent = if (report.survivorsLost > 0 || report.zombiesAdded >= 4) {
        DeadOfWinterPalette.BiohazardCrimson
    } else {
        DeadOfWinterPalette.NoiseAmber
    }
    StepSurfaceBox(accent = accent) {
        StepIconHeader(
            icon = Icons.Default.Warning,
            accent = accent,
            title = strings.t(
                "+${strings.digit(report.zombiesAdded)} Zombies Swarm the Board",
                "+${strings.digit(report.zombiesAdded)} زامبی جدید وارد نقشه شدند",
            ),
            subtitle = if (report.survivorsLost > 0) {
                strings.t(
                    "${strings.digit(report.survivorsLost)} survivor(s) overrun during the horde!",
                    "${strings.digit(report.survivorsLost)} بازمانده در هجوم زامبی‌ها کشته شد!",
                )
            } else {
                strings.t(
                    "Defenses held — no survivors overrun this wave",
                    "دفاع کلنی پایدار ماند — بدون تلفات در این موج",
                )
            },
        )

        // Per-location zombie breakdown chips
        if (report.colonyZombiesAdded > 0 || report.locationZombiesAdded.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (report.colonyZombiesAdded > 0) {
                    ZombieSiteDeltaChip(
                        siteName = strings.colony,
                        delta = report.colonyZombiesAdded,
                        strings = strings,
                    )
                }
                report.locationZombiesAdded.entries.forEach { (locId, delta) ->
                    val name = DowBoard.locationById(locId)?.let { if (strings.isPersian) it.nameFa else it.nameEn } ?: locId
                    ZombieSiteDeltaChip(siteName = name, delta = delta, strings = strings)
                }
            }
        }
    }
}

@Composable
private fun RoundAdvanceStepCard(report: DowColonyReport, strings: DowStrings) {
    val accent = BurnishedGoldBright
    StepSurfaceBox(accent = accent) {
        StepIconHeader(
            icon = Icons.Default.Flag,
            accent = accent,
            title = strings.t(
                "Round ${strings.digit(report.nextRound)} of ${strings.digit(report.maxRounds)} Begins",
                "آغاز دور ${strings.digit(report.nextRound)} از ${strings.digit(report.maxRounds)}",
            ),
            subtitle = if (report.nextFirstPlayerName.isNotBlank()) {
                strings.t(
                    "First Player token passes to ${report.nextFirstPlayerName}",
                    "نشانه نفر اول به ${report.nextFirstPlayerName} منتقل شد",
                )
            } else {
                strings.t("Action dice re-rolled & new Crisis drawn", "تاس‌های اکشن ریخته شدند و بحران جدید کشیده شد")
            },
        )
        StepOutcomeBadge(
            text = strings.t(
                "Colony Morale: ${strings.digit(report.moraleAfter)} · Fresh Action Dice Ready",
                "روحیه کلنی: ${strings.digit(report.moraleAfter)} · تاس‌های جدید آماده است",
            ),
            accent = if (report.moraleAfter <= 2) DeadOfWinterPalette.BiohazardCrimson else ImperialJade,
        )
    }
}

@Composable
private fun StepSurfaceBox(
    accent: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.72f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun StepIconHeader(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f))
                .border(1.4.dp, accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                color = DeadOfWinterPalette.SnowdriftPaper,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DeadOfWinterPalette.GlacierIce,
            )
        }
    }
}

@Composable
private fun StepOutcomeBadge(text: String, accent: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.75f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = IvoryCardSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ZombieSiteDeltaChip(siteName: String, delta: Int, strings: DowStrings) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.8f)),
    ) {
        Text(
            text = "$siteName +${strings.digit(delta)}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = DeadOfWinterPalette.SnowdriftPaper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

private fun stepTitle(step: DowColonyPhaseStep, strings: DowStrings): String = when (step) {
    DowColonyPhaseStep.FOOD -> strings.t("1. Pay Food", "۱. پرداخت غذا")
    DowColonyPhaseStep.WASTE -> strings.t("2. Check Waste Pile", "۲. بررسی انبوه زباله")
    DowColonyPhaseStep.CRISIS -> strings.t("3. Resolve Active Crisis", "۳. ارزیابی بحران فعال")
    DowColonyPhaseStep.ZOMBIES -> strings.t("4. Add Zombies", "۴. ورود زامبی‌ها")
    DowColonyPhaseStep.ROUND_ADVANCE -> strings.t("5. Advance Round", "۵. آغاز دور جدید")
}

private fun stepIcon(step: DowColonyPhaseStep): ImageVector = when (step) {
    DowColonyPhaseStep.FOOD -> Icons.Default.Restaurant
    DowColonyPhaseStep.WASTE -> Icons.Default.DeleteOutline
    DowColonyPhaseStep.CRISIS -> Icons.Default.Shield
    DowColonyPhaseStep.ZOMBIES -> Icons.Default.Warning
    DowColonyPhaseStep.ROUND_ADVANCE -> Icons.Default.Flag
}

private fun stepAccent(step: DowColonyPhaseStep, report: DowColonyReport): Color = when (step) {
    DowColonyPhaseStep.FOOD -> if (report.starved) DeadOfWinterPalette.BiohazardCrimson else ImperialJade
    DowColonyPhaseStep.WASTE -> if (report.wasteMoraleLost > 0) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.WasteMoss
    DowColonyPhaseStep.CRISIS -> when {
        !report.crisisPrevented -> DeadOfWinterPalette.BiohazardCrimson
        report.crisisBonus -> BurnishedGoldBright
        else -> ImperialJade
    }
    DowColonyPhaseStep.ZOMBIES -> DeadOfWinterPalette.BiohazardCrimson
    DowColonyPhaseStep.ROUND_ADVANCE -> BurnishedGoldBright
}
