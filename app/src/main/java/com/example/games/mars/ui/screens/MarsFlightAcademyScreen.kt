package com.example.games.mars.ui.screens

import com.example.core.theme.MarsPalette
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.games.mars.data.MarsCardRequirement
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.data.MarsVpFormula
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsTag
import com.example.games.mars.ui.components.CopperOceanTracker
import com.example.games.mars.ui.components.CopperOxygenTracker
import com.example.games.mars.ui.components.CopperTemperatureTracker
import com.example.games.mars.ui.components.MarsProjectCardTile
import com.example.games.mars.ui.components.MarsTrGlobeIcon
import com.example.games.mars.ui.theme.MarsTokens

/**
 * 5-Stage Interactive Visual Martian Flight Academy Tutorial (EN/FA bilingual).
 * Unified with the GuildHall Light/Dark theme to match Risk & Chinatown tutorials.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarsInteractiveTutorialScreen(
    onComplete: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val isFa = appStrings.isPersian
    val haptics = rememberBoardHaptics()
    var step by remember { mutableIntStateOf(0) }
    BackHandler { onBack() }

    val stageLabels = remember(isFa) {
        if (isFa) {
            listOf("۱. شاخص‌ها و TR", "۲. منابع و تولید", "۳. کالبد کارت", "۴. نقشه و اقیانوس", "۵. چرخه نسل")
        } else {
            listOf("1. Tracks & TR", "2. Resources", "3. Card Anatomy", "4. Map Rebates", "5. Turn Loop")
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isFa) "آکادمی زمینی‌سازی مریخ" else "Martian Flight Academy",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isFa) "مرحله ${step + 1} از ۵ — تعاملی و بصری" else "Briefing ${step + 1} of 5 · Interactive Visual Guide",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("mars_tutorial_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = appStrings.backLabel)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        TabletopAtmosphereBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("mars_tutorial_screen"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Stage Selector Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    stageLabels.forEachIndexed { idx, label ->
                        val active = idx == step
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                step = idx
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (active) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            ),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (active) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                // Interactive Stage Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.4.dp, BurnishedGold.copy(alpha = 0.72f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (step) {
                            0 -> TutorialGlobalTracksInteractive(isFa = isFa)
                            1 -> TutorialResourcesInteractive(isFa = isFa)
                            2 -> TutorialCardAnatomyVisual(isFa = isFa)
                            3 -> TutorialOceanRebateInteractive(isFa = isFa)
                            else -> TutorialTurnLoopSummary(isFa = isFa)
                        }
                    }
                }

                // Bottom Navigation Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                step--
                            },
                            border = BorderStroke(1.2.dp, BurnishedGold),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp),
                        ) {
                            Text(
                                text = if (isFa) "قبلی" else "Previous",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.cardTap()
                            if (step < stageLabels.lastIndex) step++ else onComplete()
                        },
                        accentStart = if (step == stageLabels.lastIndex) ImperialJade else MarsPalette.Crimson_FFC22723,
                        accentEnd = if (step == stageLabels.lastIndex) MarsPalette.Teal_FF104936 else MarsPalette.Crimson_FF7D1111,
                        bevelBottomColor = if (step == stageLabels.lastIndex) MarsPalette.Teal_FF07281D else MarsPalette.Mahogany_FF4E0A0A,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .weight(1.35f)
                            .heightIn(min = 50.dp)
                            .testTag("mars_tutorial_next_btn"),
                    ) {
                        if (step == stageLabels.lastIndex) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = if (step == stageLabels.lastIndex) {
                                if (isFa) "ورود به ماموریت" else "Complete Academy"
                            } else {
                                if (isFa) "مرحله بعد" else "Next Briefing"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (step < stageLabels.lastIndex) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialGlobalTracksInteractive(isFa: Boolean) {
    val haptics = rememberBoardHaptics()
    var temp by remember { mutableIntStateOf(-30) }
    var oxygen by remember { mutableIntStateOf(0) }
    var oceans by remember { mutableIntStateOf(0) }
    var tr by remember { mutableIntStateOf(20) }

    Text(
        text = if (isFa) "سه شاخص جهانی و رتبه زمینی‌سازی (TR)" else "Max 3 Global Parameters to Win",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = if (isFa) {
            "دکمه‌های زیر را امتحان کنید! هر بار که دما، اکسیژن یا اقیانوس را بالا ببرید، رتبه TR شما ۱ واحد افزایش می‌یابد. TR هم درآمد M€ هر نسل و هم امتیاز نهایی شماست."
        } else {
            "Tap the terraform buttons below! Every step raises your Terraform Rating (TR) by +1 — boosting both your annual M€ income and your final Victory Points."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        CopperTemperatureTracker(temp, ((temp + 30) / 38f).coerceIn(0f, 1f), temp >= 8, Modifier.weight(1.05f))
        CopperOxygenTracker(oxygen, (oxygen / 14f).coerceIn(0f, 1f), oxygen >= 14, Modifier.weight(1f))
        CopperOceanTracker(oceans, oceans >= 9, Modifier.weight(1.05f))
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, BurnishedGold),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                MarsTrGlobeIcon(size = 22.dp)
                Text(
                    text = if (isFa) "رتبه زمینی‌سازی شما (درآمد + امتیاز)" else "Your Terraform Rating (Income + VP)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "TR $tr",
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MarsTokens.uiAccentGold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = {
                if (temp < 8) {
                    haptics.cardTap()
                    temp += 2
                    tr++
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.TempCoral, contentColor = Color.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
        ) { Text("+2°C", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1, softWrap = false) }

        Button(
            onClick = {
                if (oxygen < 14) {
                    haptics.cardTap()
                    oxygen++
                    tr++
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ImperialJade, contentColor = Color.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
        ) { Text("+1% O₂", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1, softWrap = false) }

        Button(
            onClick = {
                if (oceans < 9) {
                    haptics.cardTap()
                    oceans++
                    tr++
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.OceanCerulean, contentColor = Color.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = if (isFa) "+۱ اقیانوس" else "+1 Ocean",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun TutorialResourcesInteractive(isFa: Boolean) {
    val haptics = rememberBoardHaptics()
    var plants by remember { mutableIntStateOf(9) }
    var heat by remember { mutableIntStateOf(10) }
    var convertedMsg by remember { mutableStateOf<String?>(null) }

    Text(
        text = if (isFa) "ذخیره در برابر تولید (+Prod) و تبدیل فوری" else "Stockpile vs Production & Quick Converts",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = if (isFa) {
            "در نوار منابع، عدد بالا ذخیره فعلی و جعبه قهوه‌ای پایین (+تولید) درآمد هر نسل است. هرگاه ۸ گیاه یا ۸ گرما داشته باشید، مستقیم روی همان خانه بزنید تا تبدیل شود!"
        } else {
            "On the resource bar, the top number is what you hold right now, and the brown +Prod badge below is what you gain each Generation. Try tapping the glowing converters below!"
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = {
                if (plants >= 8) {
                    haptics.milestoneConfirm()
                    plants -= 8
                    convertedMsg = if (isFa) "۸ گیاه تبدیل شد ← ۱ فضای سبز + ۱٪ اکسیژن + ۱ TR!" else "8 Plants spent → Placed Greenery (+1% O₂ & +1 TR)!"
                }
            },
            shape = RoundedCornerShape(14.dp),
            color = if (plants >= 8) MarsTokens.ResPlants.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.5.dp, if (plants >= 8) MarsTokens.ResPlants else MaterialTheme.colorScheme.outline),
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Default.Park, contentDescription = null, tint = MarsTokens.ResPlants, modifier = Modifier.size(22.dp))
                Text(if (isFa) "$plants گیاه" else "$plants Plants", fontFamily = MarsTokens.telemetryMonoFont(), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = if (plants >= 8) {
                        if (isFa) "لمس: ۸ ← فضای سبز" else "TAP: 8 → Greenery"
                    } else {
                        if (isFa) "نیاز به ۸ گیاه" else "Need 8 Plants"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MarsTokens.ResPlants,
                )
            }
        }

        Surface(
            onClick = {
                if (heat >= 8) {
                    haptics.milestoneConfirm()
                    heat -= 8
                    convertedMsg = if (isFa) "۸ گرما تبدیل شد ← +۲°C دما و +۱ TR!" else "8 Heat spent → Raised Temperature +2°C (+1 TR)!"
                }
            },
            shape = RoundedCornerShape(14.dp),
            color = if (heat >= 8) MarsTokens.ResHeat.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.5.dp, if (heat >= 8) MarsTokens.ResHeat else MaterialTheme.colorScheme.outline),
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = MarsTokens.ResHeat, modifier = Modifier.size(22.dp))
                Text(if (isFa) "$heat گرما" else "$heat Heat", fontFamily = MarsTokens.telemetryMonoFont(), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = if (heat >= 8) {
                        if (isFa) "لمس: ۸ ← ۲°C+" else "TAP: 8 → +2°C"
                    } else {
                        if (isFa) "نیاز به ۸ گرما" else "Need 8 Heat"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MarsTokens.ResHeat,
                )
            }
        }
    }

    convertedMsg?.let { msg ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ImperialJade.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, ImperialJade),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(msg, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MarsTokens.uiJadeAccent, modifier = Modifier.padding(10.dp))
        }
    }
}

@Composable
private fun TutorialCardAnatomyVisual(isFa: Boolean) {
    val sampleCard = remember {
        MarsCardSpec(
            id = "sample_trees",
            number = 60,
            nameEn = "Trees",
            nameFa = "درختان",
            cost = 13,
            category = MarsCardCategory.AUTOMATED_GREEN,
            tags = listOf(MarsTag.PLANT),
            requirement = MarsCardRequirement(minTemp = -4),
            vpFormula = MarsVpFormula.Fixed(1),
            summaryEn = "Increase Plant production 3 steps. Gain 1 Plant.",
            summaryFa = "تولید گیاه را ۳ پله بالا ببرید و ۱ گیاه بگیرید.",
        )
    }

    Text(
        text = if (isFa) "کالبدشکافی کارت پروژه" else "Reading Any Project Card in 3 Seconds",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = MaterialTheme.colorScheme.onSurface,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MarsProjectCardTile(
            card = sampleCard,
            effectiveCost = 13,
            canPlay = true,
            reasonLabel = "",
            isSelected = false,
            isPersian = isFa,
            onClick = {},
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnatomyLegendBullet(MarsTokens.ResMc, if (isFa) "سکه طلایی: هزینه به M€ (سبز یعنی تخفیف‌خورده)" else "Gold Coin: M€ cost (turns green with discounts)")
            AnatomyLegendBullet(MarsTokens.CardActiveBlue, if (isFa) "رنگ نوار بالا: آبی=دائم/فعال، سبز=موتور تولید، قرمز=رویداد" else "Header Color: Blue=Active, Green=Engine, Red=Event")
            AnatomyLegendBullet(MarsTokens.ResSteel, if (isFa) "نشان‌ها: ساختمان با فولاد (۲M€) و فضا با تیتانیوم (۳M€) پرداخت می‌شوند" else "Tags: Building accepts Steel (2M€); Space accepts Ti (3M€)")
            AnatomyLegendBullet(BurnishedGold, if (isFa) "شرط و امتیاز: پیش‌نیاز دما/اکسیژن + مدال VP پایان بازی" else "Gate & Medal: Global requirement + endgame VP")
        }
    }
}

@Composable
private fun AnatomyLegendBullet(color: Color, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun TutorialOceanRebateInteractive(isFa: Boolean) {
    val haptics = rememberBoardHaptics()
    var placedNextToOcean by remember { mutableStateOf(false) }

    Text(
        text = if (isFa) "نقشه ۶۱خانه‌ای و پاداش ۲ M€ همسایگی اقیانوس" else "Tharsis Map Placement & +2 M€ Ocean Rebates",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = if (isFa) {
            "هر کاشی که کنار اقیانوس بسازید فوراً ۲ M€ به شما برمی‌گرداند! روی خانه ساحلی زیر بزنید تا پاداش ترکیبی را ببینید:"
        } else {
            "Placing ANY tile adjacent to an Ocean rebates +2 M€ per touching Ocean AND claims the hex's printed resource bonus. Tap the coastal hex below:"
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MarsTokens.OceanCerulean.copy(alpha = if (LocalIsDarkTheme.current) 0.28f else 0.16f),
            border = BorderStroke(1.4.dp, MarsTokens.OceanCerulean),
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Default.WaterDrop, contentDescription = null, tint = MarsTokens.OceanCerulean, modifier = Modifier.size(24.dp))
                Text(if (isFa) "اقیانوس" else "Ocean Tile", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Surface(
            onClick = {
                haptics.milestoneConfirm()
                placedNextToOcean = true
            },
            shape = RoundedCornerShape(14.dp),
            color = if (placedNextToOcean) ImperialJade.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(2.dp, if (placedNextToOcean) ImperialJade else BurnishedGold),
            modifier = Modifier.weight(1.3f),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = if (placedNextToOcean) Icons.Default.Check else Icons.Default.Park,
                    contentDescription = null,
                    tint = if (placedNextToOcean) MarsTokens.uiJadeAccent else MarsTokens.uiAccentGold,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = if (placedNextToOcean) {
                        if (isFa) "ساخته شد! +۲ M€ و +۲ گیاه" else "Placed! +2 M€ & +2 Plants"
                    } else {
                        if (isFa) "لمس کنید (پاداش ۲ گیاه)" else "Tap Coastal Hex (+2 Plants)"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun TutorialTurnLoopSummary(isFa: Boolean) {
    Text(
        text = if (isFa) "ریتم هر نسل و شرط پیروزی" else "The 4-Step Generation Loop",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = MaterialTheme.colorScheme.onSurface,
    )

    val steps = if (isFa) {
        listOf(
            "۱. پژوهش" to "از نسل ۲، چهار کارت درفت می‌شوند و کارت‌های دلخواه را با ۳ M€ می‌خرید.",
            "۲. فاز اقدام" to "در هر نوبت ۱ یا ۲ اقدام انجام دهید (کارت، پروژه استاندارد، تبدیل گیاه/گرما، افتخار) یا از نسل عبور کنید.",
            "۳. تولید منابع" to "پس از عبور همه، انرژی اضافه به گرما تبدیل می‌شود و تولیدات + TR دریافت می‌شوند.",
            "۴. پایان و امتیاز" to "با تکمیل دما، اکسیژن و ۹ اقیانوس بازی تمام می‌شود (یا پایان نسل ۱۴ در تک‌نفره).",
        )
    } else {
        listOf(
            "1. Research Phase" to "From Gen 2+, draft 4 cards and buy any you want to keep for 3 M€ each.",
            "2. Action Phase" to "Take 1–2 actions per turn (play cards, Standard Projects, convert 8 Plants/Heat, claim Milestones) or Pass Gen.",
            "3. Production Phase" to "Once all pass, leftover Energy becomes Heat and everyone collects Production (M€ = TR + M€ Prod).",
            "4. Victory Scoring" to "When Temp, O₂, and 9 Oceans are maxed (or Gen 14 ends in Solo), tally TR + Milestones + Awards + Tiles + Card VP!",
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        steps.forEach { (title, body) ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.primary)
                    Text(body, style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
