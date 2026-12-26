package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Compact Story & Shared Main Objective card.
 *
 * Rendered as a non-modal overlay anchored at the top-left of the map (NOT a full-screen dialog)
 * so the table stays visible and interactive while reading the scenario, goal, clock and progress.
 */
@Composable
fun DowStoryObjectiveDialog(
    state: DowGameState,
    strings: DowStrings,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val evaluation = DowEngine.evaluateMainObjective(state)
    val objective = evaluation.objective
    val goal = if (state.settings.isHardcore() || state.settings.isCoop()) {
        objective.hardcoreGoal
    } else {
        objective.goal
    }
    val title = if (strings.isPersian) objective.titleFa else objective.titleEn
    val narrative = if (strings.isPersian) objective.narrativeFa else objective.narrativeEn
    val goalText = if (strings.isPersian) goal.descriptionFa else goal.descriptionEn
    val setup = if (strings.isPersian) objective.setupFa else objective.setupEn
    val roundsLeft = (objective.rounds - state.round + 1).coerceAtLeast(0)
    val progressFraction = if (evaluation.target <= 0) {
        0f
    } else {
        (evaluation.progress.toFloat() / evaluation.target).coerceIn(0f, 1f)
    }

    Surface(
        modifier = modifier
            .testTag("dow_story_objective_dialog"),
        shape = RoundedCornerShape(16.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(1.8.dp, BurnishedGold),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(19.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.t("Story & Main Objective", "داستان و هدف اصلی"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                        ),
                        color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = DeadOfWinterPalette.WeatheredInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("dow_story_rounds"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = null,
                            tint = DeadOfWinterPalette.GlacierIceDeep,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = strings.t(
                                "$roundsLeft rounds left",
                                "${strings.digit(roundsLeft)} دور مانده",
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.WeatheredInk,
                            maxLines = 1,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dow_story_objective_close"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.close,
                        tint = DeadOfWinterPalette.WeatheredInkMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            DowFramedCardArtBanner(
                artRes = DowCardArtCatalog.objectiveArtworkRes(),
                contentDescription = title,
                height = 66.dp,
                cornerRadius = 9.dp,
                borderColor = BurnishedGold.copy(alpha = 0.78f),
                tintGlaze = DeadOfWinterPalette.CrossroadsHeaderAmber,
                scrimAlpha = 0.52f,
                testTag = "dow_story_objective_art",
            )

            if (narrative.isNotBlank()) {
                Text(
                    text = narrative,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp),
                    color = DeadOfWinterPalette.WeatheredInk,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("dow_story_narrative"),
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = strings.t("Shared Main Objective", "هدف اصلی مشترک"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                    )
                    Text(
                        text = goalText,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp),
                        color = DeadOfWinterPalette.WeatheredInk,
                        modifier = Modifier.testTag("dow_story_goal_text"),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(
                                DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.12f),
                                RoundedCornerShape(999.dp),
                            )
                            .testTag("dow_story_progress_track"),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .height(8.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            DeadOfWinterPalette.MoraleSafeJade,
                                            DeadOfWinterPalette.GlacierIce,
                                        ),
                                    ),
                                    RoundedCornerShape(999.dp),
                                ),
                        )
                    }
                    Text(
                        text = "${strings.ratio(evaluation.progress, evaluation.target)} · " +
                            if (evaluation.complete) {
                                strings.t("Objective met", "هدف محقق شد")
                            } else {
                                strings.t("Still to go", "هنوز باقی است")
                            },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (evaluation.complete) {
                            DeadOfWinterPalette.MoraleSafeJade
                        } else {
                            DeadOfWinterPalette.WeatheredInkMuted
                        },
                        modifier = Modifier.testTag("dow_story_progress_text"),
                    )
                }
            }

            if (setup.isNotBlank()) {
                Text(
                    text = setup,
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}


/** Compact top-left overlay showing the local player's Secret Mission and live progress. */
@Composable
fun DowSecretObjectiveDialog(
    state: DowGameState,
    playerId: String?,
    strings: DowStrings,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val player = state.playerById(playerId)
    val evaluation = player?.let { DowEngine.evaluateSecretObjective(state, it.id) }
    val objective = evaluation?.objective
        ?: com.example.games.deadofwinter.data.DowContent.secretObjectiveById(
            if (player?.isExiled == true) player.exileObjectiveId ?: player.secretObjectiveId else player?.secretObjectiveId,
        )
    val title = objective?.let { if (strings.isPersian) it.titleFa else it.titleEn }
        ?: strings.t("No secret mission assigned", "هیچ ماموریت پنهانی تعیین نشده")
    val narrative = objective?.let { if (strings.isPersian) it.narrativeFa else it.narrativeEn }.orEmpty()
    val goalText = objective?.let {
        if (strings.isPersian) it.goal.descriptionFa else it.goal.descriptionEn
    } ?: strings.t(
        "This seat has no secret objective for this match (co-op or custom table).",
        "این صندلی در این بازی هدف پنهانی ندارد (همکاری یا میز سفارشی).",
    )
    val progressFraction = if (evaluation == null || evaluation.target <= 0) 0f else {
        (evaluation.progress.toFloat() / evaluation.target).coerceIn(0f, 1f)
    }
    val accent = when {
        objective?.isBetrayal == true -> DeadOfWinterPalette.BetrayerCrimson
        objective?.exiled == true -> DeadOfWinterPalette.ExilePurple
        evaluation?.complete == true -> DeadOfWinterPalette.MoraleSafeJade
        else -> DeadOfWinterPalette.GlacierIceDeep
    }
    Surface(
        modifier = modifier.testTag("dow_secret_objective_overlay"),
        shape = RoundedCornerShape(16.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(1.8.dp, accent),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.t(
                            "Secret Mission · ${player?.name ?: "—"}",
                            "ماموریت پنهان · ${player?.name ?: "—"}",
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent,
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = DeadOfWinterPalette.WeatheredInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("dow_secret_objective_title"),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dow_secret_objective_close"),
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = strings.close,
                        tint = DeadOfWinterPalette.WeatheredInkMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            if (narrative.isNotBlank()) {
                Text(
                    text = narrative,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp),
                    color = DeadOfWinterPalette.WeatheredInk,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = strings.t("Personal Goal", "هدف شخصی"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent,
                    )
                    Text(
                        text = goalText,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp),
                        color = DeadOfWinterPalette.WeatheredInk,
                        modifier = Modifier.testTag("dow_secret_objective_goal"),
                    )
                    if (evaluation != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.12f), RoundedCornerShape(999.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction)
                                    .height(8.dp)
                                    .background(
                                        Brush.horizontalGradient(listOf(accent, DeadOfWinterPalette.GlacierIce)),
                                        RoundedCornerShape(999.dp),
                                    ),
                            )
                        }
                        Text(
                            text = "${strings.ratio(evaluation.progress, evaluation.target)} · " +
                                if (evaluation.complete) strings.t("Objective met", "هدف محقق شد")
                                else strings.t("Still to go", "هنوز باقی است") +
                                    (if (objective?.requiresMainObjective == true && !evaluation.mainObjectiveComplete) {
                                        strings.t(" · needs main objective", " · نیازمند هدف اصلی")
                                    } else ""),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (evaluation.complete) DeadOfWinterPalette.MoraleSafeJade else DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }
                }
            }
        }
    }
}


