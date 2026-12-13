package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * The scenario's story and the table's Shared Main Objective.
 *
 * The objective title only appears as a one-line HUD subtitle during play, so this
 * sheet is where the narrative, the exact goal condition, the round limit and the
 * live progress live. Main-objective information is public; secret objectives stay
 * private and are never shown here.
 */
@Composable
fun DowStoryObjectiveDialog(
    state: DowGameState,
    strings: DowStrings,
    onDismiss: () -> Unit,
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

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        dismissOnBackPress = true,
        dismissOnClickOutside = true,
        applySafeDrawingPadding = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.62f))
                .clickable { onDismiss() }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 24.dp)
                .testTag("dow_story_objective_overlay"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .clickable(enabled = false) {}
                    .testTag("dow_story_objective_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(2.dp, BurnishedGold),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.t("Story & Main Objective", "داستان و هدف اصلی"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                ),
                                color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = DeadOfWinterPalette.WeatheredInk,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("dow_story_rounds"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HourglassTop,
                                    contentDescription = null,
                                    tint = DeadOfWinterPalette.GlacierIceDeep,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = strings.t(
                                        "$roundsLeft rounds left",
                                        "${strings.digit(roundsLeft)} دور مانده",
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = DeadOfWinterPalette.WeatheredInk,
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dow_story_objective_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.close,
                                tint = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                        }
                    }

                    DowFramedCardArtBanner(
                        artRes = DowCardArtCatalog.objectiveArtworkRes(),
                        contentDescription = title,
                        height = 116.dp,
                        cornerRadius = 12.dp,
                        borderColor = BurnishedGold.copy(alpha = 0.78f),
                        tintGlaze = DeadOfWinterPalette.CrossroadsHeaderAmber,
                        scrimAlpha = 0.52f,
                        testTag = "dow_story_objective_art",
                    )

                    if (narrative.isNotBlank()) {
                        Text(
                            text = narrative,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                            color = DeadOfWinterPalette.WeatheredInk,
                            modifier = Modifier.testTag("dow_story_narrative"),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.t("Shared Main Objective", "هدف اصلی مشترک"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                            )
                            Text(
                                text = goalText,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                color = DeadOfWinterPalette.WeatheredInk,
                                modifier = Modifier.testTag("dow_story_goal_text"),
                            )
                            // Progress track.
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 10.dp)
                                    .background(
                                        DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.12f),
                                        RoundedCornerShape(999.dp),
                                    )
                                    .testTag("dow_story_progress_track"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progressFraction)
                                        .heightIn(min = 10.dp)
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
                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }

                    Text(
                        text = strings.t(
                            "Main-objective progress is public. Your Secret Objective stays hidden.",
                            "پیشرفت هدف اصلی عمومی است. هدف پنهان شما مخفی می‌ماند.",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                    )
                }
            }
        }
    }
}
