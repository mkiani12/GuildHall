package com.example.games.deadofwinter.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab

private data class TutorialChoice(
    val en: String,
    val fa: String,
    val correct: Boolean,
    val feedbackEn: String,
    val feedbackFa: String,
)

private data class TutorialStep(
    val titleEn: String,
    val titleFa: String,
    val bodyEn: String,
    val bodyFa: String,
    val hintEn: String,
    val hintFa: String,
    val choices: List<TutorialChoice>,
    val icon: String,
)

@Composable
fun DowTutorialScreen(
    strings: DowStrings,
    onFinishTutorial: () -> Unit,
    onBack: () -> Unit,
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    var selectedChoice by remember { mutableIntStateOf(-1) }
    var showArchive by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    val steps = tutorialSteps(strings)
    val step = steps[stepIndex.coerceIn(0, steps.lastIndex)]
    val answered = selectedChoice >= 0
    val correct = answered && step.choices[selectedChoice].correct

    CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF10161A), DowTokens.Ink, Color(0xFF221E18)))),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(16.dp))
                        Text(strings.back, color = DowTokens.ParchmentLight, fontSize = 9.sp)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            strings.title.uppercase(),
                            color = DowTokens.ParchmentLight,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            letterSpacing = 1.6.sp,
                        )
                        Text(
                            strings.t("Interactive survival lesson", "درس تعاملی بقا"),
                            color = DowTokens.Parchment.copy(alpha = 0.62f),
                            fontSize = 9.sp,
                        )
                    }
                    TextButton(onClick = { showArchive = true }) {
                        Icon(Icons.Outlined.MenuBook, null, tint = DowTokens.Gold, modifier = Modifier.size(16.dp))
                        Text(strings.storyArchive, color = DowTokens.Gold, fontSize = 9.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    steps.indices.forEach { index ->
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    when {
                                        index < stepIndex -> DowTokens.Moss
                                        index == stepIndex -> DowTokens.Crimson
                                        else -> DowTokens.Parchment.copy(alpha = 0.15f)
                                    },
                                ),
                        )
                    }
                }

                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${strings.digit(stepIndex + 1)} / ${strings.digit(steps.size)}",
                            color = DowTokens.Gold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp,
                        )
                        Text(
                            if (strings.isPersian) step.titleFa else step.titleEn,
                            color = DowTokens.ParchmentLight,
                            fontWeight = FontWeight.Black,
                            fontSize = 25.sp,
                        )
                        Text(
                            if (strings.isPersian) step.bodyFa else step.bodyEn,
                            color = DowTokens.Parchment.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            lineHeight = 18.sp,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(DowTokens.Hazard.copy(alpha = 0.12f))
                                .border(1.dp, DowTokens.Hazard.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(Icons.Outlined.Warning, null, tint = DowTokens.Hazard, modifier = Modifier.size(15.dp))
                            Text(
                                if (strings.isPersian) step.hintFa else step.hintEn,
                                color = DowTokens.Parchment.copy(alpha = 0.72f),
                                fontSize = 9.sp,
                                lineHeight = 14.sp,
                            )
                        }
                        Text(
                            strings.t("Choose the best answer", "بهترین پاسخ را انتخاب کنید"),
                            color = DowTokens.Gold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        )
                        step.choices.forEachIndexed { index, choice ->
                            val chosen = selectedChoice == index
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        when {
                                            chosen && choice.correct -> DowTokens.Green.copy(alpha = 0.22f)
                                            chosen -> DowTokens.Oxblood.copy(alpha = 0.22f)
                                            else -> DowTokens.Parchment.copy(alpha = 0.07f)
                                        },
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            chosen && choice.correct -> DowTokens.Green
                                            chosen -> DowTokens.Oxblood
                                            else -> DowTokens.Parchment.copy(alpha = 0.14f)
                                        },
                                        RoundedCornerShape(9.dp),
                                    )
                                    .clickable {
                                        selectedChoice = index
                                    }
                                    .padding(9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                chosen && choice.correct -> DowTokens.Green
                                                chosen -> DowTokens.Oxblood
                                                else -> DowTokens.Ink.copy(alpha = 0.5f)
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (chosen) {
                                        Icon(Icons.Outlined.CheckCircle, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(13.dp))
                                    } else {
                                        Text((index + 1).toString(), color = DowTokens.Parchment.copy(alpha = 0.6f), fontSize = 8.sp)
                                    }
                                }
                                Text(
                                    if (strings.isPersian) choice.fa else choice.en,
                                    color = DowTokens.ParchmentLight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        if (answered) {
                            Text(
                                if (strings.isPersian) step.choices[selectedChoice].feedbackFa else step.choices[selectedChoice].feedbackEn,
                                color = if (correct) DowTokens.Green else DowTokens.Oxblood,
                                fontSize = 10.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DowTokens.Parchment.copy(alpha = 0.96f))
                            .border(2.dp, DowTokens.Ink.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TutorialIllustration(step.icon, strings)
                        Text(
                            strings.t("Field note", "یادداشت میدانی"),
                            color = DowTokens.Oxblood,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp,
                        )
                        Text(
                            when (step.icon) {
                                "COLONY" -> strings.t(
                                    "Morale is the colony's life. Food and waste can be fixed; morale zero ends the story immediately.",
                                    "روحیه جان کلنی است. غذا و زباله قابل جبران‌اند؛ روحیه صفر داستان را فوراً تمام می‌کند.",
                                )
                                "DICE" -> strings.t(
                                    "You roll 1 die plus 1 per living survivor. A die is a resource, not a promise.",
                                    "شما ۱ تاس به‌علاوه ۱ تاس برای هر بازمانده زنده می‌ریزید. تاس یک منبع است، نه یک وعده.",
                                )
                                "MOVE" -> strings.t(
                                    "Fuel cards are the difference between a safe walk and a bite that spreads.",
                                    "کارت سوخت تفاوت بین یک قدم امن و گازی است که سرایت می‌کند.",
                                )
                                "SEARCH" -> strings.t(
                                    "Make noise for extra draws, but the noise comes back as zombies in the colony phase.",
                                    "برای کشیدن کارت بیشتر سر و صدا کنید، اما سر و صدا در مرحله کلنی به شکل زامبی برمی‌گردد.",
                                )
                                "ATTACK" -> strings.t(
                                    "Attack value is a threshold, not a bonus. A 2+ survivor needs a 2 or higher die.",
                                    "مقدار حمله یک آستانه است، نه پاداش. بازمانده ۲+ به تاس ۲ یا بالاتر نیاز دارد.",
                                )
                                "CRISIS" -> strings.t(
                                    "Every matching card is +1; every wrong card is -1. The colony needs one point per non-exiled player.",
                                    "هر کارت هم‌نماد +۱ است؛ هر کارت نادرست -۱. کلنی برای هر بازیکن غیرتبعیدی به یک امتیاز نیاز دارد.",
                                )
                                "CROSSROADS" -> strings.t(
                                    "A betrayer's best weapon is a helpful-looking action at the worst possible moment. Watch patterns, not promises.",
                                    "بهترین سلاح خیانتکار یک اقدام ظاهراً کمک‌کننده در بدترین لحظه است. الگوها را ببینید، نه وعده‌ها را.",
                                )
                                else -> strings.t(
                                    "The colony phase is predictable: food, waste, crisis, zombies, objective. Plan two steps ahead.",
                                    "مرحله کلنی قابل پیش‌بینی است: غذا، زباله، بحران، زامبی، هدف. دو قدم جلوتر را برنامه‌ریزی کنید.",
                                )
                            },
                            color = DowTokens.Ink.copy(alpha = 0.78f),
                            fontSize = 9.sp,
                            lineHeight = 14.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            strings.t("YOUR JOURNEY", "سفر شما"),
                            color = DowTokens.Oxblood,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp,
                            letterSpacing = 0.8.sp,
                        )
                        steps.forEachIndexed { index, journeyStep ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        if (index == stepIndex) DowTokens.Crimson.copy(alpha = 0.12f)
                                        else Color.Transparent,
                                    )
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                index < stepIndex -> DowTokens.Moss
                                                index == stepIndex -> DowTokens.Crimson
                                                else -> DowTokens.Ink.copy(alpha = 0.18f)
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        strings.digit(index + 1),
                                        color = if (index <= stepIndex) DowTokens.ParchmentLight else DowTokens.Ink.copy(alpha = 0.5f),
                                        fontSize = 6.5.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                                Text(
                                    if (strings.isPersian) journeyStep.titleFa else journeyStep.titleEn,
                                    color = if (index == stepIndex) DowTokens.Ink else DowTokens.Ink.copy(alpha = 0.55f),
                                    fontSize = 7.5.sp,
                                    fontWeight = if (index == stepIndex) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = strings.t("Complete every story to unlock the full archive.", "برای باز کردن بایگانی کامل، همه داستان‌ها را کامل کنید."),
                        color = DowTokens.Parchment.copy(alpha = 0.45f),
                        fontSize = 8.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Charcoal),
                    ) { Text(strings.back, fontSize = 9.sp) }
                    if (stepIndex > 0) {
                        Button(
                            onClick = {
                                stepIndex--
                                selectedChoice = -1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Ink.copy(alpha = 0.7f)),
                        ) { Text(strings.t("Previous", "قبلی"), fontSize = 9.sp) }
                    }
                    Button(
                        onClick = {
                            if (stepIndex >= steps.lastIndex) {
                                finished = true
                                onFinishTutorial()
                            } else {
                                stepIndex++
                                selectedChoice = -1
                            }
                        },
                        enabled = answered,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (answered && correct) DowTokens.Moss else DowTokens.Oxblood,
                        ),
                    ) {
                        Text(
                            if (stepIndex >= steps.lastIndex) strings.finish else strings.next,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Icon(
                            if (stepIndex >= steps.lastIndex) Icons.Outlined.CheckCircle else Icons.Outlined.ArrowForward,
                            null,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }

    if (showArchive) {
        DowArchiveDialog(strings = strings, initialTab = DowArchiveTab.STORIES, onDismiss = { showArchive = false })
    }
}

@Composable
private fun TutorialIllustration(icon: String, strings: DowStrings) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(DowTokens.Charcoal, Color(0xFF11161B)))),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(Brush.verticalGradient(listOf(Color(0xFF1C2730), Color(0xFF0E1318))))
            when (icon) {
                "COLONY" -> {
                    drawRoundRect(
                        color = DowTokens.ColonyNavy,
                        topLeft = Offset(w * 0.14f, h * 0.2f),
                        size = Size(w * 0.72f, h * 0.6f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f),
                    )
                    repeat(10) { i ->
                        val x = w * (0.2f + i * 0.065f)
                        val color = if (i < 6) DowTokens.Moss else DowTokens.Oxblood
                        drawCircle(color, 8f, Offset(x, h * 0.3f))
                    }
                    drawRect(DowTokens.Hazard.copy(alpha = 0.5f), Offset(w * 0.2f, h * 0.55f), Size(w * 0.6f, 5f))
                }
                "DICE" -> {
                    repeat(5) { i ->
                        drawRoundRect(
                            color = listOf(DowTokens.Hazard, DowTokens.Frost, DowTokens.Moss, DowTokens.Crimson, DowTokens.Parchment)[i],
                            topLeft = Offset(w * (0.08f + i * 0.18f), h * 0.36f + (i % 2) * 16f),
                            size = Size(w * 0.13f, w * 0.13f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
                        )
                        repeat(i + 1) { p ->
                            drawCircle(DowTokens.Ink, 3.5f, Offset(w * (0.145f + i * 0.18f) + (p % 2) * 8f, h * 0.43f + (p / 2) * 8f))
                        }
                    }
                }
                "MOVE" -> {
                    drawCircle(DowTokens.Parchment, 16f, Offset(w * 0.2f, h * 0.66f))
                    drawLine(DowTokens.Oxblood, Offset(w * 0.24f, h * 0.62f), Offset(w * 0.76f, h * 0.34f), 4f)
                    drawCircle(DowTokens.Crimson, 24f, Offset(w * 0.78f, h * 0.32f))
                    drawLine(DowTokens.Parchment, Offset(w * 0.78f, h * 0.32f), Offset(w * 0.86f, h * 0.24f), 3f)
                }
                "SEARCH" -> {
                    drawCircle(DowTokens.Parchment.copy(alpha = 0.2f), w * 0.18f, Offset(w * 0.45f, h * 0.5f))
                    drawCircle(DowTokens.Parchment, w * 0.12f, Offset(w * 0.45f, h * 0.5f), style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
                    drawLine(DowTokens.Parchment, Offset(w * 0.53f, h * 0.58f), Offset(w * 0.7f, h * 0.75f), 8f)
                }
                "ATTACK" -> {
                    drawCircle(DowTokens.Frost, 20f, Offset(w * 0.3f, h * 0.5f))
                    drawCircle(DowTokens.Oxblood, 24f, Offset(w * 0.7f, h * 0.5f))
                    drawLine(DowTokens.Hazard, Offset(w * 0.36f, h * 0.5f), Offset(w * 0.62f, h * 0.5f), 5f)
                }
                "CRISIS" -> {
                    drawRect(DowTokens.Oxblood.copy(alpha = 0.7f), Offset(w * 0.1f, h * 0.15f), Size(w * 0.8f, h * 0.7f))
                    repeat(4) { i ->
                        drawCircle(DowTokens.Parchment, 13f, Offset(w * (0.22f + i * 0.18f), h * 0.42f))
                    }
                    drawLine(DowTokens.Hazard, Offset(w * 0.1f, h * 0.76f), Offset(w * 0.9f, h * 0.76f), 6f)
                }
                "CROSSROADS" -> {
                    drawLine(DowTokens.Parchment.copy(alpha = 0.25f), Offset(w * 0.5f, h * 0.9f), Offset(w * 0.5f, h * 0.15f), 22f)
                    drawLine(DowTokens.Parchment.copy(alpha = 0.25f), Offset(w * 0.15f, h * 0.45f), Offset(w * 0.85f, h * 0.45f), 22f)
                    drawCircle(DowTokens.Oxblood, 16f, Offset(w * 0.5f, h * 0.45f))
                    drawCircle(DowTokens.Hazard, 10f, Offset(w * 0.25f, h * 0.45f))
                    drawCircle(DowTokens.Frost, 10f, Offset(w * 0.75f, h * 0.45f))
                }
                else -> {
                    repeat(7) { i ->
                        val x = w * (0.1f + i * 0.13f)
                        drawCircle(if (i % 3 == 0) DowTokens.Oxblood else DowTokens.Moss, 10f, Offset(x, h * 0.4f))
                    }
                    drawRect(DowTokens.Hazard.copy(alpha = 0.4f), Offset(w * 0.1f, h * 0.6f), Size(w * 0.8f, 4f))
                }
            }
        }
        Text(
            strings.title.uppercase(),
            color = DowTokens.Parchment.copy(alpha = 0.35f),
            fontWeight = FontWeight.Black,
            fontSize = 20.sp,
            letterSpacing = 4.sp,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

private fun tutorialSteps(strings: DowStrings): List<TutorialStep> = listOf(
    TutorialStep(
        titleEn = "The Colony",
        titleFa = "کلنی",
        bodyEn = "You are not one hero. You are a group of survivors keeping a frozen colony alive. Morale is the colony's heartbeat; food, waste and zombies are pressures that drain it.",
        bodyFa = "شما یک قهرمان نیستید. گروهی از بازمانده‌ها هستید که یک کلنی یخ‌زده را زنده نگه می‌دارند. روحیه ضربان کلنی است؛ غذا، زباله و زامبی‌ها فشارهایی هستند که آن را تخلیه می‌کنند.",
        hintEn = "When a survivor dies or a crisis fails, morale falls. At zero the game ends immediately.",
        hintFa = "وقتی بازمانده‌ای می‌میرد یا بحرانی شکست می‌خورد، روحیه کم می‌شود. در صفر بازی فوراً تمام می‌شود.",
        choices = listOf(
            TutorialChoice("Protect morale above all.", "پیش از هر چیز از روحیه محافظت کن.", true, "Correct. Food and waste can be recovered; a zero morale track cannot.", "درست است. غذا و زباله قابل جبران‌اند؛ روحیه صفر قابل بازگشت نیست."),
            TutorialChoice("Ignore morale and hoard weapons.", "روحیه را نادیده بگیر و سلاح جمع کن.", false, "Weapons help, but morale is the actual life total of the colony.", "سلاح کمک می‌کند، اما روحیه جان واقعی کلنی است."),
            TutorialChoice("Never build barricades.", "هرگز سنگر نساز.", false, "Barricades prevent overruns, which kill survivors and cost morale.", "سنگرها از هجوم جلوگیری می‌کنند که بازمانده می‌کشد و روحیه هزینه دارد."),
        ),
        icon = "COLONY",
    ),
    TutorialStep(
        titleEn = "Action Dice",
        titleFa = "تاس‌های عمل",
        bodyEn = "At the start of each round you roll one die, plus one for every living survivor you control. Your two starting survivors give you three dice. Spend them on attack, search, barricade, clean waste, attract or abilities.",
        bodyFa = "در شروع هر دور یک تاس می‌ریزید، به‌علاوه یک تاس برای هر بازمانده زنده. دو بازمانده شروع به شما سه تاس می‌دهند. آن‌ها را برای حمله، جست‌وجو، سنگر، پاک‌سازی زباله، جذب یا توانایی خرج کنید.",
        hintEn = "Movement, playing cards and contributing to the crisis do not cost a die.",
        hintFa = "حرکت، بازی کارت و کمک به بحران تاس نمی‌خواهند.",
        choices = listOf(
            TutorialChoice("3 dice.", "۳ تاس.", true, "Correct: 1 base + 2 survivors = 3 dice.", "درست: ۱ پایه + ۲ بازمانده = ۳ تاس."),
            TutorialChoice("2 dice.", "۲ تاس.", false, "You get one die even before counting survivors.", "حتی پیش از شمردن بازمانده‌ها یک تاس می‌گیرید."),
            TutorialChoice("1 die.", "۱ تاس.", false, "Each living survivor adds another die.", "هر بازمانده زنده یک تاس اضافه می‌کند."),
        ),
        icon = "DICE",
    ),
    TutorialStep(
        titleEn = "Move & Exposure",
        titleFa = "حرکت و مواجهه",
        bodyEn = "Moving is free once per survivor per turn, but the snow bites. Every move rolls the exposure die: blank, wound, frostbite, or a bite that spreads to the lowest-influence survivor at the destination.",
        bodyFa = "حرکت برای هر بازمانده در هر دور یک بار رایگان است، اما برف گاز می‌گیرد. هر حرکت تاس مواجهه می‌ریزد: خالی، زخم، سرمازدگی یا گازی که به کم‌نفوذترین بازمانده مقصد سرایت می‌کند.",
        hintEn = "A fuel card played during the move skips the exposure roll entirely.",
        hintFa = "کارت سوختی که هنگام حرکت بازی شود، تاس مواجهه را کاملاً حذف می‌کند.",
        choices = listOf(
            TutorialChoice("Play a fuel card and move safely.", "کارت سوخت بازی کن و امن حرکت کن.", true, "Correct. Fuel is the safest way through a dangerous street.", "درست است. سوخت امن‌ترین راه عبور از خیابان خطرناک است."),
            TutorialChoice("Move and hope for a blank.", "حرکت کن و امیدوار باش خالی بیاید.", false, "Sometimes necessary, but a bite can kill a survivor and spread.", "گاهی لازم است، اما گاز گرفتن می‌تواند بازمانده را بکشد و سرایت کند."),
            TutorialChoice("Never move again.", "دیگر هرگز حرکت نکن.", false, "The colony cannot win if nobody searches or fights.", "اگر هیچ‌کس جست‌وجو یا مبارزه نکند، کلنی نمی‌تواند ببرد."),
        ),
        icon = "MOVE",
    ),
    TutorialStep(
        titleEn = "Searching",
        titleFa = "جست‌وجو",
        bodyEn = "Search with a die equal to or above the survivor's search value. You draw the top card; you may make noise to draw more and keep the best one. Noise becomes zombies in the colony phase.",
        bodyFa = "با تاسی برابر یا بالاتر از مقدار جست‌وجوی بازمانده جست‌وجو کنید. کارت رویی را می‌کشید؛ می‌توانید سر و صدا کنید تا کارت بیشتری بکشید و بهترین را نگه دارید. سر و صدا در مرحله کلنی زامبی می‌شود.",
        hintEn = "Hospital decks find medicine; grocery decks find food; police decks find weapons.",
        hintFa = "دسته بیمارستان دارو می‌دهد؛ فروشگاه غذا؛ کلانتری سلاح.",
        choices = listOf(
            TutorialChoice("Search the hospital for medicine.", "بیمارستان را برای دارو بگرد.", true, "Correct. Match the search location to the crisis and objective.", "درست است. مکان جست‌وجو را با بحران و هدف هماهنگ کن."),
            TutorialChoice("Search the library for food.", "کتابخانه را برای غذا بگرد.", false, "Libraries hold tools and knowledge, not canned goods.", "کتابخانه ابزار و دانش دارد، نه کنسرو."),
            TutorialChoice("Search the colony.", "کلنی را بگرد.", false, "The colony has no search deck.", "کلنی دسته جست‌وجو ندارد."),
        ),
        icon = "SEARCH",
    ),
    TutorialStep(
        titleEn = "Attack & Exposure",
        titleFa = "حمله و مواجهه",
        bodyEn = "A survivor's attack value is the minimum die result needed to attack. Killing a zombie still rolls exposure unless the survivor's ability or a weapon says otherwise.",
        bodyFa = "مقدار حمله بازمانده حداقل نتیجه تاس لازم برای حمله است. کشتن زامبی هنوز تاس مواجهه می‌ریزد، مگر توانایی بازمانده یا سلاح خلافش را بگوید.",
        hintEn = "Mike Cho never rolls exposure when attacking. Weapons reduce the die threshold.",
        hintFa = "مایک چو هنگام حمله تاس مواجهه نمی‌ریزد. سلاح‌ها آستانه تاس را کم می‌کنند.",
        choices = listOf(
            TutorialChoice("Use the 4 die with a 2+ survivor.", "تاس ۴ را با بازمانده ۲+ استفاده کن.", true, "Correct. A 4 meets the 2+ threshold and leaves the 1 for something else.", "درست است. ۴ آستانه ۲+ را برآورده می‌کند و ۱ برای کار دیگری می‌ماند."),
            TutorialChoice("Use the 1 die.", "تاس ۱ را استفاده کن.", false, "A 1 cannot attack a 2+ survivor.", "تاس ۱ نمی‌تواند با بازمانده ۲+ حمله کند."),
            TutorialChoice("Attack with no die.", "بدون تاس حمله کن.", false, "Zombie attacks always require an action die.", "حمله به زامبی همیشه تاس عمل می‌خواهد."),
        ),
        icon = "ATTACK",
    ),
    TutorialStep(
        titleEn = "Crisis",
        titleFa = "بحران",
        bodyEn = "Each round reveals a crisis with a symbol. Matching cards add +1; wrong cards subtract 1. You need at least one point per non-exiled player. Two points over the target grants morale.",
        bodyFa = "هر دور بحرانی با یک نماد رو می‌شود. کارت‌های هم‌نماد +۱ می‌دهند؛ کارت‌های نادرست ۱ کم می‌کنند. برای هر بازیکن غیرتبعیدی حداقل یک امتیاز لازم است. دو امتیاز بیشتر از هدف، روحیه می‌دهد.",
        hintEn = "Do not dump your only medicine into a food crisis just to look helpful.",
        hintFa = "تنها داروی خود را فقط برای کمک‌نشان‌دادن به بحران غذا نریز.",
        choices = listOf(
            TutorialChoice("Contribute a food card to a food crisis.", "به بحران غذا یک کارت غذا کمک کن.", true, "Correct. Matching symbols are the most efficient contribution.", "درست است. نمادهای هم‌خوان کارآمدترین کمک‌اند."),
            TutorialChoice("Contribute a junk card to a food crisis.", "به بحران غذا یک کارت آشغال کمک کن.", false, "Wrong symbols subtract from the crisis score.", "نمادهای نادرست از امتیاز بحران کم می‌کنند."),
            TutorialChoice("Contribute nothing and play a card to waste.", "چیزی کمک نکن و کارت را به زباله بینداز.", false, "Waste and crisis failures both drain morale.", "زباله و شکست بحران هر دو روحیه را تخلیه می‌کنند."),
        ),
        icon = "CRISIS",
    ),
    TutorialStep(
        titleEn = "Crossroads & Betrayal",
        titleFa = "چهارراه‌ها و خیانت",
        bodyEn = "Crossroads cards are moral traps: a choice that helps one survivor can starve the colony. In betrayal games one player's secret objective is to make the colony fail while looking loyal.",
        bodyFa = "کارت‌های چهارراه تله‌های اخلاقی‌اند: انتخابی که به یک بازمانده کمک می‌کند می‌تواند کلنی را گرسنه بگذارد. در بازی خیانت، هدف پنهان یک بازیکن شکست کلنی است، در حالی که وفادار به نظر می‌رسد.",
        hintEn = "A smart betrayer adds wrong crisis cards only when the colony looks safe, then helps loudly when suspicion rises.",
        hintFa = "خیانتکار هوشمند فقط وقتی کلنی امن به نظر می‌رسد کارت نادرست به بحران اضافه می‌کند، و وقتی ظن بالا می‌رود بلند کمک می‌کند.",
        choices = listOf(
            TutorialChoice("Track who contributes and when help disappears.", "دنبال کن چه کسی کمک می‌کند و چه وقت کمک ناپدید می‌شود.", true, "Correct. Patterns beat accusations. Call a vote when the pattern is strong.", "درست است. الگوها از اتهام مهم‌ترند. وقتی الگو قوی شد رأی‌گیری کن."),
            TutorialChoice("Trust the loudest helper.", "به بلندترین کمک‌کننده اعتماد کن.", false, "Betrayers are often the loudest helpers after a suspicious round.", "خیانتکاران اغلب بعد از یک دور مشکوک بلندترین کمک‌کنندگان‌اند."),
            TutorialChoice("Exile everyone immediately.", "فوراً همه را تبعید کن.", false, "Two exiled innocents collapse the colony by the rules.", "تبعید دو بی‌گناه طبق قوانین کلنی را فرو می‌پاشاند."),
        ),
        icon = "CROSSROADS",
    ),
    TutorialStep(
        titleEn = "The Colony Phase",
        titleFa = "مرحله کلنی",
        bodyEn = "After every player has acted, the colony phase resolves in order: pay food, check waste, resolve the crisis, add zombies, check the main objective, advance the round, pass the first player token.",
        bodyFa = "بعد از نوبت همه بازیکنان، مرحله کلنی به ترتیب حل می‌شود: پرداخت غذا، بررسی زباله، حل بحران، افزودن زامبی، بررسی هدف اصلی، جلو بردن دور، انتقال نشان نفر اول.",
        hintEn = "The game ends when morale reaches 0, the round tracker runs out, or the main objective is completed.",
        hintFa = "بازی وقتی تمام می‌شود که روحیه ۰ شود، شمارش دور تمام شود یا هدف اصلی کامل شود.",
        choices = listOf(
            TutorialChoice("Pay food, resolve the crisis, add zombies, check the objective.", "غذا بده، بحران را حل کن، زامبی اضافه کن، هدف را بررسی کن.", true, "Correct. This is the exact colony phase order.", "درست است. این ترتیب دقیق مرحله کلنی است."),
            TutorialChoice("Check the objective first, then pay food.", "اول هدف را بررسی کن، بعد غذا بده.", false, "The objective is checked after food, waste, crisis and zombies.", "هدف بعد از غذا، زباله، بحران و زامبی بررسی می‌شود."),
            TutorialChoice("Skip the crisis if morale is high.", "اگر روحیه بالاست بحران را رد کن.", false, "Crises always resolve; high morale is not an excuse.", "بحران‌ها همیشه حل می‌شوند؛ روحیه بالا بهانه نیست."),
        ),
        icon = "COLONY_PHASE",
    ),
)
