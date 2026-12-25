package com.example.games.risk.ui.screens

import com.example.core.theme.RiskPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.games.risk.ui.RiskStringBundle
import kotlin.random.Random

/**
 * Drill 1 — Continent Chokepoints Interactive Mini-Theater.
 * Player identifies & fortifies Venezuela and Brazil (South America's 2 external borders).
 */
@Composable
internal fun ChokepointMapDrill(
    isPersian: Boolean,
    strings: RiskStringBundle,
    resetNonce: Int,
    onMastered: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var fortifiedIds by remember(resetNonce) { mutableStateOf(emptySet<String>()) }
    var feedbackText by remember(resetNonce, isPersian) {
        mutableStateOf(
            if (isPersian) {
                "آمریکای جنوبی فقط ۲ راه ورودی از قاره‌های دیگر دارد. روی ۲ گلوگاه مرزی بزنید."
            } else {
                "South America only touches other continents at 2 gateways. Tap both border chokepoints."
            },
        )
    }

    val isComplete = "venezuela" in fortifiedIds && "brazil" in fortifiedIds
    LaunchedEffect(isComplete) {
        if (isComplete) onMastered()
    }

    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val threatColor = LacquerRed.copy(alpha = 0.65f)
    val routeColor = if (isComplete) ImperialJade.copy(alpha = 0.7f) else BurnishedGold.copy(alpha = 0.65f)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, if (isComplete) ImperialJade.copy(alpha = 0.6f) else outlineColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val w = maxWidth
                val h = maxHeight

                // Supply & Threat Lines
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val ven = Offset(size.width * 0.34f, size.height * 0.28f)
                    val bra = Offset(size.width * 0.70f, size.height * 0.44f)
                    val per = Offset(size.width * 0.28f, size.height * 0.62f)
                    val arg = Offset(size.width * 0.54f, size.height * 0.80f)
                    val northThreat = Offset(size.width * 0.14f, size.height * 0.08f)
                    val africaThreat = Offset(size.width * 0.93f, size.height * 0.32f)

                    val dashed = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    // External threat lanes
                    drawLine(threatColor, northThreat, ven, strokeWidth = 5f, pathEffect = dashed, cap = StrokeCap.Round)
                    drawLine(threatColor, africaThreat, bra, strokeWidth = 5f, pathEffect = dashed, cap = StrokeCap.Round)
                    // Internal continent borders
                    drawLine(routeColor, ven, bra, strokeWidth = 4f, cap = StrokeCap.Round)
                    drawLine(routeColor, ven, per, strokeWidth = 4f, cap = StrokeCap.Round)
                    drawLine(routeColor, bra, per, strokeWidth = 4f, cap = StrokeCap.Round)
                    drawLine(routeColor, bra, arg, strokeWidth = 4f, cap = StrokeCap.Round)
                    drawLine(routeColor, per, arg, strokeWidth = 4f, cap = StrokeCap.Round)
                }

                // External Threat Labels
                Text(
                    text = if (isPersian) "↑ آمریکای شمالی" else "↑ N. America",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LacquerRed,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 6.dp),
                )
                Text(
                    text = if (isPersian) "آفریقا →" else "Africa →",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LacquerRed,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 10.dp, top = 44.dp),
                )

                // Interactive Territory Nodes
                data class NodeSpec(val id: String, val labelEn: String, val labelFa: String, val xFrac: Float, val yFrac: Float, val isBorder: Boolean)
                val nodes = listOf(
                    NodeSpec("venezuela", "Venezuela", "ونزوئلا", 0.34f, 0.28f, true),
                    NodeSpec("brazil", "Brazil", "برزیل", 0.70f, 0.44f, true),
                    NodeSpec("peru", "Peru", "پرو", 0.28f, 0.62f, false),
                    NodeSpec("argentina", "Argentina", "آرژانتین", 0.54f, 0.80f, false),
                )

                nodes.forEach { node ->
                    val isFortified = node.id in fortifiedIds
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            isFortified -> ImperialJade
                            node.isBorder -> MaterialTheme.colorScheme.surface
                            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                        },
                        border = BorderStroke(
                            width = if (isFortified) 2.dp else 1.2.dp,
                            color = if (isFortified) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.7f),
                        ),
                        modifier = Modifier
                            .offset(
                                x = (w * node.xFrac - 54.dp).coerceIn(6.dp, (w - 114.dp).coerceAtLeast(6.dp)),
                                y = (h * node.yFrac - 24.dp).coerceIn(6.dp, (h - 54.dp).coerceAtLeast(6.dp)),
                            )
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                if (node.isBorder) {
                                    haptics.tilePlace()
                                    fortifiedIds = fortifiedIds + node.id
                                    val doneCount = listOf("venezuela", "brazil").count { it in fortifiedIds }
                                    feedbackText = if (doneCount == 2) {
                                        if (isPersian) {
                                            "عالی! ونزوئلا و برزیل کل آمریکای جنوبی (+۲ در هر نوبت) را قفل کردند."
                                        } else {
                                            "Locked! Venezuela & Brazil seal all of South America (+2 armies/turn)."
                                        }
                                    } else {
                                        if (isPersian) {
                                            "درست! گلوگاه اول تقویت شد — حالا گلوگاه مرزی دوم را انتخاب کنید."
                                        } else {
                                            "Smart! First gateway fortified — now tap the second external border."
                                        }
                                    }
                                } else {
                                    haptics.tradeRejected()
                                    feedbackText = if (isPersian) {
                                        "${node.labelFa} یک سرزمین داخلی و امن است! نیروهایتان را روی مرزهای متصل به قاره‌های دیگر بگذارید."
                                    } else {
                                        "${node.labelEn} is a safe interior tile! Fortify a border connected to an outside continent instead."
                                    }
                                }
                            }
                            .testTag("risk_drill1_node_${node.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (isFortified) Icons.Filled.Check else Icons.Filled.Shield,
                                contentDescription = null,
                                tint = if (isFortified) IvoryCardSurface else BurnishedGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (isPersian) node.labelFa else node.labelEn,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isFortified) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Tactical Feedback Pill
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isComplete) ImperialJade.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = feedbackText,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isComplete) ImperialJade else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(10.dp),
            )
        }

        // Continent Border-Efficiency Comparison Table
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val benchmarks = listOf(
                Triple(if (isPersian) "استرالیا" else "Australia", if (isPersian) "۱ مرز" else "1 border", "+${strings.digits(2)}"),
                Triple(if (isPersian) "آمریکای ج." else "S. America", if (isPersian) "۲ مرز" else "2 borders", "+${strings.digits(2)}"),
                Triple(if (isPersian) "آسیا" else "Asia", if (isPersian) "۵ مرز" else "5 borders", "+${strings.digits(7)}"),
            )
            benchmarks.forEachIndexed { idx, (name, borders, bonus) ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, if (idx < 2) ImperialJade.copy(alpha = 0.45f) else LacquerRed.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$borders • $bonus",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (idx < 2) ImperialJade else LacquerRed,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Drill 2 — Spearhead Reinforcement Drill.
 * Player allocates +5 reinforcements across 3 territories; mastering requires concentrating >= 5 on the Spearhead.
 */
@Composable
internal fun SpearheadReinforceDrill(
    isPersian: Boolean,
    strings: RiskStringBundle,
    resetNonce: Int,
    onMastered: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var rearArmies by remember(resetNonce) { mutableIntStateOf(1) }
    var flankArmies by remember(resetNonce) { mutableIntStateOf(1) }
    var spearheadArmies by remember(resetNonce) { mutableIntStateOf(1) }
    val poolRemaining = 5 - ((rearArmies - 1) + (flankArmies - 1) + (spearheadArmies - 1))

    val isConcentrated = spearheadArmies >= 5 && poolRemaining == 0
    LaunchedEffect(isConcentrated) {
        if (isConcentrated) onMastered()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Pool Header
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (poolRemaining == 0 && isConcentrated) ImperialJade.copy(alpha = 0.14f) else BurnishedGold.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, if (isConcentrated) ImperialJade else BurnishedGold.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isPersian) "نیروهای آماده اعزام" else "Reinforcements Available",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "+${strings.digits(poolRemaining)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (poolRemaining > 0) LacquerRed else ImperialJade,
                )
            }
        }

        // 3 Friendly Territories Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            @Composable
            fun TerritoryTile(
                title: String,
                role: String,
                count: Int,
                isPrimary: Boolean,
                testTagId: String,
                onPlus: () -> Unit,
                onMinus: () -> Unit,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isPrimary) LacquerRed.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(
                        width = if (isPrimary) 1.5.dp else 1.dp,
                        color = if (isPrimary) LacquerRed.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = role,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPrimary) LacquerRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = strings.digits(count),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = if (isPrimary && count >= 5) ImperialJade else MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onMinus,
                                enabled = count > 1,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Remove,
                                    contentDescription = if (isPersian) "کاهش" else "Decrease",
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = onPlus,
                                enabled = poolRemaining > 0,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag(testTagId),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (poolRemaining > 0) LacquerRed else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = if (isPersian) "افزایش" else "Increase",
                                            tint = if (poolRemaining > 0) IvoryCardSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TerritoryTile(
                title = if (isPersian) "انبار عقب" else "Rear Depot",
                role = if (isPersian) "امن" else "Safe",
                count = rearArmies,
                isPrimary = false,
                testTagId = "risk_drill2_plus_rear",
                onPlus = {
                    if (poolRemaining > 0) {
                        haptics.sliderTick()
                        rearArmies++
                    }
                },
                onMinus = {
                    if (rearArmies > 1) {
                        haptics.sliderTick()
                        rearArmies--
                    }
                },
            )
            TerritoryTile(
                title = if (isPersian) "جناح" else "Flank Post",
                role = if (isPersian) "فرعی" else "Secondary",
                count = flankArmies,
                isPrimary = false,
                testTagId = "risk_drill2_plus_flank",
                onPlus = {
                    if (poolRemaining > 0) {
                        haptics.sliderTick()
                        flankArmies++
                    }
                },
                onMinus = {
                    if (flankArmies > 1) {
                        haptics.sliderTick()
                        flankArmies--
                    }
                },
            )
            TerritoryTile(
                title = if (isPersian) "نوک حمله" else "Spearhead",
                role = if (isPersian) "مقابل دشمن (۳)" else "vs Enemy (3)",
                count = spearheadArmies,
                isPrimary = true,
                testTagId = "risk_drill2_plus_spearhead",
                onPlus = {
                    if (poolRemaining > 0) {
                        haptics.tilePlace()
                        spearheadArmies++
                    }
                },
                onMinus = {
                    if (spearheadArmies > 1) {
                        haptics.sliderTick()
                        spearheadArmies--
                    }
                },
            )
        }

        // Live Assessment Message
        val statusText = when {
            isConcentrated -> if (isPersian) {
                "آرایش عالی! نوک حمله با ${strings.digits(spearheadArmies)} نیرو برتری کامل ۳ تاس در برابر دشمن (۳) دارد."
            } else {
                "Decisive Spearhead! ${spearheadArmies} armies give full 3-die attack power against the 3-army defender."
            }
            poolRemaining == 0 -> if (isPersian) {
                "نیروها بیش از حد پخش شدند! از دکمه «−» روی عقب/جناح استفاده کنید و حداقل ۵ نیرو روی نوک حمله بگذارید."
            } else {
                "Spread too thin! Pull troops back with − and concentrate at least 5 armies on the Spearhead."
            }
            else -> if (isPersian) {
                "دکمه «+» را روی نوک حمله بزنید تا نیروهای تقویتی را متمرکز کنید."
            } else {
                "Tap + on the Spearhead to concentrate your +$poolRemaining remaining reinforcements."
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isConcentrated) ImperialJade.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isConcentrated) ImperialJade else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(10.dp),
            )
        }
    }
}

