package com.example.games.wingspan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.WingspanArtPalette
import com.example.core.ui.AsyncDrawableImage
import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.PlacedBird
import com.example.games.wingspan.model.PlayerScore
import com.example.games.wingspan.model.WingspanMatchState
import com.example.games.wingspan.model.WingspanPlayer
import com.example.games.wingspan.model.WingspanRules
import com.example.games.wingspan.ui.WingspanStrings
import com.example.games.wingspan.ui.theme.WingspanTokens

/** Player identity, resources, bonus card and score summary strip. */
@Composable
fun WingspanPlayerHeader(
    player: WingspanPlayer,
    state: WingspanMatchState,
    strings: WingspanStrings,
    score: PlayerScore? = null,
    isCurrent: Boolean = true,
    modifier: Modifier = Modifier,
    showBonusCard: Boolean = true,
) {
    val shape = RoundedCornerShape(18.dp)
    val isDark = WingspanTokens.isDark
    val bonus = player.bonusCard
    val accentGold = WingspanTokens.accentGold()
    val cardInk = WingspanTokens.cardInk()
    val cardInkMuted = WingspanTokens.cardInkMuted()
    val matched = if (bonus != null) {
        player.allPlaced().count { pb ->
            val card = WingspanCatalog.birdsById[pb.cardId]
            card != null && WingspanEngine.bonusMatches(bonus, card)
        }
    } else null
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (isDark) {
                        listOf(WingspanArtPalette.C_EE1A2F29, WingspanArtPalette.C_EE12211D)
                    } else {
                        listOf(WingspanArtPalette.C_F7FCF6EA, WingspanArtPalette.C_F2EFE2C8)
                    }
                )
            )
            .border(
                width = if (isCurrent) 1.6.dp else 1.dp,
                color = if (isCurrent) WingspanTokens.GoldBright.copy(alpha = 0.9f) else WingspanTokens.Gold.copy(alpha = 0.45f),
                shape = shape,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PixelAvatarMedallion(
                avatarId = player.avatarId,
                ringColor = Color(player.colorHex),
                size = 36.dp,
                isActive = isCurrent,
                isBot = player.isBot,
                modifier = Modifier.testTag("wingspan_player_avatar"),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name,
                    color = cardInk,
                    fontFamily = WingspanTokens.displayFont(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${strings.birdsCountText(player.totalBirds())} · ${strings.eggCount(player.totalEggs())} · ${strings.cardsCountText(player.hand.size)}",
                    color = cardInkMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (score != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = strings.digits(score.total),
                            color = accentGold,
                            fontFamily = WingspanTokens.displayFont(),
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp,
                            lineHeight = 22.sp,
                        )
                        Text(
                            text = "VP",
                            color = cardInkMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    Text(
                        text = strings.t("on the table", "روی میز"),
                        color = cardInkMuted,
                        fontSize = 8.sp,
                    )
                }
            }
        }
        // Food & egg inventory
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            WingspanRules.allFoods(state.nectarEnabled).forEach { type ->
                val count = player.foodCount(type)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (count > 0) WingspanTokens.foodColor(type).copy(alpha = 0.16f)
                            else WingspanArtPalette.C_14807A70
                        )
                        .border(
                            0.8.dp,
                            if (count > 0) WingspanTokens.foodColor(type).copy(alpha = 0.5f)
                            else WingspanArtPalette.C_33807A70,
                            RoundedCornerShape(999.dp),
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    WingspanFoodToken(type = type, size = 17.dp, dimmed = count == 0)
                    Text(
                        text = strings.digits(count),
                        color = if (count > 0) cardInk else cardInkMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(WingspanTokens.BlueEgg.copy(alpha = 0.16f))
                    .border(0.8.dp, WingspanTokens.BlueEgg.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                WingspanEggToken(size = 16.dp)
                Text(
                    text = strings.digits(player.totalEggs()),
                    color = cardInk,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
        if (showBonusCard && bonus != null) {
            WingspanBonusCardTile(
                bonus = bonus,
                strings = strings,
                matched = matched,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * The illustrated player mat with three habitat rows (5 slots each), action profit previews,
 * egg costs per column, placed birds, cached food and tucked cards.
 */
@Composable
fun WingspanPlayerMat(
    player: WingspanPlayer,
    state: WingspanMatchState,
    strings: WingspanStrings,
    modifier: Modifier = Modifier,
    onPlacedBirdClick: ((String) -> Unit)? = null,
) {
    val shape = RoundedCornerShape(24.dp)
    val isDark = WingspanTokens.isDark
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, shape)
            .clip(shape)
            .border(1.5.dp, WingspanTokens.uiGoldBorder, shape),
    ) {
        AsyncDrawableImage(
            resId = R.drawable.img_wingspan_mat_parchment,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholderColor = WingspanTokens.Parchment,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    if (isDark) WingspanArtPalette.C_D91B2E28 else WingspanArtPalette.C_C4FBF5E7
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            WingspanMatTitleRow(strings = strings)
            Habitat.entries.forEach { habitat ->
                WingspanHabitatRow(
                    habitat = habitat,
                    player = player,
                    state = state,
                    strings = strings,
                    onPlacedBirdClick = onPlacedBirdClick,
                )
            }
        }
    }
}

@Composable
private fun WingspanMatTitleRow(strings: WingspanStrings) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = strings.t("HABITAT TABLE", "میز زیستگاه‌ها"),
            color = WingspanTokens.cardInkMuted(),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = if (strings.isPersian) 0.sp else 1.3.sp,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(WingspanTokens.Gold.copy(alpha = 0.4f))
        )
        Text(
            text = strings.slotsFillNote,
            color = WingspanTokens.cardInkMuted(),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WingspanHabitatRow(
    habitat: Habitat,
    player: WingspanPlayer,
    state: WingspanMatchState,
    strings: WingspanStrings,
    onPlacedBirdClick: ((String) -> Unit)? = null,
) {
    val row = player.row(habitat)
    val rowCount = row.size
    val strength = WingspanRules.actionStrength(rowCount)
    val extra = WingspanRules.optionalExtraAvailable(rowCount)
    val habitatBase = WingspanTokens.habitatColor(habitat)
    val habitatText = WingspanTokens.habitatTextColor(habitat)
    val rowShape = RoundedCornerShape(14.dp)
    val cardInk = WingspanTokens.cardInk()
    val cardInkMuted = WingspanTokens.cardInkMuted()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(habitatBase.copy(alpha = 0.075f))
            .border(0.9.dp, habitatBase.copy(alpha = 0.32f), rowShape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            WingspanHabitatBadge(habitat = habitat, size = 23.dp)
            Text(
                text = strings.habitat(habitat),
                color = cardInk,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            Text(
                text = "${strings.digits(strength)}× ${strings.habitatActionShort(habitat)}",
                color = habitatText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
            )
            if (extra) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(WingspanTokens.Gold.copy(alpha = 0.18f))
                        .border(0.8.dp, WingspanTokens.Gold.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "+1",
                        color = if (WingspanTokens.isDark) WingspanTokens.GoldBright else WingspanArtPalette.C_FFB08A2E,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${strings.digits(rowCount)}/${strings.digits(WingspanRules.MAX_BIRDS_PER_HABITAT)}",
                color = cardInkMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        // 5 bird slots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (slot in 0 until WingspanRules.MAX_BIRDS_PER_HABITAT) {
                val pb = row.getOrNull(slot)
                Box(modifier = Modifier.weight(1f)) {
                    if (pb != null) {
                        PlacedBirdSlot(
                            placed = pb,
                            strings = strings,
                            onClick = onPlacedBirdClick?.let { click -> { click(pb.cardId) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.78f),
                        )
                    } else {
                        EmptyBirdSlot(
                            columnIndex = slot,
                            eggCost = WingspanRules.eggCostForSlot(slot),
                            strings = strings,
                            habitat = habitat,
                            isNext = slot == rowCount,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.78f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyBirdSlot(
    columnIndex: Int,
    eggCost: Int,
    strings: WingspanStrings,
    habitat: Habitat,
    isNext: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    val habitatColor = WingspanTokens.habitatColor(habitat)
    val cardInk = WingspanTokens.cardInk()
    val cardInkMuted = WingspanTokens.cardInkMuted()
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (isNext) habitatColor.copy(alpha = 0.14f) else WingspanArtPalette.C_0F5C4B3A
            )
            .border(
                width = if (isNext) 1.3.dp else 0.8.dp,
                color = if (isNext) habitatColor.copy(alpha = 0.7f) else cardInkMuted.copy(alpha = 0.28f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            if (eggCost > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    WingspanEggToken(size = 13.dp)
                    Text(
                        text = strings.digits(eggCost),
                        color = cardInk,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                Text(
                    text = strings.freeSlot,
                    color = WingspanTokens.habitatTextColor(habitat),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Text(
                text = "${strings.t("slot", "جایگاه")} ${strings.digits(columnIndex + 1)}",
                color = cardInkMuted.copy(alpha = 0.85f),
                fontSize = 7.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlacedBirdSlot(
    placed: PlacedBird,
    strings: WingspanStrings,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val card = WingspanCatalog.birdsById[placed.cardId] ?: return
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .shadow(3.dp, shape)
            .clip(shape)
            .background(WingspanTokens.cardBackground())
            .border(1.dp, WingspanTokens.Gold.copy(alpha = 0.75f), shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
    ) {
        AsyncDrawableImage(
            resId = wingspanBirdArtRes(card),
            contentDescription = card.nameEn,
            contentScale = ContentScale.Crop,
            placeholderColor = WingspanTokens.Forest,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to WingspanArtPalette.C_14000000,
                        0.55f to Color.Transparent,
                        1.0f to WingspanArtPalette.C_D9101B17,
                    )
                )
        )
        // Egg count badge
        if (placed.eggs > 0) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(WingspanArtPalette.C_D913231E)
                    .border(0.7.dp, WingspanTokens.GoldBright.copy(alpha = 0.75f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 3.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                WingspanEggToken(size = 10.dp)
                Text(
                    text = strings.digits(placed.eggs),
                    color = WingspanArtPalette.C_FFFFF3DA,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
        // Stored bonus badges
        if (placed.storedPoints > 0) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(WingspanArtPalette.C_CC12201B)
                    .padding(horizontal = 3.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "★${strings.digits(placed.storedPoints)}",
                    color = WingspanTokens.GoldBright,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 2.dp),
        ) {
            Text(
                text = card.nameEn,
                color = WingspanArtPalette.C_FFFFF8E8,
                fontSize = 8.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${strings.digits(card.points)} VP · ${strings.digits(placed.eggs)}/${strings.digits(card.eggLimit)}",
                color = WingspanArtPalette.C_FFEBDDC3,
                fontSize = 7.sp,
                lineHeight = 8.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/** Compact table card for rival players (name, score, live board counters, hidden bonus). */
@Composable
fun WingspanRivalStrip(
    player: WingspanPlayer,
    score: PlayerScore?,
    isCurrent: Boolean,
    isThinking: Boolean,
    strings: WingspanStrings,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val isDark = WingspanTokens.isDark
    val accentGold = WingspanTokens.accentGold()
    val ink = WingspanTokens.uiTextPrimary
    val muted = WingspanTokens.uiTextMuted
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                when {
                    isCurrent && isDark -> WingspanTokens.GoldBright.copy(alpha = 0.15f)
                    isCurrent -> WingspanTokens.GoldPale.copy(alpha = 0.32f)
                    else -> WingspanTokens.uiSurface.copy(alpha = 0.82f)
                }
            )
            .border(
                width = if (isCurrent) 1.4.dp else 0.9.dp,
                color = if (isCurrent) WingspanTokens.GoldBright else WingspanTokens.uiBorder,
                shape = shape,
            )
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 7.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PixelAvatarMedallion(
                avatarId = player.avatarId,
                ringColor = Color(player.colorHex),
                size = 26.dp,
                isActive = isCurrent,
                isBot = player.isBot,
            )
            Text(
                text = player.name,
                color = ink,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = strings.digits(score?.total ?: 0),
                color = accentGold,
                fontFamily = WingspanTokens.displayFont(),
                fontWeight = FontWeight.Black,
                fontSize = 17.sp,
            )
        }
        Text(
            text = if (isThinking) strings.t("thinking…", "در حال فکر…")
            else "${strings.birdsCountText(player.totalBirds())} · ${strings.eggCount(player.totalEggs())} · ${strings.cardsCountText(player.hand.size)} · ${strings.foodLabel} ${strings.digits(player.totalFood())}",
            color = if (isThinking) accentGold else muted,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
