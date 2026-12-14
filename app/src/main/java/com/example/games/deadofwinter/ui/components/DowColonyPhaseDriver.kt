package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowColonyPhaseSequence
import com.example.games.deadofwinter.engine.DowColonyPhaseStep
import com.example.games.deadofwinter.model.DowColonyReport
import com.example.games.deadofwinter.ui.DowStrings

/** One board-mode beat: camera zone, bilingual copy, and hold duration. */
@Immutable
data class DowColonyPhaseCue(
    val step: DowColonyPhaseStep,
    val stepNumber: Int,
    val zoneKey: String,
    val titleEn: String,
    val titleFa: String,
    val detailEn: String,
    val detailFa: String,
    val holdMs: Long,
)

/** Pure cue builder: focus [DowColonyPhaseCue.zoneKey], hold [DowColonyPhaseCue.holdMs], advance. */
object DowColonyPhaseDriver {
    private const val ANIMATED_STEP_MS = 1_500L
    private const val FAST_STEP_MS = 650L
    fun zoneKeyFor(step: DowColonyPhaseStep): String = when (step) {
        DowColonyPhaseStep.FOOD -> "pantry"
        DowColonyPhaseStep.WASTE -> "waste"
        DowColonyPhaseStep.CRISIS -> "crisis"
        DowColonyPhaseStep.ZOMBIES -> "doors"
        DowColonyPhaseStep.ROUND_ADVANCE -> "round"
    }

    fun stepDurationMs(animationsEnabled: Boolean): Long = if (animationsEnabled) ANIMATED_STEP_MS else FAST_STEP_MS
    fun cueFor(sequence: DowColonyPhaseSequence, animationsEnabled: Boolean): DowColonyPhaseCue {
        val hold = stepDurationMs(animationsEnabled)
        val en = DowStrings(false)
        val fa = DowStrings(true)
        return when (sequence.step) {
            DowColonyPhaseStep.FOOD -> foodCue(sequence.report, en, fa, hold)
            DowColonyPhaseStep.WASTE -> wasteCue(sequence.report, en, fa, hold)
            DowColonyPhaseStep.CRISIS -> crisisCue(sequence.report, en, fa, hold)
            DowColonyPhaseStep.ZOMBIES -> zombiesCue(sequence.report, en, fa, hold)
            DowColonyPhaseStep.ROUND_ADVANCE -> roundCue(sequence.report, en, fa, hold)
        }
    }

