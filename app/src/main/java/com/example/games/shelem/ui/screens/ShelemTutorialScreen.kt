package com.example.games.shelem.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeck
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.components.ShelemCardBack
import com.example.games.shelem.ui.components.ShelemCardFace
import com.example.games.shelem.ui.components.ShelemCarpetBackdrop
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme

@Composable
fun ShelemTutorialScreen(
    deckSkin: ShelemDeckSkin = ShelemCosmetics.defaultDeckSkin,
    tableTheme: ShelemTableTheme = ShelemCosmetics.defaultTableTheme,
    onComplete: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { ShelemStringBundle(appStrings.isPersian) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    val totalSteps = 4

    Box(Modifier.fillMaxSize()) {
        ShelemCarpetBackdrop(theme = tableTheme, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xAA0C0508))
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = strings.back, tint = Color(0xFFFFF1D4))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = strings.tutorial,
                            color = Color(0xFFFFF3D8),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                        )
                        Text(
                            text = strings.tutorialIntro,
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 8.sp,
                            maxLines = 1,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                    }
                    TextButton(onClick = onComplete) {
                        Text(strings.tutorialSkip, color = Color(0xFFE4BD72), fontSize = 9.sp)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        repeat(totalSteps) { index ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (index <= step) Color(0xFFE4BD72)
                                        else Color.White.copy(alpha = 0.12f),
                                    ),
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    val (title, body, demo) = strings.tutorialStep(step)
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "shelem-tutorial-step",
                    ) { activeStep ->
                        val (titleText, bodyText, demoText) = strings.tutorialStep(activeStep)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xDD16090E))
                                .border(1.dp, Color(0xFFE4BD72).copy(alpha = 0.36f), RoundedCornerShape(24.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = titleText,
                                color = Color(0xFFFFF3D8),
                                fontSize = 24.sp,
                                lineHeight = 29.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = bodyText,
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 11.sp,
                                lineHeight = 17.sp,
                                textAlign = TextAlign.Center,
                                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                            )
                            Spacer(Modifier.height(18.dp))
                            TutorialDemo(activeStep, deckSkin, strings)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = demoText,
                                color = Color(0xFFE4BD72),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { if (step > 0) step-- },
                            enabled = step > 0,
                        ) {
                            Text(strings.back, color = Color.White.copy(alpha = if (step > 0) 0.65f else 0.25f))
                        }
                        Button(
                            onClick = {
                                if (step < totalSteps - 1) step++ else onComplete()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFC99A44),
                                contentColor = Color(0xFF211307),
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = if (step == totalSteps - 1) strings.tutorialFinish else strings.nextHand,
                                fontWeight = FontWeight.Bold,
                                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                if (step == totalSteps - 1) Icons.Filled.Check else Icons.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.width(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialDemo(
    step: Int,
    skin: ShelemDeckSkin,
    strings: ShelemStringBundle,
) {
    val cards = remember {
        listOf(
            ShelemDeck.standardCards.first { it.id == "SA" },
            ShelemDeck.standardCards.first { it.id == "HK" },
            ShelemDeck.standardCards.first { it.id == "D10" },
            ShelemDeck.standardCards.first { it.id == "C5" },
        )
    }
    when (step) {
        0 -> Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
            cards.forEach { card ->
                ShelemCardFace(
                    card = card,
                    skin = skin,
                    isPersian = strings.isPersian,
                    modifier = Modifier.width(56.dp),
                    showPointBadge = true,
                )
            }
            ShelemCardBack(skin = skin, modifier = Modifier.width(56.dp))
        }
        1 -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier, horizontalArrangement = Arrangement.spacedBy((-20).dp)) {
                cards.take(2).forEach { card ->
                    ShelemCardFace(
                        card = card,
                        skin = skin,
                        isPersian = strings.isPersian,
                        modifier = Modifier.width(58.dp),
                        showPointBadge = true,
                    )
                }
            }
            Text(
                text = "→",
                color = Color(0xFFE4BD72),
                fontSize = 24.sp,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            Row(horizontalArrangement = Arrangement.spacedBy((-16).dp)) {
                ShelemCardFace(
                    card = cards[2],
                    skin = skin,
                    isPersian = strings.isPersian,
                    modifier = Modifier.width(58.dp),
                    showPointBadge = true,
                )
                ShelemCardFace(
                    card = cards[3],
                    skin = skin,
                    isPersian = strings.isPersian,
                    modifier = Modifier.width(58.dp),
                    showPointBadge = true,
                )
            }
        }
        2 -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShelemCardFace(
                card = ShelemDeck.standardCards.first { it.id == "S2" },
                skin = skin,
                isPersian = strings.isPersian,
                modifier = Modifier.width(58.dp),
            )
            ShelemCardFace(
                card = ShelemDeck.standardCards.first { it.id == "S10" },
                skin = skin,
                isPersian = strings.isPersian,
                modifier = Modifier.width(58.dp),
            )
            ShelemCardFace(
                card = ShelemCard.JOKER_RED,
                skin = skin,
                isPersian = strings.isPersian,
                modifier = Modifier.width(58.dp),
            )
            ShelemCardFace(
                card = ShelemCard.BARCODE,
                skin = skin,
                isPersian = strings.isPersian,
                modifier = Modifier.width(58.dp),
            )
        }
        else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TutorialScorePill(label = strings.declaringTeam, value = "165", accent = Color(0xFF9FE0B4))
                TutorialScorePill(label = strings.defendingTeam, value = "0", accent = Color(0xFFFF9C9C))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.scoreSummaryLine(ShelemRules.DEFAULT),
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 9.sp,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
        }
    }
}

@Composable
private fun TutorialScorePill(
    label: String,
    value: String,
    accent: Color,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(0.8.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .padding(horizontal = 22.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = label, color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp)
        Text(
            text = value,
            color = accent,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = ShelemCosmetics.displayFont(false),
        )
    }
}