/** Private peek result for a CRISIS_STUDY survivor ability (Talia Jones / Thomas Heart). */
@Composable
fun DowCrisisIntelRevealDialog(
    cardIds: List<String>,
    strings: DowStrings,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.testTag("dow_crisis_intel_reveal"),
        shape = RoundedCornerShape(16.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(1.8.dp, BurnishedGold),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.t("Crisis Deck Peek", "نگاه به دسته بحران"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                    )
                    Text(
                        text = strings.t(
                            "Only you can see the top ${cardIds.size} crisis card(s).",
                            "فقط شما ${strings.digit(cardIds.size)} کارت بالای بحران را می‌بینید.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = DeadOfWinterPalette.WeatheredInk,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dow_crisis_intel_close"),
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = strings.close,
                        tint = DeadOfWinterPalette.WeatheredInkMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            cardIds.forEachIndexed { index, id ->
                val card = com.example.games.deadofwinter.data.DowContent.crisisById(id)
                val title = card?.let { if (strings.isPersian) it.titleFa else it.titleEn } ?: id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "#${index + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = BurnishedGold,
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.WeatheredInk,
                        )
                    }
                }
            }
            Text(
                text = strings.t(
                    "You may warn the table about these cards using exactly two words. The cards stay in the crisis deck.",
                    "می‌توانید با دقیقاً دو کلمه به بقیه درباره این کارت‌ها هشدار دهید. کارت‌ها در دسته بحران باقی می‌مانند.",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = DeadOfWinterPalette.WeatheredInkMuted,
            )
        }
    }
}