    private fun foodCue(report: DowColonyReport, en: DowStrings, fa: DowStrings, hold: Long): DowColonyPhaseCue {
        val tokens = report.starvationTokensAfter
        val lost = report.starvationMoraleLost
        val left = (report.foodAvailableBefore - report.foodPaid).coerceAtLeast(0)
        val titleEn = when {
            report.starved && lost > 0 -> "The pot is empty. Starvation ${en.number(tokens)}: ${en.signed(-lost)} morale."
            report.starved -> "The pot is empty. Starvation ${en.number(tokens)}."
            report.foodPaid > 0 -> "${en.number(report.foodPaid)} tins into the pot. ${en.number(left)} left."
            else -> "No tins needed tonight."
        }
        val titleFa = when {
            report.starved && lost > 0 -> "دیگ خالی است. گرسنگی ${fa.number(tokens)}: ${fa.signed(-lost)} روحیه."
            report.starved -> "دیگ خالی است. گرسنگی ${fa.number(tokens)}."
            report.foodPaid > 0 -> "${fa.number(report.foodPaid)} قوطی در دیگ. ${fa.number(left)} باقی مانده."
            else -> "امشب قوطی لازم نیست."
        }
        val detailEn = if (report.starved) {
            "${en.ratio(report.foodPaid, report.foodRequired)} tins paid · ${en.number(report.mouthsToFeed)} mouths · hunger bites"
        } else "Everyone eats."
        val detailFa = if (report.starved) {
            "${fa.ratio(report.foodPaid, report.foodRequired)} قوطی پرداخت شد · ${fa.number(report.mouthsToFeed)} نفر سر دیگ · گرسنگی می‌گزد"
        } else "همه غذا می‌خورند."
        return cue(DowColonyPhaseStep.FOOD, titleEn, titleFa, detailEn, detailFa, hold)
    }
    private fun wasteCue(report: DowColonyReport, en: DowStrings, fa: DowStrings, hold: Long): DowColonyPhaseCue {
        val lost = report.wasteMoraleLost
        val titleEn = if (lost > 0) {
            "The heap is swept. ${en.number(report.wasteCount)} cards: ${en.signed(-lost)} morale."
        } else {
            "The heap is swept. ${en.number(report.wasteCount)} cards. No morale lost."
        }
        val titleFa = if (lost > 0) {
            "توده جارو شد. ${fa.number(report.wasteCount)} کارت: ${fa.signed(-lost)} روحیه."
        } else {
            "توده جارو شد. ${fa.number(report.wasteCount)} کارت. بدون کاهش روحیه."
        }
        val detailEn = "${en.number(report.wasteCount)} cards in the heap · ${en.number(lost)} morale lost."
        val detailFa = "${fa.number(report.wasteCount)} کارت در توده · ${fa.number(lost)} روحیه از دست رفت."
        return cue(DowColonyPhaseStep.WASTE, titleEn, titleFa, detailEn, detailFa, hold)
    }
    private fun crisisCue(report: DowColonyReport, en: DowStrings, fa: DowStrings, hold: Long): DowColonyPhaseCue {
        val titleEn = report.crisisTitleEn.ifBlank { "The crisis" }
        val titleFa = report.crisisTitleFa.ifBlank { "بحران" }
        val needed = report.crisisNeeded.coerceAtLeast(1)
        val detailEn = when {
            report.crisisPrevented && report.crisisBonus ->
                "Prevented — ${en.ratio(report.crisisPoints, needed)}. Bonus ${en.signed(report.crisisMoraleDelta)} morale."
            report.crisisPrevented -> "Prevented — ${en.ratio(report.crisisPoints, needed)}."
            report.crisisMoraleDelta < 0 -> "Shortfall: ${en.signed(report.crisisMoraleDelta)} morale."
            else -> "Shortfall — the colony holds."
        }
        val detailFa = when {
            report.crisisPrevented && report.crisisBonus ->
                "مهار شد — ${fa.ratio(report.crisisPoints, needed)}. پاداش ${fa.signed(report.crisisMoraleDelta)} روحیه."
            report.crisisPrevented -> "مهار شد — ${fa.ratio(report.crisisPoints, needed)}."
            report.crisisMoraleDelta < 0 -> "کمبود: ${fa.signed(report.crisisMoraleDelta)} روحیه."
            else -> "کمبود — کلنی دوام آورد."
        }
        return cue(DowColonyPhaseStep.CRISIS, titleEn, titleFa, detailEn, detailFa, hold)
    }
    private fun zombiesCue(report: DowColonyReport, en: DowStrings, fa: DowStrings, hold: Long): DowColonyPhaseCue {
        val titleEn = "Zombies at the doors: ${en.number(report.zombiesAdded)}."
        val titleFa = "زامبی‌ها پشت درها: ${fa.number(report.zombiesAdded)}."
        val lossEn = if (report.survivorsLost > 0) "${en.number(report.survivorsLost)} lost" else "no one lost"
        val lossFa = if (report.survivorsLost > 0) "${fa.number(report.survivorsLost)} بازمانده از دست رفت" else "بدون تلفات"
        val detailEn = if (report.zombiesAdded <= 0) {
            "The doors hold. No new dead."
        } else {
            listOf(zombieSites(report, en, persian = false).ifBlank { "the doors" }, lossEn).joinToString(" · ")
        }
        val detailFa = if (report.zombiesAdded <= 0) {
            "درها بسته ماندند. مرده‌ای نیامد."
        } else {
            listOf(zombieSites(report, fa, persian = true).ifBlank { "درها" }, lossFa).joinToString(" · ")
        }
        return cue(DowColonyPhaseStep.ZOMBIES, titleEn, titleFa, detailEn, detailFa, hold)
    }
    private fun roundCue(report: DowColonyReport, en: DowStrings, fa: DowStrings, hold: Long): DowColonyPhaseCue {
        val titleEn = "Round ${en.number(report.completedRound)} ends. Round ${en.number(report.nextRound)} begins."
        val titleFa = "دور ${fa.number(report.completedRound)} پایان یافت. دور ${fa.number(report.nextRound)} آغاز می‌شود."
        val detailEn = if (report.nextFirstPlayerName.isNotBlank()) {
            "${report.nextFirstPlayerName} takes the first player token · ${en.number(report.moraleAfter)} morale."
        } else {
            "Of ${en.number(report.maxRounds)} rounds · ${en.number(report.moraleAfter)} morale."
        }
        val detailFa = if (report.nextFirstPlayerName.isNotBlank()) {
            "${report.nextFirstPlayerName} نشانه نفر اول را می‌گیرد · ${fa.number(report.moraleAfter)} روحیه."
        } else {
            "از ${fa.number(report.maxRounds)} دور · ${fa.number(report.moraleAfter)} روحیه."
        }
        return cue(DowColonyPhaseStep.ROUND_ADVANCE, titleEn, titleFa, detailEn, detailFa, hold)
    }
    private fun zombieSites(report: DowColonyReport, strings: DowStrings, persian: Boolean): String = buildList {
        if (report.colonyZombiesAdded > 0) {
            add("${DowBoard.nameFor(DowBoard.COLONY_ID, persian)} ${strings.signed(report.colonyZombiesAdded)}")
        }
        report.locationZombiesAdded.entries
            .filter { it.key != DowBoard.COLONY_ID && it.value > 0 }
            .sortedBy { it.key }
            .forEach { (id, delta) -> add("${DowBoard.nameFor(id, persian)} ${strings.signed(delta)}") }
    }.joinToString(" · ")
    private fun cue(
        step: DowColonyPhaseStep,
        titleEn: String,
        titleFa: String,
        detailEn: String,
        detailFa: String,
        hold: Long,
    ): DowColonyPhaseCue = DowColonyPhaseCue(
        step = step,
        stepNumber = step.index + 1,
        zoneKey = zoneKeyFor(step),
        titleEn = titleEn,
        titleFa = titleFa,
        detailEn = detailEn,
        detailFa = detailFa,
        holdMs = hold,
    )
}