/**
 * Drill 3 — Live 3v2 Dice Combat & Auto-Blitz Lab.
 */
@Composable
internal fun DiceCombatLabDrill(
    isPersian: Boolean,
    strings: RiskStringBundle,
    resetNonce: Int,
    onMastered: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var attackerArmies by remember(resetNonce) { mutableIntStateOf(6) }
    var defenderArmies by remember(resetNonce) { mutableIntStateOf(3) }
    var selectedDice by remember(resetNonce) { mutableIntStateOf(3) }
    var lastAttackDice by remember(resetNonce) { mutableStateOf<List<Int>>(emptyList()) }
    var lastDefendDice by remember(resetNonce) { mutableStateOf<List<Int>>(emptyList()) }
    var lastSummary by remember(resetNonce, isPersian) {
        mutableStateOf(
            if (isPersian) {
                "تعداد تاس حمله را انتخاب کنید و تاس بریزید تا نبرد ۳ در برابر ۲ را تجربه کنید."
            } else {
                "Pick your attack dice count and roll to see highest-vs-highest pair combat live."
            },
        )
    }

    val maxAllowedDice = (attackerArmies - 1).coerceIn(0, 3)
    val effectiveDice = selectedDice.coerceAtMost(maxAllowedDice.coerceAtLeast(1))
    val conquered = defenderArmies == 0
    val stalled = attackerArmies <= 1 && defenderArmies > 0

    LaunchedEffect(conquered) {
        if (conquered) onMastered()
    }

    fun executeSingleVolley() {
        if (attackerArmies <= 1 || defenderArmies <= 0) return
        val atkCount = effectiveDice.coerceIn(1, (attackerArmies - 1).coerceAtMost(3))
        val defCount = defenderArmies.coerceAtMost(2)
        val atkRolls = List(atkCount) { Random.nextInt(1, 7) }.sortedDescending()
        val defRolls = List(defCount) { Random.nextInt(1, 7) }.sortedDescending()
        var atkLoss = 0
        var defLoss = 0
        var tieFavorDefender = false
        val pairs = minOf(atkRolls.size, defRolls.size)
        for (i in 0 until pairs) {
            if (atkRolls[i] > defRolls[i]) {
                defLoss++
            } else {
                atkLoss++
                if (atkRolls[i] == defRolls[i]) tieFavorDefender = true
            }
        }
        attackerArmies = (attackerArmies - atkLoss).coerceAtLeast(1)
        defenderArmies = (defenderArmies - defLoss).coerceAtLeast(0)
        lastAttackDice = atkRolls
        lastDefendDice = defRolls
        lastSummary = when {
            defenderArmies == 0 -> if (isPersian) {
                "پایگاه فتح شد! نیروهای شما وارد سرزمین دشمن شدند."
            } else {
                "Outpost Conquered! Your remaining force advances into the territory."
            }
            tieFavorDefender -> if (isPersian) {
                "تساوی تاس ← مدافع برنده شد! مهاجم −${strings.digits(atkLoss)} | مدافع −${strings.digits(defLoss)}"
            } else {
                "Tie rolled → Defender wins the tie! Attacker −$atkLoss | Defender −$defLoss"
            }
            else -> if (isPersian) {
                "نتیجه رگبار: مهاجم −${strings.digits(atkLoss)} | مدافع −${strings.digits(defLoss)}"
            } else {
                "Volley result: Attacker −$atkLoss | Defender −$defLoss"
            }
        }
    }

    fun executeAutoBlitz() {
        var guard = 0
        while (attackerArmies > 1 && defenderArmies > 0 && guard < 20) {
            executeSingleVolley()
            guard++
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Force Bars Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LacquerRed.copy(alpha = 0.12f),
                border = BorderStroke(1.2.dp, LacquerRed.copy(alpha = 0.55f)),
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (isPersian) "مهاجم (شما)" else "Attacker (You)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LacquerRed,
                    )
                    Text(
                        text = strings.digits(attackerArmies),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                        color = LacquerRed,
                    )
                    LinearProgressIndicator(
                        progress = { (attackerArmies / 6f).coerceIn(0f, 1f) },
                        color = LacquerRed,
                        trackColor = LacquerRed.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }
            }

            Text(
                text = strings.vsLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                color = BurnishedGold,
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (conquered) ImperialJade.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.2.dp, if (conquered) ImperialJade else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (isPersian) "مدافع دشمن" else "Enemy Defender",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (conquered) ImperialJade else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (conquered) "✓" else strings.digits(defenderArmies),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                        color = if (conquered) ImperialJade else MaterialTheme.colorScheme.onSurface,
                    )
                    LinearProgressIndicator(
                        progress = { (defenderArmies / 3f).coerceIn(0f, 1f) },
                        color = BurnishedGold,
                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }
            }
        }

        // Last Dice Pair Comparison Tray
        if (lastAttackDice.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val count = maxOf(lastAttackDice.size, lastDefendDice.size)
                    for (idx in 0 until count) {
                        val a = lastAttackDice.getOrNull(idx)
                        val d = lastDefendDice.getOrNull(idx)
                        val paired = a != null && d != null
                        val atkWon = paired && a > d
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (a != null) {
                                DieBadge(value = a, isAttacker = true, strings = strings)
                            }
                            if (paired) {
                                Text(
                                    text = when {
                                        atkWon -> if (isPersian) "برد" else "WIN"
                                        a == d -> if (isPersian) "تساوی" else "TIE"
                                        else -> if (isPersian) "باخت" else "LOSS"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (atkWon) ImperialJade else LacquerRed,
                                )
                            } else {
                                Text(
                                    text = "—",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (d != null) {
                                DieBadge(value = d, isAttacker = false, strings = strings)
                            }
                        }
                    }
                }
            }
        }

        // Attack Dice Picker + Roll & Blitz Controls
        if (!conquered && !stalled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(1, 2, 3).forEach { count ->
                    val enabled = count <= maxAllowedDice
                    val chosen = effectiveDice == count
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (chosen) LacquerRed else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (chosen) BurnishedGoldBright else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = enabled) {
                                haptics.cardTap()
                                selectedDice = count
                            }
                            .testTag("risk_drill3_dice_$count"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isPersian) "${strings.digits(count)} تاس" else "$count ${if (count == 1) "Die" else "Dice"}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    chosen -> IvoryCardSurface
                                    enabled -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                },
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        haptics.diceRoll()
                        executeSingleVolley()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .testTag("risk_drill3_roll_btn"),
                ) {
                    Icon(Icons.Filled.Casino, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isPersian) "ریختن تاس" else "Roll Volley",
                        fontWeight = FontWeight.Bold,
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptics.diceRoll()
                        executeAutoBlitz()
                    },
                    border = BorderStroke(1.2.dp, BurnishedGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("risk_drill3_blitz_btn"),
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isPersian) "حمله سریع" else "Auto-Blitz",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else if (stalled) {
            OutlinedButton(
                onClick = {
                    haptics.cardTap()
                    attackerArmies = 6
                    defenderArmies = 3
                    lastAttackDice = emptyList()
                    lastDefendDice = emptyList()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(if (isPersian) "نیرو کم آوردید — شروع مجدد با ۶ نیرو" else "Out of Attackers — Refill 6 Armies & Retry")
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (conquered) ImperialJade.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = lastSummary,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (conquered) ImperialJade else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(10.dp),
            )
        }
    }
}

