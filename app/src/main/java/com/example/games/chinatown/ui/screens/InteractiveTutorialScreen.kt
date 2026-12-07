package com.example.games.chinatown.ui.screens

import com.example.core.theme.ChinatownPalette
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BoardWoodFrame
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.ImperialJadeContainer
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.theme.OnBurnishedGold
import com.example.core.theme.ParchmentSurface
import com.example.core.theme.RicePaperBackground
import com.example.core.theme.clanColor
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.ui.components.BuildingDeedCard
import com.example.games.chinatown.ui.components.BusinessEmblemIcon
import com.example.games.chinatown.ui.components.ShopTileToken
import com.example.games.chinatown.ui.components.lanternFlickerFactor
import com.example.games.chinatown.ui.components.rememberBoardAmbientState

private const val TOTAL_TUTORIAL_STEPS = 4

@Composable
fun InteractiveTutorialScreen(
    onFinishTutorial: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()

    var currentStep by remember { mutableIntStateOf(0) } // 0..3

    // Step 1 state (Year Track)
    var previewYear by remember { mutableIntStateOf(1) }
    var step1Completed by remember { mutableStateOf(false) }

    // Step 2 state (Shop Tile Placement)
    var selectedHandShop by remember { mutableStateOf<BusinessType?>(null) }
    var wrongShopHint by remember { mutableStateOf(false) }
    var plot14Placed by remember { mutableStateOf(false) }

    // Step 3 state (Trade Desk)
    var tradeCashOffered by remember { mutableIntStateOf(0) }
    var tradePlot27Requested by remember { mutableStateOf(false) }
    var tradeDealAccepted by remember { mutableStateOf(false) }

    val canAdvanceCurrentStep = when (currentStep) {
        0 -> step1Completed
        1 -> plot14Placed
        2 -> tradeDealAccepted
        else -> true
    }

    BackHandler {
        if (currentStep > 0) {
            haptics.cardTap()
            currentStep -= 1
        } else {
            onFinishTutorial()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = MahoganyInk,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = String.format(
                                    strings.tutorialStepCounter,
                                    strings.digits(currentStep + 1),
                                    strings.digits(TOTAL_TUTORIAL_STEPS),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = BurnishedGoldBright,
                            )
                            Text(
                                text = strings.tutorialTopTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryCardSurface,
                            )
                        }
                        TextButton(
                            onClick = {
                                haptics.cardTap()
                                onFinishTutorial()
                            },
                            modifier = Modifier.testTag("tutorial_skip_button"),
                        ) {
                            Text(
                                text = strings.tutorialSkipButton,
                                color = BurnishedGoldBright,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    // 4-Step Golden Progress Rail
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        repeat(TOTAL_TUTORIAL_STEPS) { idx ->
                            val filled = idx <= currentStep
                            val color by animateColorAsState(
                                targetValue = when {
                                    idx < currentStep -> ImperialJade
                                    idx == currentStep -> BurnishedGoldBright
                                    else -> ChinatownPalette.Mahogany_FF47332C
                                },
                                label = "stepRailColor",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (filled) 6.dp else 5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(color),
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (currentStep > 0) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                currentStep -= 1
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BurnishedGold),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("tutorial_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.tutorialBackButton, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    val isLastStep = currentStep == TOTAL_TUTORIAL_STEPS - 1
                    Button(
                        onClick = {
                            if (isLastStep) {
                                haptics.milestoneConfirm()
                                onFinishTutorial()
                            } else {
                                haptics.milestoneConfirm()
                                currentStep += 1
                            }
                        },
                        enabled = canAdvanceCurrentStep,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLastStep) LacquerRed else ImperialJade,
                            disabledContainerColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag(if (isLastStep) "tutorial_finish_button" else "tutorial_next_button"),
                    ) {
                        Text(
                            text = if (isLastStep) strings.tutorialStartPlayingButton else strings.tutorialNextButton,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (canAdvanceCurrentStep) IvoryCardSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isLastStep) Icons.Default.EmojiEvents else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = if (canAdvanceCurrentStep) IvoryCardSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally { it / 3 } + fadeOut(tween(180)))
                    }
                },
                label = "tutorialStepTransition",
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
            ) { step ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (step) {
                        0 -> YearTrackTutorialStep(
                            previewYear = previewYear,
                            completed = step1Completed,
                            onSelectYear = { yr ->
                                haptics.cardTap()
                                previewYear = yr
                                step1Completed = true
                            },
                        )
                        1 -> PlaceShopTutorialStep(
                            selectedHandShop = selectedHandShop,
                            wrongShopHint = wrongShopHint,
                            plot14Placed = plot14Placed,
                            onSelectHandShop = { biz ->
                                haptics.cardTap()
                                if (biz == BusinessType.TEA_HOUSE) {
                                    selectedHandShop = biz
                                    wrongShopHint = false
                                } else {
                                    selectedHandShop = null
                                    wrongShopHint = true
                                }
                            },
                            onPlaceOnPlot14 = {
                                if (selectedHandShop == BusinessType.TEA_HOUSE && !plot14Placed) {
                                    haptics.tilePlace()
                                    plot14Placed = true
                                    selectedHandShop = null
                                    wrongShopHint = false
                                }
                            },
                        )
                        2 -> TradeDeskTutorialStep(
                            cashOffered = tradeCashOffered,
                            plot27Requested = tradePlot27Requested,
                            dealAccepted = tradeDealAccepted,
                            onAddCash = { delta ->
                                haptics.cardTap()
                                tradeCashOffered = (tradeCashOffered + delta).coerceAtMost(50_000)
                            },
                            onClearCash = {
                                haptics.cardTap()
                                tradeCashOffered = 0
                            },
                            onTogglePlot27 = {
                                haptics.tilePlace()
                                tradePlot27Requested = !tradePlot27Requested
                            },
                            onSealDeal = {
                                if (tradeCashOffered >= 20_000 && tradePlot27Requested && !tradeDealAccepted) {
                                    haptics.tradeAccepted()
                                    tradeDealAccepted = true
                                }
                            },
                        )
                        else -> ReadyToPlayTutorialStep()
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YearTrackTutorialStep(
    previewYear: Int,
    completed: Boolean,
    onSelectYear: (Int) -> Unit,
) {
    val strings = LocalAppStrings.current
    val ambient = rememberBoardAmbientState()
    val quota = ChinatownEngine.quotaFor(playerCount = 4, year = previewYear)

    TutorialStepHeaderCard(
        icon = Icons.Default.CalendarMonth,
        accentColor = LacquerRed,
        title = strings.tutStep1Title,
        body = strings.tutStep1Body,
    )

    TutorialCoachBanner(
        completed = completed,
        instruction = if (completed) strings.tutStep1Done else strings.tutStep1Task,
    )

    // Interactive Mahogany & Imperial Crimson Year 1–6 Lantern Track
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = BoardWoodFrame,
        border = BorderStroke(2.dp, BurnishedGold),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tutorial_year_track_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.yearTrackTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = BurnishedGoldBright,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = LacquerRed,
                ) {
                    Text(
                        text = "${strings.yearBadge(previewYear)} · ${strings.calendarYear(previewYear)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Crimson silk rail with 6 tappable flickering lanterns
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(ChinatownPalette.Mahogany_FF5A1111)
                    .border(1.5.dp, BurnishedGold.copy(alpha = 0.8f), RoundedCornerShape(26.dp))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Connecting golden lantern wire
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .height(2.dp)
                        .background(BurnishedGoldBright.copy(alpha = 0.6f)),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (yr in 1..6) {
                        val isCurrent = yr == previewYear
                        val isPast = yr < previewYear
                        val flicker = lanternFlickerFactor(ambient.flickerProgress, yr * 1.4f)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onSelectYear(yr) }
                                .semantics {
                                    contentDescription = strings.yearBadge(yr)
                                }
                                .testTag("tutorial_year_lantern_$yr"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(
                                                    BurnishedGoldBright.copy(alpha = 0.65f * flicker),
                                                    Color.Transparent,
                                                )
                                            )
                                        ),
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .width(if (isCurrent) 14.dp else 10.dp)
                                        .height(3.dp)
                                        .background(BurnishedGoldBright),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(if (isCurrent) 34.dp else 28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isCurrent -> LacquerRed
                                                isPast -> ImperialJade
                                                else -> ChinatownPalette.Mahogany_FF3A1A16
                                            }
                                        )
                                        .border(
                                            width = if (isCurrent) 2.dp else 1.2.dp,
                                            color = if (isCurrent) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.7f),
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = strings.digits(yr),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IvoryCardSurface,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(if (isCurrent) 14.dp else 10.dp)
                                        .height(3.dp)
                                        .background(BurnishedGoldBright),
                                )
                            }
                        }
                    }
                }
            }

            // Dynamic Year Detail Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ChinatownPalette.Mahogany_FF2B1C17,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = String.format(
                            strings.tutYearQuotaFormat,
                            strings.digits(quota.keepLots),
                            strings.digits(quota.dealLots),
                            strings.digits(quota.drawShops),
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = BurnishedGoldBright,
                    )
                    if (previewYear == 6) {
                        Text(
                            text = strings.tutYearFinaleNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChinatownPalette.Emerald_FF7BE0B8,
                        )
                    }
                    OutlinedButton(
                        onClick = { onSelectYear(if (previewYear >= 6) 1 else previewYear + 1) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BurnishedGoldBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("tutorial_advance_year_button"),
                    ) {
                        Text(strings.tutAdvanceYearBtn, color = IvoryCardSurface)
                    }
                }
            }
        }
    }

    // Annual 5-Phase Cycle Pills
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = strings.sixAnnualPhasesHeader,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            val annualPhases = listOf(
                GamePhase.DEAL_LOTS,
                GamePhase.DRAW_SHOPS,
                GamePhase.TRADE,
                GamePhase.BUILD,
                GamePhase.INCOME,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                annualPhases.forEachIndexed { idx, ph ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Text(
                            text = "${strings.digits(idx + 1)}. ${strings.phaseTitle(ph)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaceShopTutorialStep(
    selectedHandShop: BusinessType?,
    wrongShopHint: Boolean,
    plot14Placed: Boolean,
    onSelectHandShop: (BusinessType) -> Unit,
    onPlaceOnPlot14: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val pulseTransition = rememberInfiniteTransition(label = "tutPlotPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "tutPlotPulseAlpha",
    )

    TutorialStepHeaderCard(
        icon = Icons.Default.Storefront,
        accentColor = ImperialJade,
        title = strings.tutStep2Title,
        body = strings.tutStep2Body,
    )

    val coachMessage = when {
        plot14Placed -> strings.tutStep2Done
        wrongShopHint -> strings.tutStep2WrongTileHint
        selectedHandShop == BusinessType.TEA_HOUSE -> strings.tutStep2TaskPlace
        else -> strings.tutStep2TaskSelect
    }
    TutorialCoachBanner(
        completed = plot14Placed,
        instruction = coachMessage,
        isWarning = wrongShopHint && !plot14Placed,
    )

    // Live Annual Payout Banner
    val payoutAmount = if (plot14Placed) 50_000 else 20_000
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (plot14Placed) ImperialJade else MahoganyInk,
        border = BorderStroke(1.5.dp, BurnishedGoldBright),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (plot14Placed) Icons.Default.Star else Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = strings.tutAnnualPayoutLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = IvoryCardSurface.copy(alpha = 0.82f),
                    )
                    Text(
                        text = if (plot14Placed) {
                            "${strings.businessName(BusinessType.TEA_HOUSE)} (${strings.digits(3)}/${strings.digits(3)}) · ${strings.completeStar}"
                        } else {
                            "${strings.businessName(BusinessType.TEA_HOUSE)} (${strings.digits(2)}/${strings.digits(3)})"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = IvoryCardSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            AnimatedContent(
                targetState = payoutAmount,
                transitionSpec = { (scaleIn() + fadeIn()) togetherWith fadeOut() },
                label = "tutPayoutCounter",
            ) { value ->
                Text(
                    text = "${strings.formatUsd(value)}${strings.perYearSuffix}",
                    style = MaterialTheme.typography.titleMedium,
                    color = BurnishedGoldBright,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }

    // Miniature Sandstone Mott Street City Block (2x3 plots)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ChinatownPalette.Slate_FF4A4E52,
        border = BorderStroke(2.dp, BurnishedGold),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "${strings.blockPrefix} ${strings.blockLetter(2)} · ${strings.blockName(2)}",
                style = MaterialTheme.typography.labelMedium,
                color = BurnishedGoldBright,
                fontWeight = FontWeight.Bold,
            )

            // Sandstone curb deck
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Row 1: Plot 11 (Tea House), Plot 12 (Tea House), Plot 13 (Empty)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TutorialShopPlotCell(
                            lotId = 11,
                            businessType = BusinessType.TEA_HOUSE,
                            ownedByPlayer = true,
                            completedChain = plot14Placed,
                            highlightedTarget = false,
                            pulseAlpha = 1f,
                            onClick = null,
                            modifier = Modifier.weight(1f),
                        )
                        TutorialShopPlotCell(
                            lotId = 12,
                            businessType = BusinessType.TEA_HOUSE,
                            ownedByPlayer = true,
                            completedChain = plot14Placed,
                            highlightedTarget = false,
                            pulseAlpha = 1f,
                            onClick = null,
                            modifier = Modifier.weight(1f),
                        )
                        TutorialShopPlotCell(
                            lotId = 13,
                            businessType = null,
                            ownedByPlayer = false,
                            completedChain = false,
                            highlightedTarget = false,
                            pulseAlpha = 1f,
                            onClick = null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // Row 2: Plot 14 (YOUR VACANT TARGET!), Plot 15 (Empty), Plot 16 (Empty)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TutorialShopPlotCell(
                            lotId = 14,
                            businessType = if (plot14Placed) BusinessType.TEA_HOUSE else null,
                            ownedByPlayer = true,
                            completedChain = plot14Placed,
                            highlightedTarget = !plot14Placed && selectedHandShop == BusinessType.TEA_HOUSE,
                            pulseAlpha = pulseAlpha,
                            onClick = onPlaceOnPlot14,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tutorial_plot_14_target"),
                        )
                        TutorialShopPlotCell(
                            lotId = 15,
                            businessType = null,
                            ownedByPlayer = false,
                            completedChain = false,
                            highlightedTarget = false,
                            pulseAlpha = 1f,
                            onClick = null,
                            modifier = Modifier.weight(1f),
                        )
                        TutorialShopPlotCell(
                            lotId = 16,
                            businessType = null,
                            ownedByPlayer = false,
                            completedChain = false,
                            highlightedTarget = false,
                            pulseAlpha = 1f,
                            onClick = null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    // Player's Shop Tile Hand
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = strings.yourShopTilesHeader,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!plot14Placed) {
                    ShopTileToken(
                        businessType = BusinessType.TEA_HOUSE,
                        count = 1,
                        selected = selectedHandShop == BusinessType.TEA_HOUSE,
                        onClick = { onSelectHandShop(BusinessType.TEA_HOUSE) },
                        modifier = Modifier.testTag("tutorial_hand_tea_house"),
                    )
                }
                ShopTileToken(
                    businessType = BusinessType.FLORIST,
                    count = 1,
                    selected = false,
                    onClick = { if (!plot14Placed) onSelectHandShop(BusinessType.FLORIST) },
                    modifier = Modifier.testTag("tutorial_hand_florist"),
                )
            }
        }
    }
}