/** Bottom-center chapter rail: five gold pips, active filled, cue copy per step, no interaction. */
@Composable
fun DowBoardColonyChapter(
    sequence: DowColonyPhaseSequence?,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    if (sequence == null) return
    val p = DeadOfWinterPalette
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedContent(
            targetState = sequence.step,
            transitionSpec = {
                (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260))) togetherWith
                    fadeOut(tween(150))
            },
            label = "dow_board_colony_chapter_step",
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("dow_board_colony_chapter"),
        ) { step ->
            val cue = DowColonyPhaseDriver.cueFor(sequence.copy(step = step), animationsEnabled = true)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = p.FrostTableNight.copy(alpha = 0.92f),
                border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.9f)),
                shadowElevation = 10.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DowColonyPhaseStep.entries.forEach { pip ->
                            DowChapterPip(step = pip, current = step, strings = strings)
                        }
                    }
                    Text(
                        text = strings.ratio(step.index + 1, DowColonyPhaseStep.TOTAL_STEPS),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = BurnishedGoldBright,
                    )
                    Column(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) cue.titleFa else cue.titleEn,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = p.SnowdriftPaper,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (strings.isPersian) cue.detailFa else cue.detailEn,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.GlacierIce,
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
private fun DowChapterPip(step: DowColonyPhaseStep, current: DowColonyPhaseStep, strings: DowStrings) {
    val p = DeadOfWinterPalette
    val done = step.index < current.index
    val active = step == current
    Surface(
        modifier = Modifier
            .size(18.dp)
            .testTag("dow_board_colony_chapter_pip_${step.index + 1}"),
        shape = CircleShape,
        color = when {
            active -> BurnishedGoldBright
            done -> BurnishedGold
            else -> p.FrostTableNight
        },
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = if (active) 1f else 0.65f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = strings.digit(step.index + 1),
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                color = if (active || done) p.WeatheredInk else BurnishedGoldBright,
            )
        }
    }
}