@Composable
private fun DieBadge(value: Int, isAttacker: Boolean, strings: RiskStringBundle) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isAttacker) LacquerRed else IvoryCardSurface,
        border = BorderStroke(1.2.dp, if (isAttacker) BurnishedGoldBright else MaterialTheme.colorScheme.outline),
        modifier = Modifier.size(36.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = strings.digits(value),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = if (isAttacker) IvoryCardSurface else RiskPalette.Sepia_FF1F1A17,
            )
        }
    }
}

/**
 * Drill 4 — Escalating War Cards & +2 Owned-Territory Bonus Drill.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WarCardsEscalationDrill(
    isPersian: Boolean,
    strings: RiskStringBundle,
    resetNonce: Int,
    onMastered: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    data class DrillCard(val id: String, val territoryEn: String, val territoryFa: String, val typeEn: String, val typeFa: String, val owned: Boolean)
    val cards = remember {
        listOf(
            DrillCard("bra", "Brazil", "برزیل", "Infantry", "پیاده‌نظام", owned = true),
            DrillCard("egy", "Egypt", "مصر", "Cavalry", "سواره‌نظام", owned = false),
            DrillCard("jpn", "Japan", "ژاپن", "Artillery", "توپخانه", owned = false),
            DrillCard("wld", "Wild Card", "کارت جوکر", "Any Symbol", "هر نماد", owned = false),
        )
    }
    var selectedIds by remember(resetNonce) { mutableStateOf(emptySet<String>()) }
    var tradeStepIndex by remember(resetNonce) { mutableIntStateOf(0) }
    var tradedResultText by remember(resetNonce) { mutableStateOf<String?>(null) }

    val escalationLadder = listOf(4, 6, 8, 10, 12, 15, 20)
    val currentBonus = escalationLadder[tradeStepIndex.coerceAtMost(escalationLadder.lastIndex)]
    val canTrade = selectedIds.size == 3 && tradedResultText == null

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Escalating Ladder Ribbon
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            escalationLadder.forEachIndexed { idx, bonus ->
                val isCurrent = idx == tradeStepIndex
                val isPast = idx < tradeStepIndex
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                        isCurrent -> LacquerRed
                        isPast -> ImperialJade.copy(alpha = 0.2f)
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) BurnishedGoldBright else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Text(
                        text = "+${strings.digits(bonus)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = when {
                            isCurrent -> IvoryCardSurface
                            isPast -> ImperialJade
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
            }
        }

        // 4 Interactive War Cards (2x2 Grid)
        cards.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { card ->
                    val selected = card.id in selectedIds
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            selected -> LacquerRed.copy(alpha = 0.14f)
                            card.owned -> BurnishedGold.copy(alpha = 0.10f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = when {
                                selected -> LacquerRed
                                card.owned -> BurnishedGold
                                else -> MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = tradedResultText == null) {
                                haptics.cardTap()
                                selectedIds = if (selected) {
                                    selectedIds - card.id
                                } else if (selectedIds.size < 3) {
                                    selectedIds + card.id
                                } else {
                                    selectedIds
                                }
                            }
                            .testTag("risk_drill4_card_${card.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isPersian) card.territoryFa else card.territoryEn,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = LacquerRed, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = if (isPersian) card.typeFa else card.typeEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (card.owned) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ImperialJade.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = if (isPersian) "سرزمین خودی (+۲)" else "OWNED (+2)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                        ),
                                        color = ImperialJade,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Trade Action Button
        Button(
            onClick = {
                if (canTrade) {
                    val hasOwnedMatch = "bra" in selectedIds
                    val totalGain = currentBonus + if (hasOwnedMatch) 2 else 0
                    haptics.tradeAccepted()
                    tradeStepIndex = (tradeStepIndex + 1).coerceAtMost(escalationLadder.lastIndex)
                    tradedResultText = if (hasOwnedMatch) {
                        if (isPersian) {
                            "ست مبادله شد! +${strings.digits(currentBonus)} پاداش ست به‌علاوه +۲ نیروی ویژه روی برزیل = +${strings.digits(totalGain)} نیرو!"
                        } else {
                            "Set Traded! +$currentBonus set bonus plus +2 Owned Territory bonus on Brazil = +$totalGain armies!"
                        }
                    } else {
                        if (isPersian) {
                            "ست معتبر مبادله شد (+${strings.digits(currentBonus)} نیرو)! نکته: اگر کارت برزیل را در ست می‌گذاشتید +۲ نیروی اضافی هم می‌گرفتید."
                        } else {
                            "Valid set traded (+$currentBonus armies)! Tip: including Brazil would have added +2 extra armies right onto Brazil."
                        }
                    }
                    onMastered()
                }
            },
            enabled = canTrade,
            colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("risk_drill4_trade_btn"),
        ) {
            Icon(Icons.Filled.Style, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isPersian) {
                    "مبادله ست (${strings.digits(selectedIds.size)}/۳)"
                } else {
                    "Trade War Set (${selectedIds.size}/3 Selected)"
                },
                fontWeight = FontWeight.ExtraBold,
                color = IvoryCardSurface,
            )
        }

        if (tradedResultText != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ImperialJade.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = tradedResultText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ImperialJade,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}

/**
 * Drill 5 — Contiguous Fortify Supply Chain & Victory Modes Comparison.
 */
