package com.example.games.mars.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.audio.rememberBoardHaptics
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

/**
 * Detailed interactive modal inspecting the 3 Global Terraforming Parameter tracks:
 * - Temperature (-30°C .. +8°C in 20 nodes) with -24°C Heat, -20°C Heat & 0°C Free Ocean bonus countdowns
 * - Oxygen (0% .. 14% in 15 nodes) with 8% (+2°C Temp) bonus countdown
 * - Oceans (0 .. 9) with Ocean Reserve & adjacency rebate details
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarsGlobalParametersDialog(
    state: MarsMatchState,
    viewingPlayer: MarsPlayerState,
    strings: MarsStringBundle,
    onDismiss: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberBoardHaptics()
    val fa = strings.isPersian
    val tempStatus = computeTempBonusStatus(state.temperature)
    val o2Status = computeOxygenBonusStatus(state.oxygen)
    val oceansRemaining = (MarsRulesEngine.MAX_OCEANS - state.oceansPlaced).coerceAtLeast(0)
    val oceanAdjBonus = if (viewingPlayer.corporationId == MarsCorpCatalog.LAKEFRONT_RESORTS) 3 else 2

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.6.dp, BurnishedGold),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .testTag("mars_global_tracks_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MarsThermometerIcon(size = 20.dp)
                    MarsOxygenBadgeIcon(size = 20.dp)
                    Text(
                        text = strings.globalTracksTitle,
                        fontFamily = MarsTokens.displayFont(fa),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = MarsTokens.uiAccentGold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.closeDesc, tint = MaterialTheme.colorScheme.onSurface)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // === 1. Temperature Stepped Ladder ===
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.1.dp, MarsTokens.TempCoral.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    MarsThermometerIcon(size = 18.dp)
                                    Text(
                                        text = if (fa) "دما (${state.temperature}°C / +8°C)" else "Temperature (${state.temperature}°C / +8°C)",
                                        fontFamily = MarsTokens.displayFont(fa),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = if (tempStatus.nextBonusTemp != null) {
                                        if (fa) "${tempStatus.stepsRemaining} گام (+${tempStatus.degreesRemaining}°) تا ${tempStatus.nextBonusTemp}°C"
                                        else "${tempStatus.stepsRemaining} step(s) (+${tempStatus.degreesRemaining}°) to ${tempStatus.nextBonusTemp}°C"
                                    } else if (state.temperature < MarsRulesEngine.MAX_TEMP) {
                                        if (fa) "${tempStatus.stepsToMax} گام تا حداکثر" else "${tempStatus.stepsToMax} step(s) to MAX"
                                    } else {
                                        if (fa) "تکمیل ✓" else "MAX ✓"
                                    },
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MarsTokens.uiAccentGold,
                                )
                            }

                            val tempValues = (-30..8 step 2).toList()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                tempValues.chunked(10).forEach { rowTemps ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        rowTemps.forEach { t ->
                                            val isCurrent = t == state.temperature
                                            val isPassed = t < state.temperature
                                            val isInNextGap = tempStatus.nextBonusTemp != null && t > state.temperature && t <= tempStatus.nextBonusTemp
                                            val isBonusNode = t in setOf(-24, -20, 0)
                                            val bg = when {
                                                isCurrent -> MarsTokens.TempCoral
                                                isPassed -> MarsTokens.TempCoral.copy(alpha = if (isDark) 0.34f else 0.24f)
                                                isInNextGap -> BurnishedGold.copy(alpha = if (isDark) 0.24f else 0.20f)
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                            val borderColor = when {
                                                isCurrent -> BurnishedGoldBright
                                                isBonusNode && t >= (tempStatus.nextBonusTemp ?: 99) -> MarsTokens.TempCoral
                                                isInNextGap -> BurnishedGold.copy(alpha = 0.75f)
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = bg,
                                                border = BorderStroke(if (isCurrent || isBonusNode) 1.3.dp else 0.7.dp, borderColor),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                ) {
                                                    Text(
                                                        text = "${t}°",
                                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                                        fontSize = 8.sp,
                                                        fontWeight = if (isCurrent || isBonusNode) FontWeight.Black else FontWeight.SemiBold,
                                                        color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        textAlign = TextAlign.Center,
                                                    )
                                                    if (isBonusNode) {
                                                        Box(
                                                            modifier = Modifier.padding(top = 1.dp),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            if (t == 0) {
                                                                MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 9.dp)
                                                            } else {
                                                                MarsOfficialResourceCube(type = MarsResourceType.HEAT, size = 9.dp)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Explicit Temperature Bonus Milestone Rows
                            listOf(-24, -20, 0).forEach { threshold ->
                                val reached = state.temperature >= threshold
                                val stepsRem = ((threshold - state.temperature) / 2).coerceAtLeast(0)
                                val rewardText = when (threshold) {
                                    0 -> if (fa) "ساخت ۱ اقیانوس رایگان" else "Place 1 Free Ocean"
                                    else -> if (fa) "+۱ تولید گرما" else "+1 Heat production"
                                }
                                GlobalMilestoneRow(
                                    thresholdLabel = "${threshold}°C",
                                    rewardLabel = rewardText,
                                    reached = reached,
                                    isNextTarget = threshold == tempStatus.nextBonusTemp,
                                    remainingText = if (fa) "$stepsRem گام (${stepsRem * 2}°C+) مانده" else "$stepsRem steps (+${stepsRem * 2}°C) left",
                                    claimedText = if (fa) "دریافت شده ✓" else "Claimed ✓",
                                    fa = fa,
                                ) {
                                    if (threshold == 0) MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 14.dp)
                                    else MarsOfficialResourceCube(type = MarsResourceType.HEAT, size = 14.dp)
                                }
                            }
                        }
                    }

                    // === 2. Oxygen Stepped Ladder ===
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.1.dp, MarsTokens.OxygenEmerald.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    MarsOxygenBadgeIcon(size = 18.dp)
                                    Text(
                                        text = if (fa) "اکسیژن (${state.oxygen}٪ / ۱۴٪)" else "Oxygen (${state.oxygen}% / 14%)",
                                        fontFamily = MarsTokens.displayFont(fa),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = if (!o2Status.bonusClaimed) {
                                        if (fa) "${o2Status.stepsRemaining}٪ مانده تا پاداش ۸٪" else "${o2Status.stepsRemaining}% left to 8% bonus"
                                    } else if (state.oxygen < MarsRulesEngine.MAX_OXYGEN) {
                                        if (fa) "${o2Status.stepsToMax}٪ تا حداکثر" else "${o2Status.stepsToMax}% left to MAX"
                                    } else {
                                        if (fa) "تکمیل ✓" else "MAX ✓"
                                    },
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MarsTokens.uiJadeAccent,
                                )
                            }

                            val o2Values = (0..14).toList()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                o2Values.chunked(8).forEach { rowO2 ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        rowO2.forEach { pct ->
                                            val isCurrent = pct == state.oxygen
                                            val isPassed = pct < state.oxygen
                                            val isInGap = !o2Status.bonusClaimed && pct > state.oxygen && pct <= 8
                                            val isBonusNode = pct == 8
                                            val bg = when {
                                                isCurrent -> MarsTokens.OxygenEmerald
                                                isPassed -> MarsTokens.OxygenEmerald.copy(alpha = if (isDark) 0.34f else 0.24f)
                                                isInGap -> BurnishedGold.copy(alpha = if (isDark) 0.24f else 0.20f)
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                            val borderColor = when {
                                                isCurrent -> BurnishedGoldBright
                                                isBonusNode -> MarsTokens.TempCoral
                                                isInGap -> BurnishedGold.copy(alpha = 0.75f)
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = bg,
                                                border = BorderStroke(if (isCurrent || isBonusNode) 1.3.dp else 0.7.dp, borderColor),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(vertical = 5.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = "$pct%",
                                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                                        fontSize = 8.5.sp,
                                                        fontWeight = if (isCurrent || isBonusNode) FontWeight.Black else FontWeight.SemiBold,
                                                        color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    if (isBonusNode) {
                                                        MarsThermometerIcon(size = 10.dp)
                                                    }
                                                }
                                            }
                                        }
                                        if (rowO2.size < 8) {
                                            repeat(8 - rowO2.size) {
                                                Box(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            GlobalMilestoneRow(
                                thresholdLabel = "8%",
                                rewardLabel = if (fa) "+۱ گام دما (+۲°C + ۱ TR)" else "+1 Temp step (+2°C + 1 TR)",
                                reached = o2Status.bonusClaimed,
                                isNextTarget = !o2Status.bonusClaimed,
                                remainingText = if (fa) "${o2Status.stepsRemaining}٪ (${o2Status.stepsRemaining} فضای سبز) مانده" else "${o2Status.stepsRemaining}% (${o2Status.stepsRemaining} Greenery steps) left",
                                claimedText = if (fa) "دریافت شده ✓" else "Claimed ✓",
                                fa = fa,
                            ) {
                                MarsThermometerIcon(size = 14.dp)
                            }
                        }
                    }

                    // === 3. Oceans Reserve ===
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.1.dp, MarsTokens.OceanCerulean.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 18.dp)
                                    Text(
                                        text = if (fa) "اقیانوس‌ها (${state.oceansPlaced}/9)" else "Oceans (${state.oceansPlaced}/9)",
                                        fontFamily = MarsTokens.displayFont(fa),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = if (oceansRemaining == 0) {
                                        if (fa) "تکمیل ✓" else "MAX ✓"
                                    } else if (fa) "$oceansRemaining باقی‌مانده · همجواری +$oceanAdjBonus M€"
                                    else "$oceansRemaining remaining · +$oceanAdjBonus M€ adj",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MarsTokens.OceanCerulean,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (idx in 1..MarsRulesEngine.MAX_OCEANS) {
                                    val placed = idx <= state.oceansPlaced
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (placed) MarsTokens.OceanCerulean.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (placed) MarsTokens.OceanCerulean else MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 13.dp)
                                            Text(
                                                text = "$idx",
                                                fontFamily = MarsTokens.telemetryMonoFont(),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (placed) MarsTokens.OceanCerulean else MaterialTheme.colorScheme.onSurfaceVariant,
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
}

@Composable
private fun GlobalMilestoneRow(
    thresholdLabel: String,
    rewardLabel: String,
    reached: Boolean,
    isNextTarget: Boolean,
    remainingText: String,
    claimedText: String,
    fa: Boolean,
    icon: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = when {
            reached -> MarsTokens.uiJadeAccent.copy(alpha = 0.12f)
            isNextTarget -> BurnishedGold.copy(alpha = 0.14f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isNextTarget) 1.1.dp else 0.8.dp,
            color = when {
                reached -> MarsTokens.uiJadeAccent.copy(alpha = 0.65f)
                isNextTarget -> BurnishedGold
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            icon()
            Text(
                text = thresholdLabel,
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = rewardLabel,
                fontFamily = MarsTokens.bodyFont(fa),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (reached) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = MarsTokens.uiJadeAccent, modifier = Modifier.size(13.dp))
                    Text(
                        text = claimedText,
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MarsTokens.uiJadeAccent,
                    )
                }
            } else {
                Text(
                    text = remainingText,
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isNextTarget) MarsTokens.uiAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
