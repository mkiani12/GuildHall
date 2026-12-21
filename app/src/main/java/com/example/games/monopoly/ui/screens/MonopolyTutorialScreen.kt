package com.example.games.monopoly.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.ImperialJade
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GuildLobbyBottomBar
import com.example.core.ui.GuildLobbyScaffold
import com.example.games.monopoly.ui.MonopolyStrings
import com.example.games.monopoly.ui.components.GildedDieFace

/**
 * Interactive 5-step Monopoly Classic Atlantic City Tutorial screen.
 */
@Composable
fun MonopolyTutorialScreen(
    onFinish: () -> Unit,
    onBack: () -> Unit,
) {
    val isPersian = LocalAppStrings.current.isPersian
    val haptics = rememberBoardHaptics()
    val steps = MonopolyStrings.rulesSections(isPersian)
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val isLast = stepIndex >= steps.lastIndex

    BackHandler(onBack = onBack)

    GuildLobbyScaffold(
        title = if (isPersian) "آموزش مونوپولی کلاسیک" else "Monopoly Classic Tutorial",
        subtitle = if (isPersian) "گام ${stepIndex + 1} از ${steps.size}" else "Step ${stepIndex + 1} of ${steps.size}",
        leadingIcon = Icons.Default.School,
        backTestTag = "monopoly_tutorial_back_btn",
        onBack = onBack,
        badgeText = "${stepIndex + 1}/${steps.size}",
        rootTestTag = "monopoly_tutorial_screen",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = MonopolyStrings.subtitle(isPersian),
                rightSummary = "${stepIndex + 1}/${steps.size}",
                ctaLabel = if (isLast) {
                    if (isPersian) "پایان آموزش" else "Finish Tutorial"
                } else {
                    if (isPersian) "گام بعدی" else "Next Step"
                },
                ctaIcon = if (isLast) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                ctaTestTag = "monopoly_tutorial_next_btn",
                onCtaClick = {
                    if (isLast) {
                        haptics.milestoneConfirm()
                        onFinish()
                    } else {
                        haptics.cardTap()
                        stepIndex++
                    }
                },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Step progress indicator pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                steps.indices.forEach { dotIdx ->
                    val active = dotIdx == stepIndex
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (active) 26.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) BurnishedGold
                                else if (dotIdx < stepIndex) ImperialJade
                                else BurnishedGold.copy(alpha = 0.28f),
                            ),
                    )
                }
            }

            val (heading, body) = steps[stepIndex.coerceIn(0, steps.lastIndex)]
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.6.dp, BurnishedGold),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    GildedCornerOrnamentCanvas(
                        color = BurnishedGold.copy(alpha = 0.50f),
                        inset = 9.dp,
                        armLength = 12.dp,
                        modifier = Modifier.matchParentSize(),
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GildedDieFace(value = ((stepIndex * 2) % 6) + 1, sizeDp = 36.dp)
                            GildedDieFace(value = ((stepIndex * 2 + 3) % 6) + 1, sizeDp = 36.dp)
                        }
                        BrassOrnamentDivider(color = BurnishedGold.copy(alpha = 0.45f))
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (stepIndex > 0) {
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        stepIndex--
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(if (isPersian) "گام قبلی" else "Previous Step", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