@Composable
private fun TutorialShopPlotCell(
    lotId: Int,
    businessType: BusinessType?,
    ownedByPlayer: Boolean,
    completedChain: Boolean,
    highlightedTarget: Boolean,
    pulseAlpha: Float,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val playerClanColor = clanColor(0)

    val borderColor = when {
        completedChain -> BurnishedGoldBright
        highlightedTarget -> MaterialTheme.colorScheme.secondary.copy(alpha = pulseAlpha)
        ownedByPlayer && businessType != null -> playerClanColor
        else -> MaterialTheme.colorScheme.outline
    }
    val borderWidth = when {
        completedChain || highlightedTarget -> 2.5.dp
        else -> 1.2.dp
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            businessType != null -> MaterialTheme.colorScheme.surface
            highlightedTarget -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f + 0.35f * pulseAlpha)
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (businessType != null || highlightedTarget) 3.dp else 0.dp,
        modifier = modifier
            .height(78.dp)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
    ) {
        if (businessType != null) {
            val bizColor = Color(businessType.colorHex)
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .background(bizColor)
                        .padding(horizontal = 5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(IvoryCardSurface)
                            .padding(1.5.dp)
                            .clip(CircleShape)
                            .background(playerClanColor),
                    )
                    if (completedChain) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = strings.completeStar,
                            tint = BurnishedGoldBright,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(12.dp),
                        )
                    }
                }
                BusinessEmblemIcon(
                    businessType = businessType,
                    tint = bizColor,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = strings.businessShort(businessType),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                if (ownedByPlayer) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(playerClanColor)
                                .border(1.5.dp, BurnishedGoldBright, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.digits(lotId),
                                style = MaterialTheme.typography.labelMedium,
                                color = IvoryCardSurface,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        if (highlightedTarget) {
                            Text(
                                text = strings.tutVacantPlotHint,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                } else {
                    Text(
                        text = strings.digits(lotId),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TradeDeskTutorialStep(
    cashOffered: Int,
    plot27Requested: Boolean,
    dealAccepted: Boolean,
    onAddCash: (Int) -> Unit,
    onClearCash: () -> Unit,
    onTogglePlot27: () -> Unit,
    onSealDeal: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val playerCashAfter = if (dealAccepted) 50_000 - cashOffered else 50_000

    TutorialStepHeaderCard(
        icon = Icons.Default.Handshake,
        accentColor = BurnishedGold,
        title = strings.tutStep3Title,
        body = strings.tutStep3Body,
    )

    val coachMessage = when {
        dealAccepted -> strings.tutStep3Done
        cashOffered < 20_000 -> strings.tutStep3TaskCash
        !plot27Requested -> strings.tutStep3TaskPlot
        else -> strings.tutStep3TaskSeal
    }
    TutorialCoachBanner(
        completed = dealAccepted,
        instruction = coachMessage,
    )

    // Parchment Trade Desk Mini-Ledger
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(2.dp, BurnishedGold),
        shadowElevation = 5.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Player Cash Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(clanColor(0)),
                    )
                    Text(
                        text = "${strings.cashLabel}: ${strings.formatUsd(playerCashAfter)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }
                AnimatedVisibility(visible = dealAccepted, enter = scaleIn() + fadeIn()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ImperialJade,
                        border = BorderStroke(1.dp, BurnishedGoldBright),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = IvoryCardSurface,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = strings.tutDealAcceptedStamp,
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryCardSurface,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }

            // Split YOU GIVE & YOU RECEIVE Parchment Trays
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // YOU GIVE Tray
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(
                        width = if (cashOffered >= 20_000) 1.5.dp else 1.dp,
                        color = if (cashOffered >= 20_000) LacquerRed else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 84.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = strings.youGiveHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        if (cashOffered > 0) {
                            Surface(
                                onClick = { if (!dealAccepted) onClearCash() },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                border = BorderStroke(1.dp, BurnishedGold),
                            ) {
                                Text(
                                    text = strings.formatUsd(cashOffered),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        } else {
                            Text(
                                text = strings.nothingLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // YOU RECEIVE Tray
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(
                        width = if (plot27Requested) 1.5.dp else 1.dp,
                        color = if (plot27Requested) ImperialJade else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 84.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = strings.youReceiveHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                        )
                        if (plot27Requested) {
                            Surface(
                                onClick = { if (!dealAccepted) onTogglePlot27() },
                                shape = RoundedCornerShape(8.dp),
                                color = if (dealAccepted) clanColor(0).copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(1.dp, if (dealAccepted) clanColor(0) else ImperialJade),
                            ) {
                                Text(
                                    text = strings.plotNumber(27),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        } else {
                            Text(
                                text = strings.nothingLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (!dealAccepted) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Your Cash Banknotes
                Text(
                    text = "${strings.yourAssetsTab} · ${strings.cashBillsLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TutorialBanknoteChip(
                        amount = 10_000,
                        highlighted = false,
                        onClick = { onAddCash(10_000) },
                        modifier = Modifier.testTag("tutorial_bill_10k"),
                    )
                    TutorialBanknoteChip(
                        amount = 20_000,
                        highlighted = cashOffered < 20_000,
                        onClick = { onAddCash(20_000) },
                        modifier = Modifier.testTag("tutorial_bill_20k"),
                    )
                }

                // Raymond's Vault
                Text(
                    text = strings.tutPartnerVaultTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = ImperialJade,
                )
                BuildingDeedCard(
                    lotId = 27,
                    selected = plot27Requested,
                    onClick = onTogglePlot27,
                    modifier = Modifier.testTag("tutorial_raymond_plot_27"),
                )

                // Seal & Send Offer CTA
                val readyToSeal = cashOffered >= 20_000 && plot27Requested
                Button(
                    onClick = onSealDeal,
                    enabled = readyToSeal,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LacquerRed,
                        disabledContainerColor = HairlineSepia,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("tutorial_seal_trade_button"),
                ) {
                    Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.sealAndSendOffer, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TutorialBanknoteChip(
    amount: Int,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (highlighted) 2.dp else 1.2.dp,
            color = if (highlighted) BurnishedGold else MaterialTheme.colorScheme.outline,
        ),
        shadowElevation = if (highlighted) 3.dp else 1.dp,
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "+${strings.formatShortUsd(amount)}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun ReadyToPlayTutorialStep() {
    val strings = LocalAppStrings.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MahoganyInk,
        border = BorderStroke(2.dp, BurnishedGoldBright),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(LacquerRed)
                    .border(2.dp, BurnishedGoldBright, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(34.dp),
                )
            }
            Text(
                text = strings.tutStep4Title,
                style = MaterialTheme.typography.headlineSmall,
                color = IvoryCardSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = strings.tutStep4Body,
                style = MaterialTheme.typography.bodyMedium,
                color = BurnishedGoldBright,
                textAlign = TextAlign.Center,
            )
        }
    }

    val recapItems = listOf(
        Triple(Icons.Default.CalendarMonth, LacquerRed, strings.tutSummaryRule1),
        Triple(Icons.Default.Storefront, ImperialJade, strings.tutSummaryRule2),
        Triple(Icons.Default.Handshake, BurnishedGold, strings.tutSummaryRule3),
    )

    recapItems.forEach { (icon, accent, text) ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TutorialStepHeaderCard(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    body: String,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TutorialCoachBanner(
    completed: Boolean,
    instruction: String,
    isWarning: Boolean = false,
) {
    val bgColor = when {
        completed -> MaterialTheme.colorScheme.secondaryContainer
        isWarning -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val borderColor = when {
        completed -> MaterialTheme.colorScheme.secondary
        isWarning -> MaterialTheme.colorScheme.primary
        else -> BurnishedGold
    }
    val iconColor = when {
        completed -> MaterialTheme.colorScheme.secondary
        isWarning -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }
    val contentColor = when {
        completed -> MaterialTheme.colorScheme.onSecondaryContainer
        isWarning -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tutorial_coach_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.Lightbulb,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = instruction,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
