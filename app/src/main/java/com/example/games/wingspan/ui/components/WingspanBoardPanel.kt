package com.example.games.wingspan.ui.components

import com.example.core.theme.WingspanArtPalette

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ui.AsyncDrawableImage
import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.GoalScoringMode
import com.example.games.wingspan.model.WingspanMatchState
import com.example.games.wingspan.ui.WingspanStrings
import com.example.games.wingspan.ui.theme.WingspanTokens

/**
 * The illustrated central game board: round goal plaque, round tracker, bird tray,
 * birdfeeder dice bowl and deck stack over Wingspan's dawn-landscape painting.
 */
@Composable
fun WingspanCenterBoard(
    state: WingspanMatchState,
    strings: WingspanStrings,
    modifier: Modifier = Modifier,
    onTrayCardClick: ((String) -> Unit)? = null,
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, shape)
            .clip(shape)
            .border(
                width = 1.8.dp,
                brush = Brush.linearGradient(
                    listOf(
                        WingspanTokens.GoldBright.copy(alpha = 0.95f),
                        WingspanTokens.Gold,
                        WingspanTokens.GoldBright.copy(alpha = 0.85f),
                    )
                ),
                shape = shape,
            ),
    ) {
        AsyncDrawableImage(
            resId = R.drawable.img_wingspan_board,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholderColor = WingspanTokens.ForestDeep,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            WingspanArtPalette.C_99101F1A,
                            WingspanArtPalette.C_66101F1A,
                            WingspanArtPalette.C_8C101F1A,
                            WingspanArtPalette.C_CC101F1A,
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Round tracker (round telemetry lives in the top HUD to avoid duplication)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (strings.isPersian) strings.roundTrackerLabel else strings.roundTrackerLabel.uppercase(),
                    color = WingspanTokens.GoldBright,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 2.0.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (r in 1..4) {
                        val done = r < state.round
                        val current = r == state.round
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        current -> WingspanTokens.GoldBright
                                        done -> WingspanTokens.Forest.copy(alpha = 0.85f)
                                        else -> WingspanArtPalette.C_55101F1A
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (current) WingspanArtPalette.C_FFFFF6DC else WingspanTokens.GoldBright.copy(alpha = 0.5f),
                                    CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.digits(r),
                                color = if (current) WingspanArtPalette.C_FF33240A else WingspanArtPalette.C_FFF1E6D0,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }

            // Round goal plaque — title gets the full width; scoring mode sits beside the label
            val goal = state.currentRoundGoal
            val modeColor = if (goal.mode == GoalScoringMode.GREEN_MAJORITY) WingspanArtPalette.C_FF7FC8A0 else WingspanArtPalette.C_FF8BC7EE
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wingspan_round_goal_plaque")
                    .clip(RoundedCornerShape(16.dp))
                    .background(WingspanArtPalette.C_B313241F)
                    .border(1.dp, WingspanTokens.GoldBright.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .border(1.4.dp, WingspanTokens.GoldBright, CircleShape),
                ) {
                    AsyncDrawableImage(
                        resId = R.drawable.img_wingspan_round_goal,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        placeholderColor = WingspanTokens.Forest,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) strings.currentGoal else strings.currentGoal.uppercase(),
                            color = WingspanTokens.GoldBright.copy(alpha = 0.85f),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = if (strings.isPersian) 0.sp else 1.0.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(modeColor.copy(alpha = 0.16f))
                                .border(1.dp, modeColor.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text = if (goal.mode == GoalScoringMode.GREEN_MAJORITY) strings.t("GREEN", "سبز") else strings.t("BLUE", "آبی"),
                                color = modeColor,
                                fontSize = 7.5.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                            )
                            Text(
                                text = strings.scoringMode(goal.mode),
                                color = WingspanArtPalette.C_FFF0E8DA,
                                fontSize = 8.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        text = strings.roundGoal(goal.type),
                        color = WingspanArtPalette.C_FFFCF6E8,
                        fontSize = 13.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Bird tray
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (strings.isPersian) strings.birdTray else strings.birdTray.uppercase(),
                    color = WingspanTokens.GoldBright.copy(alpha = 0.9f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 1.4.sp,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(WingspanTokens.GoldBright.copy(alpha = 0.28f))
                )
                Text(
                    text = strings.cardsCountText(state.tray.size),
                    color = WingspanArtPalette.C_FFE7DBC5,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (state.tray.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(WingspanArtPalette.C_55101F1A)
                        .border(1.dp, WingspanTokens.GoldBright.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = strings.t("The tray refills at round end.", "سینی در پایان دور پر می‌شود."),
                        color = WingspanArtPalette.C_FFE7DBC5,
                        fontSize = 11.sp,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    state.tray.forEachIndexed { index, cardId ->
                        val card = WingspanCatalog.birdsById[cardId] ?: return@forEachIndexed
                        WingspanBirdCard(
                            card = card,
                            strings = strings,
                            showPower = true,
                            onClick = onTrayCardClick?.let { { it(cardId) } },
                            modifier = Modifier
                                .width(108.dp)
                                .height(156.dp)
                                .testTag("wingspan_tray_card_$index"),
                        )
                    }
                }
            }

            // Birdfeeder + deck
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(WingspanArtPalette.C_CC13231E)
                        .border(1.dp, WingspanTokens.GoldBright.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 9.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .border(1.dp, WingspanTokens.GoldBright, CircleShape),
                        ) {
                            AsyncDrawableImage(
                                resId = R.drawable.img_wingspan_birdfeeder,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                placeholderColor = WingspanTokens.Forest,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Text(
                            text = if (strings.isPersian) strings.birdfeeder else strings.birdfeeder.uppercase(),
                            color = WingspanTokens.GoldBright.copy(alpha = 0.9f),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = if (strings.isPersian) 0.sp else 1.1.sp,
                        )
                        if (state.nectarEnabled) {
                            Text(
                                text = "· ${strings.food(FoodType.NECTAR)}",
                                color = WingspanArtPalette.C_FFE7DBC5,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    WingspanFeederDice(feeder = state.feeder, dieSize = 32.dp)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    WingspanDeckStack(count = state.deck.size, strings = strings, width = 58.dp, height = 82.dp)
                    Text(
                        text = "${strings.deckLabel} · ${strings.digits(state.deck.size)}",
                        color = WingspanArtPalette.C_FFE9DEC8,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** Five birdfeeder dice, optionally tappable with selected state. */
@Composable
fun WingspanFeederDice(
    feeder: List<FoodType>,
    modifier: Modifier = Modifier,
    dieSize: Dp = 32.dp,
    selectedIndices: Set<Int> = emptySet(),
    enabled: Boolean = false,
    onToggle: ((Int) -> Unit)? = null,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until 5) {
            val food = feeder.getOrNull(i)
            val selected = i in selectedIndices
            Box(
                modifier = Modifier
                    .size(dieSize)
                    .graphicsLayer { translationY = if (selected) -4.dp.toPx() else 0f }
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                WingspanArtPalette.C_FFFFFAEE,
                                WingspanArtPalette.C_FFEDDFC3,
                            )
                        )
                    )
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) WingspanTokens.GoldBright else WingspanTokens.Gold.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(9.dp),
                    )
                    .then(
                        if (enabled && food != null && onToggle != null) {
                            Modifier
                                .testTag("wingspan_feeder_die_$i")
                                .selectable(
                                    selected = selected,
                                    role = Role.Checkbox,
                                    onClick = { onToggle(i) },
                                )
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (food != null) {
                    WingspanFoodToken(type = food, size = dieSize * 0.68f)
                } else {
                    Box(
                        modifier = Modifier
                            .size(dieSize * 0.4f)
                            .clip(CircleShape)
                            .background(WingspanArtPalette.C_22000000)
                    )
                }
            }
        }
    }
}

/** Layered card-back deck stack with remaining-card badge. */
@Composable
fun WingspanDeckStack(
    count: Int,
    strings: WingspanStrings,
    modifier: Modifier = Modifier,
    width: Dp = 60.dp,
    height: Dp = 84.dp,
) {
    Box(modifier = modifier.size(width, height)) {
        WingspanCardBack(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 6.dp, top = 6.dp),
        )
        WingspanCardBack(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 3.dp, top = 3.dp),
        )
        WingspanCardBack(
            count = count,
            strings = strings,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** A visual tray card slot for dialogs (selection ring). */
@Composable
fun WingspanSelectableTrayCard(
    cardId: String,
    strings: WingspanStrings,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = WingspanCatalog.birdsById[cardId] ?: return
    Box(
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .clip(RoundedCornerShape(13.dp))
            .selectable(selected = selected, enabled = enabled, role = Role.Checkbox, onClick = onClick)
            .padding(2.dp),
    ) {
        WingspanBirdCard(
            card = card,
            strings = strings,
            selected = selected,
            showPower = false,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