@Composable
internal fun ContiguousFortifyAndVictoryDrill(
    isPersian: Boolean,
    strings: RiskStringBundle,
    resetNonce: Int,
    onMastered: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var fortified by remember(resetNonce) { mutableStateOf(false) }
    var selectedOrigin by remember(resetNonce) { mutableStateOf(false) }
    var selectedVictoryTab by remember(resetNonce) { mutableIntStateOf(0) }

    val rearCount = if (fortified) 1 else 5
    val frontCount = if (fortified) 5 else 1

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 4-Node Contiguous Supply Chain
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, if (fortified) ImperialJade.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    @Composable
                    fun ChainNode(label: String, armies: Int, highlight: Boolean, testTagId: String?, onClick: (() -> Unit)?) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (highlight) ImperialJade.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (highlight) 1.8.dp else 1.dp,
                                color = if (highlight) ImperialJade else BurnishedGold.copy(alpha = 0.6f),
                            ),
                            modifier = Modifier
                                .then(if (testTagId != null) Modifier.testTag(testTagId) else Modifier)
                                .clip(RoundedCornerShape(12.dp))
                                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = strings.digits(armies),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = if (highlight) ImperialJade else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    ChainNode(
                        label = if (isPersian) "عقب" else "Rear",
                        armies = rearCount,
                        highlight = selectedOrigin && !fortified,
                        testTagId = "risk_drill5_rear",
                        onClick = if (!fortified) {
                            {
                                haptics.cardTap()
                                selectedOrigin = true
                            }
                        } else null,
                    )
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(16.dp))
                    ChainNode(label = if (isPersian) "داخلی" else "Mid", armies = 1, highlight = fortified, testTagId = null, onClick = null)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(16.dp))
                    ChainNode(label = if (isPersian) "ریل" else "Hub", armies = 1, highlight = fortified, testTagId = null, onClick = null)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(16.dp))
                    ChainNode(
                        label = if (isPersian) "مرز" else "Front",
                        armies = frontCount,
                        highlight = fortified,
                        testTagId = "risk_drill5_front",
                        onClick = if (!fortified) {
                            {
                                haptics.tilePlace()
                                fortified = true
                                onMastered()
                            }
                        } else null,
                    )
                }

                Button(
                    onClick = {
                        haptics.tilePlace()
                        fortified = true
                        onMastered()
                    },
                    enabled = !fortified,
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("risk_drill5_fortify_btn"),
                ) {
                    Icon(
                        imageVector = if (fortified) Icons.Filled.Check else Icons.Filled.Shield,
                        contentDescription = null,
                        tint = IvoryCardSurface,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (fortified) {
                            if (isPersian) "۴ نیرو منتقل شد (۱ نگهبان در عقب باقی ماند)" else "4 Armies Fortified (1 Rear Guard Kept)"
                        } else {
                            if (isPersian) "انتقال ۴ نیرو در طول زنجیره به مرز" else "March 4 Armies Through Connected Chain"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Victory Modes Quick Reference Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val modeTabs = listOf(
                Pair(Icons.Filled.EmojiEvents, if (isPersian) "سلطه جهانی" else "Domination"),
                Pair(Icons.Filled.Visibility, if (isPersian) "مأموریت مخفی" else "Missions"),
                Pair(Icons.Filled.GpsFixed, if (isPersian) "اتاق فرمان" else "Command"),
            )
            modeTabs.forEachIndexed { idx, (icon, label) ->
                val chosen = idx == selectedVictoryTab
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (chosen) LacquerRed else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, if (chosen) BurnishedGoldBright else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            haptics.cardTap()
                            selectedVictoryTab = idx
                        }
                        .testTag("risk_drill5_mode_tab_$idx"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (chosen) IvoryCardSurface else BurnishedGold,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (chosen) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        val modeExplanation = when (selectedVictoryTab) {
            0 -> if (isPersian) {
                "سلطه جهانی (کلاسیک): تمام ۴۲ سرزمین را فتح کنید تا فاتح مطلق نقشه شوید. صبر، کنترل قاره و زمان‌بندی ست‌های کارت کلید پیروزی است."
            } else {
                "World Domination (Classic): Conquer all 42 territories to rule the globe. Patient continent economy and timed War Card cash-ins win long campaigns."
            }
            1 -> if (isPersian) {
                "مأموریت‌های مخفی: هر فرمانده یک پرونده محرمانه دارد (مثلاً فتح دو قاره مشخص یا ۲۴ سرزمین). حریفان را بخوانید و بی‌سر و صدا به هدف برسید!"
            } else {
                "Secret Missions: Each commander draws a private dossier (e.g., capture two specific continents or 24 territories). Mask your intent and strike fast!"
            }
            else -> if (isPersian) {
                "اتاق فرمان (نسخه بازنگری‌شده): پایتخت‌ها و اهداف تاکتیکی کلیدی، بازی را سریع‌تر، متوازن‌تر و پرهیجان‌تر می‌کنند."
            } else {
                "Revised Command Room: Capitals and high-value tactical objectives create faster, sharper mid-game showdowns with clear strategic targets."
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = modeExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(10.dp),
            )
        }
    }
}
